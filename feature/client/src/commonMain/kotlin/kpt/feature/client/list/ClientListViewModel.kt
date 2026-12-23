/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.client.list

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.combineContent
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.client.ClientRepository
import kpt.core.model.client.Client
import kpt.core.ui.portfolio.StatusFilter
import kpt.core.ui.portfolio.activationSortKey
import kpt.core.ui.portfolio.recordStatusOf
import kpt.core.ui.portfolio.statusCounts

/**
 * The client list — ported from `6b66e8a43:feature/client/clientsList/ClientListViewModel.kt`.
 *
 * NOTE the plural: the original also shipped a `clientList` (singular) package whose 76-line
 * ViewModel had **zero references** anywhere. It is deliberately not ported (`MIGRATION.md` §1);
 * porting it would have manufactured a `G-IMPL-DUP` violation by copying a defect faithfully.
 *
 * **The manual read-path branch is gone.** The original opened with:
 *
 * ```kotlin
 * val userStatus = userPreferencesRepository.userInfo.first().userStatus
 * if (userStatus) processClientsFromDb() else processClientsFromApi()
 * ```
 *
 * — two code paths for one read, chosen by a persisted flag, each with its own `DataState` fold and
 * its own error handling. `clientsStream()` serves cache-first with a background refresh, so both
 * collapse into one subscription and the `userStatus` read leaves this screen entirely. That is the
 * `DataState` → `ScreenState` change deleting a code path, not renaming a type.
 */
internal class ClientListViewModel(
    repository: ClientRepository,
    networkMonitor: NetworkMonitor,
) : BaseViewModel<ClientListState, ClientListEvent, ClientListAction>(ClientListState()) {

    private val stream = repository.clientsStream(viewModelScope)

    /**
     * The rows to render — the stream combined with this screen's filter state.
     *
     * `stateIn(… WhileSubscribed …)`, not an `init{}` collector. The hand-lift this replaced
     * collected for the ViewModel's whole lifetime, so the Clients tab kept its Store subscription
     * and background refreshes alive while the user was on another tab.
     */
    val screenState: StateFlow<ScreenState<ClientListView>> =
        stream.state.applyFilters(stateFlow)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), ScreenState.Loading)

    /** False while the device is offline: the list is the saved copy and the Create FAB is hidden. */
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), true)

    /** Re-run the read. Wired to `ScreenContent`'s retry. */
    fun onRetry() = stream.retry()

    override fun handleAction(action: ClientListAction) {
        when (action) {
            is ClientListAction.QueryChanged ->
                mutableStateFlow.value = state.copy(query = action.value)

            is ClientListAction.SortChanged ->
                mutableStateFlow.value = state.copy(sort = action.value)

            is ClientListAction.StatusSelected ->
                mutableStateFlow.value = state.copy(status = action.value)

            is ClientListAction.OfficeFilterToggled ->
                mutableStateFlow.value = state.copy(
                    selectedOffices = state.selectedOffices.toggle(action.value),
                )

            ClientListAction.FiltersCleared ->
                mutableStateFlow.value = state.copy(
                    status = StatusFilter.All,
                    selectedOffices = emptySet(),
                    query = "",
                )

            ClientListAction.SheetReset ->
                mutableStateFlow.value = state.copy(sort = null, selectedOffices = emptySet())

            ClientListAction.FilterVisibilityToggled ->
                mutableStateFlow.value = state.copy(filtersVisible = !state.filtersVisible)

            is ClientListAction.ClientClicked ->
                sendEvent(ClientListEvent.OpenClient(action.clientId))

            ClientListAction.CreateClientClicked ->
                sendEvent(ClientListEvent.CreateClient)

            ClientListAction.Retry -> onRetry()
            // Pull-to-refresh: a FORCED fetch. Cache-first alone would re-serve the list until its TTL
            // ran out, so a client deleted on the server stayed listed (and opened, and 404'd on
            // every write) with no way for the officer to see the server's truth.
            ClientListAction.Refresh -> stream.refresh(forceFresh = true)
        }
    }

    private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value

    private companion object {
        /** Template default — long enough to survive a rotation or a brief tab switch. */
        const val STATE_TIMEOUT_MS = 5_000L
    }
}

/**
 * The screen's own UI state — what the search field and filter chips show. The loaded rows are NOT
 * here; they live on [ClientListViewModel.screenState], which is the stream.
 */
