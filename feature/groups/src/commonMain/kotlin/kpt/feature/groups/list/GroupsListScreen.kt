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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.screen.DefaultErrorContent
import kpt.core.base.ui.screen.RefreshableScreenContent
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.group.Group
import kpt.core.ui.portfolio.ActiveOfficeChips
import kpt.core.ui.portfolio.IconTile
import kpt.core.ui.portfolio.ListMessage
import kpt.core.ui.portfolio.MetaItem
import kpt.core.ui.portfolio.MetaRow
import kpt.core.ui.portfolio.OfficerItem
import kpt.core.ui.portfolio.OfflineListBanner
import kpt.core.ui.portfolio.PortfolioCard
import kpt.core.ui.portfolio.PortfolioGrid
import kpt.core.ui.portfolio.PortfolioSearchBar
import kpt.core.ui.portfolio.RecordDateItem
import kpt.core.ui.portfolio.SkeletonCard
import kpt.core.ui.portfolio.SortFilterSheet
import kpt.core.ui.portfolio.StatusFilterRow
import kpt.core.ui.portfolio.SummaryLine
import kpt.core.ui.portfolio.recordDateOf
import kpt.feature.groups.generated.resources.Res
import kpt.feature.groups.generated.resources.feature_groups_count
import kpt.feature.groups.generated.resources.feature_groups_count_filtered
import kpt.feature.groups.generated.resources.feature_groups_create_title
import kpt.feature.groups.generated.resources.feature_groups_empty_body
import kpt.feature.groups.generated.resources.feature_groups_empty_title
import kpt.feature.groups.generated.resources.feature_groups_filter_clear
import kpt.feature.groups.generated.resources.feature_groups_filtered_empty_body
import kpt.feature.groups.generated.resources.feature_groups_filtered_empty_title
import kpt.feature.groups.generated.resources.feature_groups_list_center
import kpt.feature.groups.generated.resources.feature_groups_sort_account
import kpt.feature.groups.generated.resources.feature_groups_sort_activation
import kpt.feature.groups.generated.resources.feature_groups_sort_name
import kpt.feature.groups.generated.resources.feature_groups_unnamed
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun GroupsListScreen(
    onGroupClick: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
    /**
     * Open the create-group form. `null` keeps the FAB absent for any caller that has no destination.
     */
    onCreateGroup: (() -> Unit)? = null,
    viewModel: GroupsListViewModel = koinViewModel(),
) {
    // TWO flows: `screenState` is the stream (collected WhileSubscribed, so it stops off-screen);
    // `stateFlow` is the screen's own filter state, which the chips read.
    val rows by viewModel.screenState.state.collectAsStateWithLifecycle(ScreenState.Loading)
    val ui by viewModel.stateFlow.collectAsStateWithLifecycle()
    val online by viewModel.isOnline.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is GroupsListEvent.OpenGroup -> onGroupClick?.invoke(event.groupId)
            }
        }
    }

    GroupsListContent(
        ui = ui,
        rows = rows,
        onAction = { viewModel.actionChannel.trySend(it) },
        rowsClickable = onGroupClick != null,
        // Creating needs the server, so the FAB goes while offline.
        onCreateGroup = onCreateGroup?.takeIf { online },
        isOnline = online,
        modifier = modifier,
    )
}

