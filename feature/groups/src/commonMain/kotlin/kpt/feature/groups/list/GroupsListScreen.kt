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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.screen.DefaultErrorContent
import kpt.core.base.ui.screen.RefreshableScreenContent
import kpt.core.designsystem.fieldofficer.component.AppOutlinedTextField
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.group.Group
import kpt.core.ui.portfolio.IconTile
import kpt.core.ui.portfolio.ListMessage
import kpt.core.ui.portfolio.MetaItem
import kpt.core.ui.portfolio.MetaRow
import kpt.core.ui.portfolio.OfficerItem
import kpt.core.ui.portfolio.OfflineListBanner
import kpt.core.ui.portfolio.PortfolioCard
import kpt.core.ui.portfolio.RecordDateItem
import kpt.core.ui.portfolio.SkeletonCard
import kpt.core.ui.portfolio.StatusFilterRow
import kpt.core.ui.portfolio.portfolioColumns
import kpt.core.ui.portfolio.recordDateOf
import kpt.feature.groups.generated.resources.Res
import kpt.feature.groups.generated.resources.feature_groups_count
import kpt.feature.groups.generated.resources.feature_groups_count_filtered
import kpt.feature.groups.generated.resources.feature_groups_create_title
import kpt.feature.groups.generated.resources.feature_groups_empty_body
import kpt.feature.groups.generated.resources.feature_groups_empty_title
import kpt.feature.groups.generated.resources.feature_groups_filter
import kpt.feature.groups.generated.resources.feature_groups_filter_clear
import kpt.feature.groups.generated.resources.feature_groups_filtered_empty_body
import kpt.feature.groups.generated.resources.feature_groups_filtered_empty_title
import kpt.feature.groups.generated.resources.feature_groups_list_center
import kpt.feature.groups.generated.resources.feature_groups_office
import kpt.feature.groups.generated.resources.feature_groups_search_hint
import kpt.feature.groups.generated.resources.feature_groups_sort_account
import kpt.feature.groups.generated.resources.feature_groups_sort_activation
import kpt.feature.groups.generated.resources.feature_groups_sort_by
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
    val rows by viewModel.screenState.collectAsStateWithLifecycle()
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
    Scaffold(
        modifier = modifier.fillMaxSize().testTag(GroupsListTestTags.SCREEN),
        floatingActionButton = {
            onCreateGroup?.let { create ->
                ExtendedFloatingActionButton(
                    onClick = create,
                    icon = { Icon(AppIcons.Add, contentDescription = null) },
                    text = { Text(stringResource(Res.string.feature_groups_create_title)) },
                    modifier = Modifier.testTag(GroupsListTestTags.CREATE),
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!isOnline) OfflineListBanner()
            // No TopAppBar: Groups is a TAB ROOT and the dashboard shell draws one bar above every tab root.
            Column(
                modifier = Modifier.padding(horizontal = KptTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
            ) {
                if (rows !is ScreenState.Empty) {
                    Toolbar(ui, onAction)
                    StatusFilterRow(
                        selected = ui.status,
                        counts = view?.counts,
                        onSelect = { onAction(GroupsListAction.StatusSelected(it)) },
                    )
                    if (ui.filtersVisible) FilterPanel(ui, view?.offices.orEmpty(), onAction)
                }
                if (view != null) ResultCount(ui, view)
            }

            val retry = {
                if (ui.isFiltering) onAction(GroupsListAction.FiltersCleared) else onAction(GroupsListAction.Retry)
            }
            RefreshableScreenContent(
                state = rows,
                onRefresh = { onAction(GroupsListAction.Refresh) },
                loading = { SkeletonGrid() },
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
                if (loaded.rows.isEmpty()) {
                    ListMessage(
                        icon = AppIcons.Search,
                        title = stringResource(Res.string.feature_groups_filtered_empty_title),
                        body = stringResource(Res.string.feature_groups_filtered_empty_body),
                        actionLabel = stringResource(Res.string.feature_groups_filter_clear),
                        onAction = { onAction(GroupsListAction.FiltersCleared) },
                        modifier = Modifier.testTag(GroupsListTestTags.FILTERED_EMPTY),
                    )
                } else {
                    GroupGrid(loaded, rowsClickable, onAction)
                }
            }
        }
    }
}

@Composable
private fun Toolbar(ui: GroupsListState, onAction: (GroupsListAction) -> Unit) {
    Row(
        modifier = Modifier.testTag(GroupsListTestTags.TOOLBAR),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        AppOutlinedTextField(
            value = ui.query,
            onValueChange = { onAction(GroupsListAction.QueryChanged(it)) },
            label = stringResource(Res.string.feature_groups_search_hint),
            leadingIcon = AppIcons.Search,
            showClearIcon = ui.query.isNotEmpty(),
            onClickClearIcon = { onAction(GroupsListAction.QueryChanged("")) },
            modifier = Modifier.weight(1f).testTag(GroupsListTestTags.SEARCH),
        )
        IconButton(
            onClick = { onAction(GroupsListAction.FilterVisibilityToggled) },
            modifier = Modifier.testTag(GroupsListTestTags.FILTER_TOGGLE),
        ) {
            // A dot when a sort or office filter is set, so a hidden panel never hides an active filter.
            BadgedBox(badge = { if (ui.sort != null || ui.selectedOffices.isNotEmpty()) Badge() }) {
                Icon(AppIcons.FilterList, contentDescription = stringResource(Res.string.feature_groups_filter))
            }
        }
    }
}

@Composable
private fun FilterPanel(ui: GroupsListState, offices: List<String>, onAction: (GroupsListAction) -> Unit) {
    Column(
        modifier = Modifier.testTag(GroupsListTestTags.FILTERS),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        Text(stringResource(Res.string.feature_groups_sort_by), style = KptTheme.typography.labelLarge)
        ChipRow {
            GroupsSort.entries.forEach { sort ->
                FilterChip(
                    selected = ui.sort == sort,
                    // Tapping the active sort clears it — back to the server's order.
                    onClick = { onAction(GroupsListAction.SortChanged(sort.takeIf { ui.sort != it })) },
                    label = { Text(stringResource(sort.labelRes())) },
                )
            }
        }
        if (offices.size > 1) {
            Text(stringResource(Res.string.feature_groups_office), style = KptTheme.typography.labelLarge)
            ChipRow {
                // Derived from the loaded rows, never a second fetch.
                offices.forEach { office ->
                    FilterChip(
                        selected = office in ui.selectedOffices,
                        onClick = { onAction(GroupsListAction.OfficeFilterToggled(office)) },
                        label = { Text(office) },
                    )
                }
            }
        }
        TextButton(
            onClick = { onAction(GroupsListAction.FiltersCleared) },
            modifier = Modifier.testTag(GroupsListTestTags.CLEAR_FILTERS),
        ) {
            Text(stringResource(Res.string.feature_groups_filter_clear))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) { content() }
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

@Composable
private fun GroupGrid(view: GroupsListView, rowsClickable: Boolean, onAction: (GroupsListAction) -> Unit) {
    BoxWithConstraints {
        LazyVerticalGrid(
            columns = GridCells.Fixed(portfolioColumns(maxWidth)),
            // Bottom padding keeps the extended FAB off the last card.
            contentPadding = PaddingValues(
                start = KptTheme.spacing.md,
                end = KptTheme.spacing.md,
                top = KptTheme.spacing.sm,
                bottom = FAB_CLEARANCE,
            ),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            modifier = Modifier.testTag(GroupsListTestTags.GRID),
        ) {
            items(view.rows, key = { it.id ?: it.hashCode() }) { group ->
                // Bound to a local: `id` is a nullable property of a class in another module.
                val groupId = group.id
                GroupsCard(
                    group = group,
                    showOffice = view.showOffice,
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

@Composable
private fun SkeletonGrid() {
    BoxWithConstraints {
        LazyVerticalGrid(
            columns = GridCells.Fixed(portfolioColumns(maxWidth)),
            contentPadding = PaddingValues(KptTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            modifier = Modifier.testTag(GroupsListTestTags.SKELETON),
        ) {
            items(SKELETON_CARDS) { SkeletonCard() }
        }
    }
}

/**
 * One group — everything on it comes from the list response, no per-row request. The tick marks a
 * group saved on the device through Settings → Offline sync.
 */
@Composable
internal fun GroupsCard(
    group: Group,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showOffice: Boolean = false,
) {
    PortfolioCard(
        title = group.name ?: stringResource(Res.string.feature_groups_unnamed),
        status = group.recordStatus,
        serverStatusLabel = group.status?.value,
        accountLine = listOfNotNull("#${group.accountNo.orEmpty()}", group.externalId).joinToString(" · "),
        leading = { IconTile(AppIcons.Groups) },
        onClick = onClick,
        synced = group.sync,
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
private val FAB_CLEARANCE = 96.dp
