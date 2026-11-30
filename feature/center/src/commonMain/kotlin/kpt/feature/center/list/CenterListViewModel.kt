/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.center.list

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.stateIn
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.combineContent
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.center.CenterRepository
import kpt.core.model.center.Center
import kpt.core.ui.portfolio.StatusFilter
import kpt.core.ui.portfolio.activationSortKey
import kpt.core.ui.portfolio.recordStatusOf
import kpt.core.ui.portfolio.statusCounts

/**
 * The center list — ported from `6b66e8a43:feature/center/centerList/ui/CenterListViewModel.kt`.
 *
 * ## What the port drops
 *
 * The original paged manually: `loadCentersPaged(limit, offset)` into a mutable list, a
 * `isLastPage` flag, and a `loadMore()` the screen called from a scroll listener. It also carried
 * the same `userStatus`-flag read-path branch the client list had — `if (userStatus)
 * loadCentersFromDb() else loadCentersFromApi()`.
 *
 * `centersStream()` serves cache-first with a background refresh, so both the branch and the
 * hand-rolled paging state leave this screen. If server-side paging is wanted back, it belongs in
 * the Store as a `PagingScreenStream`, not as list bookkeeping in a ViewModel — which is exactly
 * the mistake that made the original's `isLastPage` disagree with its list after a refresh.
 *
 * The original's long-press selection + Download is gone too (operator decision 2026-11-30):
 * choosing centres to keep on the device is Settings → Offline sync's job, and two ways into one
 * background download was one too many.
 *
 * Mirrors [kpt.feature.client.list.ClientListViewModel] deliberately: same stream subscription,
 * same derived-view state. Two list screens over the same substrate that behave differently are
 * two screens to debug.
 */
internal class CenterListViewModel(
    repository: CenterRepository,
    networkMonitor: NetworkMonitor,
) : BaseViewModel<CenterListState, CenterListEvent, CenterListAction>(CenterListState()) {

    private val stream = repository.centersStream(viewModelScope)

    /**
     * The rows to render — the stream combined with the screen's own filter state.
     *
     * `stateIn(..., WhileSubscribed, ...)`, NOT an `init{}` collector. The first cut of this file
     * hand-lifted the stream with `.onEach { mutableStateFlow.value = … }.launchIn(viewModelScope)`,
     * which the template forbids in as many words ("the VM never hand-lifts a Flow into
     * ScreenState") — and the reason is not style. `launchIn(viewModelScope)` collects for the
     * ViewModel's WHOLE LIFETIME, so a tab the user is not looking at keeps its Store subscription
     * and its background refreshes alive. With four tabs that is four live refresh loops where
     * there should be one. `WhileSubscribed` stops the upstream 5s after the last collector
     * detaches, and restarts it on return.
     *
     * The filter state is COMBINED in rather than folded into the data: it is UI state the screen
     * also reads directly (to draw the chips), so it belongs on `stateFlow`, not inside the
     * content.
     */
    val screenState: StateFlow<ScreenState<CenterListView>> =
        stream.state.applyFilters(stateFlow)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), ScreenState.Loading)

    /** False while the device is offline: the list is the saved copy and the Create FAB is hidden. */
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), true)

    /** Re-run the read. Wired to `ScreenContent`'s retry. */
    fun onRetry() = stream.retry()

    override fun handleAction(action: CenterListAction) {
        when (action) {
            is CenterListAction.QueryChanged ->
                mutableStateFlow.value = state.copy(query = action.value)

            is CenterListAction.SortChanged ->
                mutableStateFlow.value = state.copy(sort = action.value)

            is CenterListAction.StatusSelected ->
                mutableStateFlow.value = state.copy(status = action.value)

            is CenterListAction.OfficeFilterToggled ->
                mutableStateFlow.value = state.copy(
                    selectedOffices = state.selectedOffices.toggle(action.value),
                )

            CenterListAction.FiltersCleared ->
                mutableStateFlow.value = state.copy(
                    status = StatusFilter.All,
                    selectedOffices = emptySet(),
                    query = "",
                )

            CenterListAction.SheetReset ->
                mutableStateFlow.value = state.copy(sort = null, selectedOffices = emptySet())

            CenterListAction.FilterVisibilityToggled ->
                mutableStateFlow.value = state.copy(filtersVisible = !state.filtersVisible)

            is CenterListAction.CenterClicked -> sendEvent(CenterListEvent.OpenCenter(action.centerId))

            CenterListAction.CreateCenterClicked -> sendEvent(CenterListEvent.CreateCenter)

            CenterListAction.Retry -> onRetry()
            // Pull-to-refresh: a FORCED fetch, so a center changed on the server shows without waiting
            // for the cache TTL.
            CenterListAction.Refresh -> stream.refresh(forceFresh = true)
        }
    }

    private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value

    private companion object {
        /** Template default — long enough to survive a rotation or a brief tab switch. */
        const val STATE_TIMEOUT_MS = 5_000L
    }
}

