/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.search

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kpt.core.base.store.error.ErrorCategory
import kpt.core.base.store.error.categorize
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.switchScreenStream
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.access.AccessControl
import kpt.core.data.recent.RecentRecordsRepository
import kpt.core.data.search.RecentSearchesRepository
import kpt.core.data.search.SearchRepository
import kpt.core.model.access.Access
import kpt.core.model.access.AppFeature
import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.GlobalSearchKey
import kpt.core.model.search.SearchHit
import kpt.core.model.search.SearchScope
import kpt.core.model.search.SearchType
import kpt.feature.home.dashboard.SearchHint
import kpt.feature.home.dashboard.searchHint

/** The pause after the last keystroke before a search runs (search ui.yaml#rules.min_chars). */
internal const val SEARCH_DEBOUNCE_MS = 300L

/**
 * Global search (D5, MIFOSAC-861): search as you type over the records this user may read, in [scope] — everything
 * from Home, a section's own kind from its search bar.
 *
 * One stream per search, from the `globalSearch` store (NETWORK_WITH_CACHE): the records downloaded on the device
 * show at once and with no signal, `GET /search` is asked, and its rows join without moving the ones already shown.
 * A newer query abandons the older one. Types the user cannot read are never asked for, drawn or offered as chips.
 */
class SearchViewModel(
    private val scope: SearchScope,
    private val search: SearchRepository,
    private val recentSearches: RecentSearchesRepository,
    recentRecords: RecentRecordsRepository,
    accessControl: AccessControl,
) : BaseViewModel<SearchState, SearchEvent, SearchAction>(SearchState()) {

    /** The search to run; null shows the recents. Each new value cancels the one before. */
    private val request = MutableStateFlow<Request?>(null)

    /**
     * The results for the current [request] — one stream per query from the `globalSearch` store
     * (NETWORK_WITH_CACHE); a newer query abandons the older (switchScreenStream). The screen collects
     * this and resolves it WITH the freshness error (via [resolveSearch]) into the rows + server state
     * it shows. Exposed rather than copied into the ViewModel's state (vm-stream-idiom).
     */
    val results: ScreenDataStream<List<SearchHit>> =
        request
            .transformLatest { r ->
                // A non-immediate request waits out the debounce; a newer keystroke cancels it here.
                if (r != null && !r.immediate) delay(SEARCH_DEBOUNCE_MS)
                update { copy(searched = r?.query) }
                emit(r?.let { GlobalSearchKey(it.query, it.types) })
            }
            .switchScreenStream { key -> key?.let { search.searchStream(it, viewModelScope) } }

    init {
        viewModelScope.launch {
            accessControl.access.collect { access ->
                update { copy(types = access.searchTypes().filter { it in scope.types }, hint = access.searchHint()) }
            }
        }
        viewModelScope.launch { recentSearches.recent(scope.id).collect { update { copy(recentSearches = it) } } }
        viewModelScope.launch { recentRecords.recent.collect { update { copy(recentlyOpened = it.take(KEEP)) } } }
    }

    override fun handleAction(action: SearchAction) {
        when (action) {
            is SearchAction.QueryChanged -> {
                update { copy(query = action.value) }
                search(immediate = false)
            }
            SearchAction.Submit -> {
                search(immediate = true)
                remember(state.query)
            }
            SearchAction.Clear -> {
                request.value = null
                update { copy(query = "", searched = null) }
            }
            SearchAction.Close -> {
                request.value = null
                update { copy(query = "", searched = null, chip = null) }
            }
            is SearchAction.SelectChip -> selectChip(action.type)
            is SearchAction.SeeAll -> selectChip(action.type)
            SearchAction.SearchAllTypes -> selectChip(null)
            SearchAction.Retry -> results.retry()
            is SearchAction.RunRecent -> {
                update { copy(query = action.query) }
                search(immediate = true)
            }
            is SearchAction.RemoveRecent -> viewModelScope.launch { recentSearches.remove(scope.id, action.query) }
            SearchAction.ClearRecents -> viewModelScope.launch { recentSearches.clear(scope.id) }
            is SearchAction.OpenHit -> {
                remember(state.query)
                sendEvent(SearchEvent.Open(action.hit.type, action.hit.id))
            }
            is SearchAction.OpenRecent -> sendEvent(SearchEvent.OpenRecent(action.record))
        }
    }

    private fun selectChip(type: SearchType?) {
        update { copy(chip = type) }
        search(immediate = true)
    }

    /** Runs the current query for the selected types, or shows the recents when it is under 2 characters. */
    private fun search(immediate: Boolean) {
        val query = state.query.trim()
        val types = state.searchTypes
        if (query.length < MIN_CHARS || types.isEmpty()) {
            request.value = null
            update { copy(searched = null) }
            return
        }
        request.value = Request(query, types, immediate)
    }

    /**
     * The stream's state as the screen's: rows so far, and where the server's answer stands. Called by
     * the screen with the collected [results] state + freshness error — a failed fetch with rows on
     * screen is not on the Content (DecisionEngine keeps network state off it and reports it on the
     * sibling freshness flow; device-found 2026-12-09: no offline line in airplane mode).
     */
    internal fun SearchState.resolve(found: ScreenState<List<SearchHit>>, error: Throwable?): SearchState =
        when (found) {
            is ScreenState.Content -> copy(
                hits = found.data,
                serverState = when {
                    found.freshnessSignal.isRefreshing -> ServerState.Waiting
                    error != null -> error.serverState()
                    else -> ServerState.Done
                },
            )
            ScreenState.Empty -> copy(hits = emptyList(), serverState = ServerState.Done)
            ScreenState.Loading -> copy(serverState = ServerState.Waiting)
            is ScreenState.NoNetwork -> copy(hits = hits.orEmpty(), serverState = ServerState.Offline)
            is ScreenState.Error -> copy(hits = hits.orEmpty(), serverState = found.error.serverState())
            ScreenState.Unauthenticated -> copy(hits = hits.orEmpty(), serverState = ServerState.Failed)
        }

    /**
     * Folds an exposed [results] emission onto the previously rendered state, so a failure — offline, a
     * server error, or a bare NoNetwork — keeps the rows already on screen. This is the preservation the
     * old ViewModel got for free by accumulating the stream into its state; done screen-side here because
     * the stream is exposed, not copied in (vm-stream-idiom). A new search (the searched query changed)
     * starts with no rows.
     */
    internal fun foldResults(
        prior: SearchState,
        base: SearchState,
        found: ScreenState<List<SearchHit>>,
        error: Throwable?,
    ): SearchState {
        val carried = if (prior.searched == base.searched) prior.hits else null
        return base.copy(hits = carried, serverState = prior.serverState).resolve(found, error)
    }

    /** Saves [query] to Recent searches — when a result is opened or the Search key pressed. */
    private fun remember(query: String) {
        viewModelScope.launch { recentSearches.save(scope.id, query) }
    }

    private fun update(change: SearchState.() -> SearchState) {
        mutableStateFlow.value = state.change()
    }

    private data class Request(val query: String, val types: Set<SearchType>, val immediate: Boolean)

    private companion object {
        const val MIN_CHARS = 2
        const val KEEP = 5
    }
}

