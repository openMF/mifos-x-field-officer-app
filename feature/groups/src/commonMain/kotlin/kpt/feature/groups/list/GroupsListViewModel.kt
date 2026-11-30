/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.groups.list

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.combineContent
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.group.GroupRepository
import kpt.core.model.group.Group
import kpt.core.ui.portfolio.StatusFilter
import kpt.core.ui.portfolio.activationSortKey
import kpt.core.ui.portfolio.recordStatusOf
import kpt.core.ui.portfolio.statusCounts

/**
 * The group list — ported from `6b66e8a43:feature/group/groupList/ui/GroupsListViewModel.kt`.
 *
 * ## What the port drops
 *
 * The original paged manually: `loadGroupsPaged(limit, offset)` into a mutable list, a
 * `isLastPage` flag, and a `loadMore()` the screen called from a scroll listener. It also carried
 * the same `userStatus`-flag read-path branch the client list had — `if (userStatus)
 * loadGroupsFromDb() else loadGroupsFromApi()`.
 *
 * `groupsStream()` serves cache-first with a background refresh, so both the branch and the
 * hand-rolled paging state leave this screen. If server-side paging is wanted back, it belongs in
 * the Store as a `PagingScreenStream`, not as list bookkeeping in a ViewModel — which is exactly
 * the mistake that made the original's `isLastPage` disagree with its list after a refresh.
 *
 * The original's long-press selection + Download is gone too (operator decision 2026-11-30):
 * choosing groups to keep on the device is Settings → Offline sync's job, and two ways into one
 * background download was one too many.
 *
 * Mirrors [kpt.feature.client.list.ClientListViewModel] deliberately: same stream subscription,
 * same derived-view state. Two list screens over the same substrate that behave differently are
 * two screens to debug.
 */