/**
 * Filter, search and sort, as a PURE function of the loaded rows and the screen's filter state.
 *
 * Kept out of the ViewModel so it stays unit-testable without a ViewModel or a dispatcher —
 * `CenterListStateTest` exercises it directly. A filter matching nothing is Content with empty
 * [CenterListView.rows] (filtered-empty, offers Clear filters); [ScreenState.Empty] stays "this
 * officer services no centers", so the two no longer render the same.
 */
internal fun Flow<ScreenState<List<Center>>>.applyFilters(
    ui: Flow<CenterListState>,
): Flow<ScreenState<CenterListView>> =
    combineContent(ui) { rows, filters, _ -> rows.viewFor(filters) }

/** The view of [this] loaded rows under [ui]. Counts follow search and office, never the status chip itself. */
internal fun List<Center>.viewFor(ui: CenterListState): CenterListView {
    val narrowed = filter { center ->
        val officeOk = ui.selectedOffices.isEmpty() || center.officeName in ui.selectedOffices
        val queryOk = ui.query.isBlank() ||
            center.name?.contains(ui.query, ignoreCase = true) == true ||
            center.accountNo?.contains(ui.query, ignoreCase = true) == true ||
            center.externalId?.contains(ui.query, ignoreCase = true) == true
        officeOk && queryOk
    }
    return CenterListView(
        rows = narrowed.filter { ui.status.matches(it.recordStatus) }.sortedFor(ui.sort),
        counts = statusCounts(narrowed) { it.recordStatus },
        total = size,
        offices = mapNotNull { it.officeName }.distinct().sorted(),
    )
}

/** The rows [ui] keeps, in [ui]'s order. Loading/Error never reach here — [combineContent] passes them through. */
internal fun List<Center>.filteredFor(ui: CenterListState): List<Center> = viewFor(ui).rows

private fun List<Center>.sortedFor(sort: CenterSort?): List<Center> = when (sort) {
    CenterSort.Name -> sortedBy { it.name?.lowercase() }
    CenterSort.AccountNumber -> sortedBy { it.accountNo }
    CenterSort.ActivationDate -> sortedBy { activationSortKey(it.activationDate) }
    null -> this
}

/** The center's lifecycle state, from its `groupingStatusType.*` code. */
internal val Center.recordStatus get() = recordStatusOf(status?.code)

/**
 * What the screen renders for loaded data: the visible [rows], the status chip [counts], the
 * [total] loaded and the [offices] the office filter offers. Empty [rows] with a non-zero [total]
 * is the filtered-empty state.
 */
internal data class CenterListView(
    val rows: List<Center>,
    val counts: Map<StatusFilter, Int>,
    val total: Int,
    val offices: List<String>,
) {
    /** True when the loaded rows span more than one office — only then is the office worth a line. */
    val showOffice: Boolean get() = offices.size > 1
}

/**
 * The screen's own UI state — what the FILTER CHIPS show. The loaded rows are NOT here; they live
 * on [CenterListViewModel.screenState], which is the stream. Holding both in one object is what
 * made the first cut hand-lift the stream into it on every emission.
 */
internal data class CenterListState(
    val query: String = "",
    val sort: CenterSort? = null,
    val status: StatusFilter = StatusFilter.All,
    val selectedOffices: Set<String> = emptySet(),
    val filtersVisible: Boolean = false,
) {
    /** Any search, status or office filter on — the count line reads "n of total". */
    val isFiltering: Boolean get() = query.isNotBlank() || status != StatusFilter.All || selectedOffices.isNotEmpty()

    /** The badge on the sort-and-filter button: a chosen sort counts one, each office one. */
    val activeFilters: Int get() = (if (sort != null) 1 else 0) + selectedOffices.size
}

internal enum class CenterSort { Name, AccountNumber, ActivationDate }

internal sealed interface CenterListAction {
    /** The pull gesture. */
    data object Refresh : CenterListAction
    data class QueryChanged(val value: String) : CenterListAction
    data class SortChanged(val value: CenterSort?) : CenterListAction

    /** The status chip row — single-select; [StatusFilter.All] clears it. */
    data class StatusSelected(val value: StatusFilter) : CenterListAction
    data class OfficeFilterToggled(val value: String) : CenterListAction
    data object FiltersCleared : CenterListAction

    /** The sheet's Reset — sort back to the server's order and no office; search and status stay. */
    data object SheetReset : CenterListAction
    data object FilterVisibilityToggled : CenterListAction
    data class CenterClicked(val centerId: Int) : CenterListAction
    data object CreateCenterClicked : CenterListAction
    data object Retry : CenterListAction
}

internal sealed interface CenterListEvent {
    data class OpenCenter(val centerId: Int) : CenterListEvent
    data object CreateCenter : CenterListEvent
}