/** The record types this user may read, in the order their groups show — what search may ask for and draw. */
internal fun Access.searchTypes(): List<SearchType> = SearchType.entries.filter { canView(it.feature) }

/** The [RecentKind] a search type opens, or null for a type that is not a recently-opened kind (savings). */
internal val SearchType.recentKind: RecentKind?
    get() = when (this) {
        SearchType.CLIENT -> RecentKind.CLIENT
        SearchType.GROUP -> RecentKind.GROUP
        SearchType.CENTRE -> RecentKind.CENTER
        SearchType.LOAN -> RecentKind.LOAN
        SearchType.SAVINGS -> null
    }

private val SearchType.feature: AppFeature
    get() = when (this) {
        SearchType.CLIENT -> AppFeature.CLIENT
        SearchType.GROUP -> AppFeature.GROUP
        SearchType.CENTRE -> AppFeature.CENTER
        SearchType.LOAN -> AppFeature.LOAN
        SearchType.SAVINGS -> AppFeature.SAVINGSACCOUNT
    }

/** A failed `GET /search`: no connection reads as offline, anything else as a server error. */
private fun Throwable.serverState(): ServerState = when (categorize(this)) {
    ErrorCategory.Network, is ErrorCategory.Timeout -> ServerState.Offline
    else -> ServerState.Failed
}

/** Where the server's answer stands. */
enum class ServerState {
    /** Not answered yet. */
    Waiting,

    /** Answered. */
    Done,

    /** No connection: the device's rows are all there is. */
    Offline,

    /** The server failed: the device's rows stay, with Retry. */
    Failed,
}

/** What the screen shows under the field (search ui.yaml#states). */
enum class SearchView {
    /** idle_recents. */
    Recents,

    /** no_recents. */
    NoRecents,

    /** searching — result-shaped shimmer. */
    Searching,

    /** results_grouped (All) or results_single_type (a chip). */
    Results,