internal class GroupsListViewModel(
    repository: GroupRepository,
    networkMonitor: NetworkMonitor,
) : BaseViewModel<GroupsListState, GroupsListEvent, GroupsListAction>(GroupsListState()) {

    private val stream = repository.groupsStream(viewModelScope)

    /**
     * The rows to render — the stream combined with the screen's own filter state.
     *
     * `stateIn(..., WhileSubscribed, ...)`, NOT an `init{}` collector: `launchIn(viewModelScope)`
     * collects for the ViewModel's WHOLE LIFETIME, so a tab the user is not looking at would keep
     * its Store subscription and its background refreshes alive. `WhileSubscribed` stops the
     * upstream 5s after the last collector detaches, and restarts it on return.
     */
    val screenState: StateFlow<ScreenState<GroupsListView>> =
        stream.state.applyFilters(stateFlow)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), ScreenState.Loading)

    /** False while the device is offline: the list is the saved copy and the Create FAB is hidden. */
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), true)

    /** Re-run the read. Wired to `ScreenContent`'s retry. */
    fun onRetry() = stream.retry()

    override fun handleAction(action: GroupsListAction) {
        when (action) {
            is GroupsListAction.QueryChanged ->
                mutableStateFlow.value = state.copy(query = action.value)

            is GroupsListAction.SortChanged ->
                mutableStateFlow.value = state.copy(sort = action.value)

            is GroupsListAction.StatusSelected ->
                mutableStateFlow.value = state.copy(status = action.value)

            is GroupsListAction.OfficeFilterToggled ->
                mutableStateFlow.value = state.copy(
                    selectedOffices = state.selectedOffices.toggle(action.value),
                )

            GroupsListAction.FiltersCleared ->
                mutableStateFlow.value = state.copy(
                    status = StatusFilter.All,
                    selectedOffices = emptySet(),
                    query = "",
                )

            GroupsListAction.SheetReset ->
                mutableStateFlow.value = state.copy(sort = null, selectedOffices = emptySet())

            GroupsListAction.FilterVisibilityToggled ->
                mutableStateFlow.value = state.copy(filtersVisible = !state.filtersVisible)

            is GroupsListAction.GroupClicked -> sendEvent(GroupsListEvent.OpenGroup(action.groupId))

            GroupsListAction.Retry -> onRetry()
            // Pull-to-refresh: a FORCED fetch, or cache-first would re-serve the list until its TTL.
            GroupsListAction.Refresh -> stream.refresh(forceFresh = true)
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
 * `GroupsListStateTest` exercises it directly. A filter matching nothing stays Content with empty
 * [GroupsListView.rows] (the filtered-empty state, which offers Clear filters); [ScreenState.Empty]
 * is reserved for "this officer services no groups".
 */
internal fun Flow<ScreenState<List<Group>>>.applyFilters(
    ui: Flow<GroupsListState>,
): Flow<ScreenState<GroupsListView>> =
    combineContent(ui) { rows, filters, _ -> rows.viewFor(filters) }

/** The view of [this] loaded rows under [ui]. Counts follow search and office, never the status chip itself. */
internal fun List<Group>.viewFor(ui: GroupsListState): GroupsListView {
    val narrowed = filter { group ->
        val officeOk = ui.selectedOffices.isEmpty() || group.officeName in ui.selectedOffices
        val queryOk = ui.query.isBlank() ||
            group.name?.contains(ui.query, ignoreCase = true) == true ||
            group.accountNo?.contains(ui.query, ignoreCase = true) == true ||
            group.externalId?.contains(ui.query, ignoreCase = true) == true
        officeOk && queryOk
    }
    return GroupsListView(
        rows = narrowed.filter { ui.status.matches(it.recordStatus) }.sortedFor(ui.sort),
        counts = statusCounts(narrowed) { it.recordStatus },
        total = size,
        offices = mapNotNull { it.officeName }.distinct().sorted(),
    )
}

/** The rows [ui] keeps, in [ui]'s order. Loading/Error never reach here — [combineContent] passes them through. */
internal fun List<Group>.filteredFor(ui: GroupsListState): List<Group> = viewFor(ui).rows

private fun List<Group>.sortedFor(sort: GroupsSort?): List<Group> = when (sort) {
    GroupsSort.Name -> sortedBy { it.name?.lowercase() }
    GroupsSort.AccountNumber -> sortedBy { it.accountNo }
    GroupsSort.ActivationDate -> sortedBy { activationSortKey(it.activationDate) }
    null -> this
}

internal val Group.recordStatus get() = recordStatusOf(status?.code)

/**
 * What the screen renders for loaded data: the visible [rows], the status chip [counts], the
 * [total] loaded and the [offices] the office filter offers. An empty [rows] with a non-zero
 * [total] is the filtered-empty state.
 */
internal data class GroupsListView(
    val rows: List<Group>,
    val counts: Map<StatusFilter, Int>,
    val total: Int,
    val offices: List<String>,
) {
    /** True when the loaded rows span more than one office — only then is the office worth a line. */
    val showOffice: Boolean get() = offices.size > 1
}

/**
 * The screen's own UI state — what the FILTER CHIPS show. The loaded rows are NOT here; they live
 * on [GroupsListViewModel.screenState], which is the stream.
 */
internal data class GroupsListState(
    val query: String = "",
    val sort: GroupsSort? = null,
    val status: StatusFilter = StatusFilter.All,
    val selectedOffices: Set<String> = emptySet(),
    val filtersVisible: Boolean = false,
) {
    /** Any search, status or office filter on — the count line reads "n of total". */
    val isFiltering: Boolean get() = query.isNotBlank() || status != StatusFilter.All || selectedOffices.isNotEmpty()

    /** The badge on the sort-and-filter button: a chosen sort counts one, each office one. */
    val activeFilters: Int get() = (if (sort != null) 1 else 0) + selectedOffices.size
}

internal enum class GroupsSort { Name, AccountNumber, ActivationDate }

internal sealed interface GroupsListAction {
    /** The pull gesture — a forced refetch. */
    data object Refresh : GroupsListAction
    data class QueryChanged(val value: String) : GroupsListAction
    data class SortChanged(val value: GroupsSort?) : GroupsListAction

    /** The status chip row — single-select; [StatusFilter.All] clears it. */
    data class StatusSelected(val value: StatusFilter) : GroupsListAction
    data class OfficeFilterToggled(val value: String) : GroupsListAction
    data object FiltersCleared : GroupsListAction

    /** The sheet's Reset — sort back to the server's order and no office; search and status stay. */
    data object SheetReset : GroupsListAction
    data object FilterVisibilityToggled : GroupsListAction
    data class GroupClicked(val groupId: Int) : GroupsListAction
    data object Retry : GroupsListAction
}

internal sealed interface GroupsListEvent {
    data class OpenGroup(val groupId: Int) : GroupsListEvent
}
