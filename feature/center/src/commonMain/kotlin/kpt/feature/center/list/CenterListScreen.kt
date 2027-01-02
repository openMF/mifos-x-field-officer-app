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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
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
import kpt.core.model.center.Center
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
import kpt.feature.center.generated.resources.Res
import kpt.feature.center.generated.resources.feature_center_create_new_center
import kpt.feature.center.generated.resources.feature_center_empty_body
import kpt.feature.center.generated.resources.feature_center_empty_title
import kpt.feature.center.generated.resources.feature_center_filter_clear
import kpt.feature.center.generated.resources.feature_center_filtered_empty_body
import kpt.feature.center.generated.resources.feature_center_filtered_empty_title
import kpt.feature.center.generated.resources.feature_center_result_count
import kpt.feature.center.generated.resources.feature_center_result_count_filtered
import kpt.feature.center.generated.resources.feature_center_sort_account
import kpt.feature.center.generated.resources.feature_center_sort_activation
import kpt.feature.center.generated.resources.feature_center_sort_name
import kpt.feature.center.generated.resources.feature_center_unnamed
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun CenterListScreen(
    onCenterClick: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
    /** The original's create-center FAB. Null draws no FAB — never one that goes nowhere. */
    onCreateCenter: (() -> Unit)? = null,
    viewModel: CenterListViewModel = koinViewModel(),
) {
    // TWO flows, deliberately. `screenState` is the stream, collected `WhileSubscribed` so it stops
    // when this screen is not on display. `stateFlow` is the screen's own filter state.
    val rows by viewModel.screenState.state.collectAsStateWithLifecycle(ScreenState.Loading)
    val ui by viewModel.stateFlow.collectAsStateWithLifecycle()
    val online by viewModel.isOnline.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is CenterListEvent.OpenCenter -> onCenterClick?.invoke(event.centerId)
                CenterListEvent.CreateCenter -> onCreateCenter?.invoke()
            }
        }
    }

    CenterListContent(
        ui = ui,
        rows = rows,
        onAction = { viewModel.actionChannel.trySend(it) },
        rowsClickable = onCenterClick != null,
        canCreate = onCreateCenter != null && online,
        isOnline = online,
        modifier = modifier,
    )
}