internal data class ClientListState(
    val query: String = "",
    val sort: ClientSort? = null,
    val status: StatusFilter = StatusFilter.All,
    val selectedOffices: Set<String> = emptySet(),
    val filtersVisible: Boolean = false,
) {
    /** Any search, status or office filter on — the count line reads "n of total". */
    val isFiltering: Boolean get() = query.isNotBlank() || status != StatusFilter.All || selectedOffices.isNotEmpty()

    /** The badge on the sort-and-filter button: a chosen sort counts one, each office one. */
    val activeFilters: Int get() = (if (sort != null) 1 else 0) + selectedOffices.size
}

/**
 * What the screen renders for loaded data: the visible [rows], the status chip [counts], the
 * [total] loaded and the [offices] the office filter offers. An empty [rows] with a non-zero
 * [total] is the filtered-empty state — distinct from [ScreenState.Empty], "this officer has no
 * clients", so "your filter excluded everyone" no longer looks the same.
 */
internal data class ClientListView(
    val rows: List<Client>,
    val counts: Map<StatusFilter, Int>,
    val total: Int,
    val offices: List<String>,
) {
    /** True when the loaded rows span more than one office — only then is the office worth a line. */
    val showOffice: Boolean get() = offices.size > 1
}

/**
 * Filter, search and sort, as a PURE function of the loaded rows and the filter state.
 *
 * The original kept `clients` and `unfilteredClients` side by side, sorted one and filtered the
 * other — so sorting then filtering silently discarded the sort. One source and a derived view
 * cannot drift.
 */
internal fun Flow<ScreenState<List<Client>>>.applyFilters(
    ui: Flow<ClientListState>,
): Flow<ScreenState<ClientListView>> =
    combineContent(ui) { rows, filters, _ -> rows.viewFor(filters) }

/** The view of [this] loaded rows under [ui]. Counts follow search and office, never the status chip itself. */
internal fun List<Client>.viewFor(ui: ClientListState): ClientListView {
    val narrowed = filter { client ->
        val officeOk = ui.selectedOffices.isEmpty() || client.officeName in ui.selectedOffices
        val queryOk = ui.query.isBlank() ||
            client.displayName?.contains(ui.query, ignoreCase = true) == true ||
            client.accountNo?.contains(ui.query, ignoreCase = true) == true ||
            client.externalId?.contains(ui.query, ignoreCase = true) == true
        officeOk && queryOk
    }
    return ClientListView(
        rows = narrowed.filter { ui.status.matches(it.recordStatus) }.sortedFor(ui.sort),
        counts = statusCounts(narrowed) { it.recordStatus },
        total = size,
        offices = mapNotNull { it.officeName }.distinct().sorted(),
    )
}

/** The rows [ui] keeps, in [ui]'s order. */
internal fun List<Client>.filteredFor(ui: ClientListState): List<Client> = viewFor(ui).rows

private fun List<Client>.sortedFor(sort: ClientSort?): List<Client> = when (sort) {
    ClientSort.Name -> sortedBy { it.displayName?.lowercase() }
    ClientSort.AccountNumber -> sortedBy { it.accountNo }
    ClientSort.ActivationDate -> sortedBy { activationSortKey(it.activationDate) }
    ClientSort.ExternalId -> sortedBy { it.externalId }
    null -> this
}

internal val Client.recordStatus get() = recordStatusOf(status?.code)

internal enum class ClientSort { Name, AccountNumber, ActivationDate, ExternalId }

internal sealed interface ClientListAction {
    /** The pull gesture — the original's `refreshClientList`. */
    data object Refresh : ClientListAction
    data class QueryChanged(val value: String) : ClientListAction
    data class SortChanged(val value: ClientSort?) : ClientListAction

    /** The status chip row — single-select; [StatusFilter.All] clears it. */
    data class StatusSelected(val value: StatusFilter) : ClientListAction
    data class OfficeFilterToggled(val value: String) : ClientListAction
    data object FiltersCleared : ClientListAction

    /** The sheet's Reset — sort back to the server's order and no office; search and status stay. */
    data object SheetReset : ClientListAction
    data object FilterVisibilityToggled : ClientListAction
    data class ClientClicked(val clientId: Int) : ClientListAction
    data object CreateClientClicked : ClientListAction
    data object Retry : ClientListAction
}

internal sealed interface ClientListEvent {
    data class OpenClient(val clientId: Int) : ClientListEvent
    data object CreateClient : ClientListEvent
}