    /** no_results. */
    NoResults,
}

/**
 * One type's results.
 *
 * @property type the kind of record
 * @property hits its rows, device rows first
 */
data class SearchGroup(val type: SearchType, val hits: List<SearchHit>)

/**
 * The search screen's state.
 *
 * @property query the text in the field
 * @property types the readable types, in group order
 * @property chip the selected type, or null for All
 * @property hint which placeholder the field shows (the same as Home's search bar)
 * @property recentSearches the last queries, newest first
 * @property recentlyOpened the last records opened anywhere in the app
 * @property searched the query whose results are shown, or null for the recents
 * @property hits the rows for [searched] — the device's first, the server's joining — or null before any arrive
 * @property serverState where the server's answer stands
 */
data class SearchState(
    val query: String = "",
    val types: List<SearchType> = emptyList(),
    val chip: SearchType? = null,
    val hint: SearchHint = SearchHint.Records,
    val recentSearches: List<String> = emptyList(),
    val recentlyOpened: List<RecentRecord> = emptyList(),
    val searched: String? = null,
    val hits: List<SearchHit>? = null,
    val serverState: ServerState = ServerState.Waiting,
) {
    /** Chips only when there is a choice: two or more readable types. */
    val showsChips: Boolean get() = types.size >= 2

    /** The types a search asks for: the chip, or every readable type. */
    val searchTypes: Set<SearchType> get() = chip?.let { setOf(it) } ?: types.toSet()

    /**
     * Recently opened scoped to the active chip — so a search opened pre-scoped to Groups shows only
     * group records in its idle list, never a client the officer last opened (device-flagged 2026-12-14).
     */
    val visibleRecentlyOpened: List<RecentRecord>
        get() = chip?.recentKind?.let { k -> recentlyOpened.filter { it.kind == k } } ?: recentlyOpened

    /** [hits] by type, in the order Clients · Groups · Centres · Loans · Savings. */
    val groups: List<SearchGroup>
        get() = hits.orEmpty().groupBy { it.type }.toList()
            .sortedBy { (type, _) -> type.ordinal }
            .map { (type, rows) -> SearchGroup(type, rows) }

    /** Which of the screen's states this is. */
    val view: SearchView
        get() = when {
            searched == null -> {
                val noRecents = recentSearches.isEmpty() && visibleRecentlyOpened.isEmpty()
                if (noRecents) SearchView.NoRecents else SearchView.Recents
            }
            !hits.isNullOrEmpty() -> SearchView.Results
            hits == null || serverState == ServerState.Waiting -> SearchView.Searching
            else -> SearchView.NoResults
        }
}

/** What the user did on the search screen (search ui.yaml#components). */
sealed interface SearchAction {
    /**
     * The text in the field changed.
     *
     * @property value the new text
     */
    data class QueryChanged(val value: String) : SearchAction

    /** The keyboard Search key: search now and remember the query. */
    data object Submit : SearchAction

    /** The field's clear (×): back to the recents. */
    data object Clear : SearchAction

    /** The overlay closed: the next open starts fresh, on All. */
    data object Close : SearchAction

    /**
     * A type chip; null is All.
     *
     * @property type the type, or null for every readable type
     */
    data class SelectChip(val type: SearchType?) : SearchAction

    /**
     * A group's See all: selects that type's chip.
     *
     * @property type the group's type
     */
    data class SeeAll(val type: SearchType) : SearchAction

    /** No results' Search all types. */
    data object SearchAllTypes : SearchAction

    /** The server error line's Retry. */
    data object Retry : SearchAction

    /**
     * A recent search: back in the field and searched.
     *
     * @property query the saved query
     */
    data class RunRecent(val query: String) : SearchAction

    /**
     * A recent search's ×.
     *
     * @property query the saved query
     */
    data class RemoveRecent(val query: String) : SearchAction

    /** Recent searches' Clear all. */
    data object ClearRecents : SearchAction

    /**
     * A result row.
     *
     * @property hit the row
     */
    data class OpenHit(val hit: SearchHit) : SearchAction

    /**
     * A recently opened record.
     *
     * @property record the record
     */
    data class OpenRecent(val record: RecentRecord) : SearchAction
}

/** One-off effects of the search screen. */
sealed interface SearchEvent {
    /**
     * Open a found record.
     *
     * @property type its kind
     * @property id its server id
     */
    data class Open(val type: SearchType, val id: Long) : SearchEvent

    /**
     * Open a recently opened record.
     *
     * @property record the record
     */
    data class OpenRecent(val record: RecentRecord) : SearchEvent
}