/** Stateless half, so the render is testable without Koin or a signed-in session. */
@Composable
internal fun CenterListContent(
    ui: CenterListState,
    rows: ScreenState<CenterListView>,
    onAction: (CenterListAction) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Whether a row has somewhere to go. Rows render WITHOUT a click rather than with one that does
     * nothing when there is no destination (RULE-IMPL-DEAD-CLICKABLE-001).
     */
    rowsClickable: Boolean = true,
    /** Whether create-center is offered: the caller wires it, and the device is online. */
    canCreate: Boolean = false,
    /** False shows the offline banner: the rows are the copy saved on the device. */
    isOnline: Boolean = true,
) {
    val view = (rows as? ScreenState.Content)?.data
    // The keyboard covers the bottom of the screen while searching; the FAB would ride on top of it.
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Scaffold(
        modifier = modifier.fillMaxSize().testTag(CenterListTestTags.SCREEN),
        floatingActionButton = {
            if (canCreate && !typing) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(CenterListAction.CreateCenterClicked) },
                    icon = { Icon(AppIcons.Add, contentDescription = null) },
                    text = { Text(stringResource(Res.string.feature_center_create_new_center)) },
                    containerColor = KptTheme.colorScheme.primary,
                    contentColor = KptTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag(CenterListTestTags.CREATE),
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!isOnline) Box(Modifier.testTag(CenterListTestTags.OFFLINE)) { OfflineListBanner() }
            // No TopAppBar: Centers is a TAB ROOT and the dashboard shell draws one bar above every
            // tab root. Only the pill search stays pinned; the chips and the summary line are the
            // first item of the list's own scroll, and sort + office live in a bottom sheet.
            if (rows !is ScreenState.Empty) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.xs)
                        .testTag(CenterListTestTags.SEARCH),
                ) {
                    PortfolioSearchBar(
                        query = ui.query,
                        onQueryChange = { onAction(CenterListAction.QueryChanged(it)) },
                        activeFilters = ui.activeFilters,
                        onOpenFilters = { onAction(CenterListAction.FilterVisibilityToggled) },
                    )
                }
            }
            if (ui.filtersVisible && view != null) FilterSheet(ui, view, onAction)

            RefreshableScreenContent(
                state = rows,
                onRefresh = { onAction(CenterListAction.Refresh) },
                loading = { SkeletonGrid(ui, onAction) },
                empty = {
                    ListMessage(
                        icon = AppIcons.LocationOn,
                        title = stringResource(Res.string.feature_center_empty_title),
                        body = stringResource(Res.string.feature_center_empty_body),
                        modifier = Modifier.testTag(CenterListTestTags.EMPTY),
                    )
                },
                error = { DefaultErrorContent(it, { onAction(CenterListAction.Retry) }) },
                modifier = Modifier.fillMaxSize().testTag(CenterListTestTags.REFRESH),
            ) { loaded, _ ->
                PortfolioGrid(
                    items = loaded.rows,
                    key = { it.id ?: it.hashCode() },
                    modifier = Modifier.testTag(CenterListTestTags.GRID),
                    header = {
                        Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
                            ListHeader(ui, loaded, onAction)
                            if (loaded.rows.isEmpty()) {
                                ListMessage(
                                    icon = AppIcons.Search,
                                    title = stringResource(Res.string.feature_center_filtered_empty_title),
                                    body = stringResource(Res.string.feature_center_filtered_empty_body),
                                    actionLabel = stringResource(Res.string.feature_center_filter_clear),
                                    onAction = { onAction(CenterListAction.FiltersCleared) },
                                    modifier = Modifier.testTag(CenterListTestTags.FILTERED_EMPTY),
                                )
                            }
                        }
                    },
                ) { center ->
                    // Bound to a local: `id` is a nullable property of a class in another module, so
                    // the compiler cannot smart-cast it inside the lambda.
                    val centerId = center.id
                    CenterCard(
                        center = center,
                        showOffice = loaded.showOffice,
                        highlight = ui.query,
                        onClick = if (rowsClickable && centerId != null) {
                            { onAction(CenterListAction.CenterClicked(centerId)) }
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
private fun FilterSheet(ui: CenterListState, view: CenterListView, onAction: (CenterListAction) -> Unit) {
    SortFilterSheet(
        sortOptions = CenterSort.entries.map { stringResource(it.labelRes()) },
        selectedSort = ui.sort?.ordinal ?: -1,
        onSortSelected = { onAction(CenterListAction.SortChanged(CenterSort.entries.getOrNull(it))) },
        // Derived from the loaded rows, never a second fetch.
        offices = view.offices,
        selectedOffices = ui.selectedOffices,
        onToggleOffice = { onAction(CenterListAction.OfficeFilterToggled(it)) },
        showCount = stringResource(Res.string.feature_center_result_count, view.rows.size),
        onReset = { onAction(CenterListAction.SheetReset) },
        onDismiss = { onAction(CenterListAction.FilterVisibilityToggled) },
        modifier = Modifier.testTag(CenterListTestTags.FILTERS),
    )
}

@Composable
private fun ResultCount(ui: CenterListState, view: CenterListView) {
    val text = if (ui.isFiltering) {
        stringResource(Res.string.feature_center_result_count_filtered, view.rows.size, view.total)
    } else {
        stringResource(Res.string.feature_center_result_count, view.total)
    }
    Text(
        text = text,
        style = KptTheme.typography.labelMedium,
        color = KptTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(CenterListTestTags.RESULT_COUNT),
    )
}

/** Status chips, the offices in force and the summary line — the list's first, scrolling item. */
@Composable
private fun ListHeader(ui: CenterListState, view: CenterListView, onAction: (CenterListAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
        StatusFilterRow(
            selected = ui.status,
            counts = view.counts,
            onSelect = { onAction(CenterListAction.StatusSelected(it)) },
        )
        ActiveOfficeChips(ui.selectedOffices, onRemove = { onAction(CenterListAction.OfficeFilterToggled(it)) })
        SummaryLine(
            count = { ResultCount(ui, view) },
            sortLabel = ui.sort?.let { stringResource(it.labelRes()) },
            onSortClick = { onAction(CenterListAction.FilterVisibilityToggled) },
        )
    }
}

@Composable
private fun SkeletonGrid(ui: CenterListState, onAction: (CenterListAction) -> Unit) {
    PortfolioGrid(
        items = List(SKELETON_CARDS) { it },
        key = { it },
        modifier = Modifier.testTag(CenterListTestTags.SKELETON),
        header = {
            // Labels without counts while the first read is in flight.
            StatusFilterRow(
                selected = ui.status,
                counts = null,
                onSelect = { onAction(CenterListAction.StatusSelected(it)) },
            )
        },
    ) { SkeletonCard() }
}

/**
 * One center — everything on it comes from the list response, no per-row request. The tick marks a
 * center saved on the device through Settings → Offline sync. [highlight] is the search text, shown
 * in bold in the name.
 */
@Composable
internal fun CenterCard(
    center: Center,
    showOffice: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    highlight: String = "",
) {
    PortfolioCard(
        title = center.name ?: stringResource(Res.string.feature_center_unnamed),
        status = center.recordStatus,
        serverStatusLabel = center.status?.value,
        accountLine = listOfNotNull("#${center.accountNo.orEmpty()}", center.externalId).joinToString(" · "),
        leading = { IconTile(AppIcons.LocationOn) },
        onClick = onClick,
        modifier = modifier.testTag(CenterListTestTags.ROW),
        synced = center.sync,
        highlight = highlight,
    ) {
        MetaRow {
            OfficerItem(center.staffName)
            RecordDateItem(recordDateOf(center.activationDate, center.timeline?.submittedOnDate, center.recordStatus))
            if (showOffice) center.officeName?.let { MetaItem(AppIcons.Business, it) }
        }
    }
}

private fun CenterSort.labelRes() = when (this) {
    CenterSort.Name -> Res.string.feature_center_sort_name
    CenterSort.AccountNumber -> Res.string.feature_center_sort_account
    CenterSort.ActivationDate -> Res.string.feature_center_sort_activation
}

private const val SKELETON_CARDS = 6