/** Stateless half, so the render is testable without Koin or a signed-in session. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GroupsListContent(
    ui: GroupsListState,
    rows: ScreenState<GroupsListView>,
    onAction: (GroupsListAction) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Whether a row has somewhere to go. Rows render WITHOUT a click rather than with one that does
     * nothing when there is no destination (RULE-IMPL-DEAD-CLICKABLE-001).
     */
    rowsClickable: Boolean = true,
    /** Open the create-group form, or `null` when no destination exists — the FAB is then ABSENT. */
    onCreateGroup: (() -> Unit)? = null,
    /** False shows the offline banner: the rows are the copy saved on the device. */
    isOnline: Boolean = true,
) {
    val view = (rows as? ScreenState.Content)?.data
    // The keyboard covers the bottom of the screen while searching; the FAB would ride on top of it.
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Scaffold(
        modifier = modifier.fillMaxSize().testTag(GroupsListTestTags.SCREEN),
        floatingActionButton = {
            if (!typing) {
                onCreateGroup?.let { create ->
                    ExtendedFloatingActionButton(
                        onClick = create,
                        icon = { Icon(AppIcons.Add, contentDescription = null) },
                        text = { Text(stringResource(Res.string.feature_groups_create_title)) },
                        containerColor = KptTheme.colorScheme.primary,
                        contentColor = KptTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag(GroupsListTestTags.CREATE),
                    )
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!isOnline) OfflineListBanner()
            // No TopAppBar: Groups is a TAB ROOT and the dashboard shell draws one bar above every tab
            // root. Only the pill search stays pinned; the chips and the summary line are the first
            // item of the list's own scroll, and sort + office live in a bottom sheet.
            if (rows !is ScreenState.Empty) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.xs)
                        .testTag(GroupsListTestTags.TOOLBAR),
                ) {
                    PortfolioSearchBar(
                        query = ui.query,
                        onQueryChange = { onAction(GroupsListAction.QueryChanged(it)) },
                        activeFilters = ui.activeFilters,
                        onOpenFilters = { onAction(GroupsListAction.FilterVisibilityToggled) },
                    )
                }
            }
            if (ui.filtersVisible && view != null) FilterSheet(ui, view, onAction)

            val retry = {
                if (ui.isFiltering) onAction(GroupsListAction.FiltersCleared) else onAction(GroupsListAction.Retry)
            }
            RefreshableScreenContent(
                state = rows,
                onRefresh = { onAction(GroupsListAction.Refresh) },
                loading = { SkeletonGrid(ui, onAction) },
                empty = {
                    ListMessage(
                        icon = AppIcons.Groups,
                        title = stringResource(Res.string.feature_groups_empty_title),
                        body = stringResource(Res.string.feature_groups_empty_body),
                        modifier = Modifier.testTag(GroupsListTestTags.EMPTY),
                    )
                },
                error = { DefaultErrorContent(it, retry) },
                modifier = Modifier.fillMaxSize().testTag(GroupsListTestTags.REFRESH),
            ) { loaded, _ ->
                PortfolioGrid(
                    items = loaded.rows,
                    key = { it.id ?: it.hashCode() },
                    modifier = Modifier.testTag(GroupsListTestTags.GRID),
                    header = {
                        Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
                            ListHeader(ui, loaded, onAction)
                            if (loaded.rows.isEmpty()) {
                                ListMessage(
                                    icon = AppIcons.Search,
                                    title = stringResource(Res.string.feature_groups_filtered_empty_title),
                                    body = stringResource(Res.string.feature_groups_filtered_empty_body),
                                    actionLabel = stringResource(Res.string.feature_groups_filter_clear),
                                    onAction = { onAction(GroupsListAction.FiltersCleared) },
                                    modifier = Modifier.testTag(GroupsListTestTags.FILTERED_EMPTY),
                                )
                            }
                        }
                    },
                ) { group ->
                    // Bound to a local: `id` is a nullable property of a class in another module.
                    val groupId = group.id
                    GroupsCard(
                        group = group,
                        showOffice = loaded.showOffice,
                        highlight = ui.query,
                        onClick = if (groupId != null && rowsClickable) {
                            { onAction(GroupsListAction.GroupClicked(groupId)) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}

/** Sort and office in the shared bottom sheet; the footer's count is the live result. */
@Composable
private fun FilterSheet(ui: GroupsListState, view: GroupsListView, onAction: (GroupsListAction) -> Unit) {
    SortFilterSheet(
        sortOptions = GroupsSort.entries.map { stringResource(it.labelRes()) },
        selectedSort = ui.sort?.ordinal ?: -1,
        onSortSelected = { onAction(GroupsListAction.SortChanged(GroupsSort.entries.getOrNull(it))) },
        // Derived from the loaded rows, never a second fetch.
        offices = view.offices,
        selectedOffices = ui.selectedOffices,
        onToggleOffice = { onAction(GroupsListAction.OfficeFilterToggled(it)) },
        showCount = stringResource(Res.string.feature_groups_count, view.rows.size),
        onReset = { onAction(GroupsListAction.SheetReset) },
        onDismiss = { onAction(GroupsListAction.FilterVisibilityToggled) },
        modifier = Modifier.testTag(GroupsListTestTags.FILTERS),
    )
}

@Composable
private fun ResultCount(ui: GroupsListState, view: GroupsListView) {
    val text = if (ui.isFiltering) {
        stringResource(Res.string.feature_groups_count_filtered, view.rows.size, view.total)
    } else {
        stringResource(Res.string.feature_groups_count, view.total)
    }
    Text(
        text = text,
        style = KptTheme.typography.labelMedium,
        color = KptTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(GroupsListTestTags.COUNT),
    )
}

/** Status chips, the offices in force and the summary line — the list's first, scrolling item. */
@Composable
private fun ListHeader(ui: GroupsListState, view: GroupsListView, onAction: (GroupsListAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
        StatusFilterRow(
            selected = ui.status,
            counts = view.counts,
            onSelect = { onAction(GroupsListAction.StatusSelected(it)) },
        )
        ActiveOfficeChips(ui.selectedOffices, onRemove = { onAction(GroupsListAction.OfficeFilterToggled(it)) })
        SummaryLine(
            count = { ResultCount(ui, view) },
            sortLabel = ui.sort?.let { stringResource(it.labelRes()) },
            onSortClick = { onAction(GroupsListAction.FilterVisibilityToggled) },
        )
    }
}

@Composable
private fun SkeletonGrid(ui: GroupsListState, onAction: (GroupsListAction) -> Unit) {
    PortfolioGrid(
        items = List(SKELETON_CARDS) { it },
        key = { it },
        modifier = Modifier.testTag(GroupsListTestTags.SKELETON),
        header = {
            // Labels without counts while the first read is in flight.
            StatusFilterRow(
                selected = ui.status,
                counts = null,
                onSelect = { onAction(GroupsListAction.StatusSelected(it)) },
            )
        },
    ) { SkeletonCard() }
}

/**
 * One group — everything on it comes from the list response, no per-row request. The tick marks a
 * group saved on the device through Settings → Offline sync. [highlight] is the search text, shown in
 * bold in the name.
 */
@Composable
internal fun GroupsCard(
    group: Group,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showOffice: Boolean = false,
    highlight: String = "",
) {
    PortfolioCard(
        title = group.name ?: stringResource(Res.string.feature_groups_unnamed),
        status = group.recordStatus,
        serverStatusLabel = group.status?.value,
        accountLine = listOfNotNull("#${group.accountNo.orEmpty()}", group.externalId).joinToString(" · "),
        leading = { IconTile(AppIcons.Groups) },
        onClick = onClick,
        synced = group.sync,
        highlight = highlight,
        modifier = modifier.testTag(GroupsListTestTags.ROW),
    ) {
        group.centerName?.takeIf { it.isNotBlank() }?.let { center ->
            MetaItem(
                AppIcons.LocationOn,
                center,
                description = stringResource(Res.string.feature_groups_list_center, center),
            )
        }
        MetaRow {
            OfficerItem(group.staffName)
            RecordDateItem(recordDateOf(group.activationDate, group.timeline?.submittedOnDate, group.recordStatus))
            if (showOffice) group.officeName?.let { MetaItem(AppIcons.Business, it) }
        }
    }
}

private fun GroupsSort.labelRes() = when (this) {
    GroupsSort.Name -> Res.string.feature_groups_sort_name
    GroupsSort.AccountNumber -> Res.string.feature_groups_sort_account
    GroupsSort.ActivationDate -> Res.string.feature_groups_sort_activation
}

private const val SKELETON_CARDS = 4
