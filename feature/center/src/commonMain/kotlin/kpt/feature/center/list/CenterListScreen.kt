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
import kpt.core.model.center.Center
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
import kpt.feature.center.generated.resources.Res
import kpt.feature.center.generated.resources.feature_center_create_new_center
import kpt.feature.center.generated.resources.feature_center_empty_body
import kpt.feature.center.generated.resources.feature_center_empty_title
import kpt.feature.center.generated.resources.feature_center_filter
import kpt.feature.center.generated.resources.feature_center_filter_clear
import kpt.feature.center.generated.resources.feature_center_filtered_empty_body
import kpt.feature.center.generated.resources.feature_center_filtered_empty_title
import kpt.feature.center.generated.resources.feature_center_office
import kpt.feature.center.generated.resources.feature_center_result_count
import kpt.feature.center.generated.resources.feature_center_result_count_filtered
import kpt.feature.center.generated.resources.feature_center_search_hint
import kpt.feature.center.generated.resources.feature_center_sort_account
import kpt.feature.center.generated.resources.feature_center_sort_activation
import kpt.feature.center.generated.resources.feature_center_sort_by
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
    val rows by viewModel.screenState.collectAsStateWithLifecycle()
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
    Scaffold(
        modifier = modifier.fillMaxSize().testTag(CenterListTestTags.SCREEN),
        floatingActionButton = {
            if (canCreate) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(CenterListAction.CreateCenterClicked) },
                    icon = { Icon(AppIcons.Add, contentDescription = null) },
                    text = { Text(stringResource(Res.string.feature_center_create_new_center)) },
                    modifier = Modifier.testTag(CenterListTestTags.CREATE),
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!isOnline) Box(Modifier.testTag(CenterListTestTags.OFFLINE)) { OfflineListBanner() }
            // No TopAppBar: Centers is a TAB ROOT and the dashboard shell draws one bar above every
            // tab root.
            Column(
                modifier = Modifier.padding(horizontal = KptTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
            ) {
                if (rows !is ScreenState.Empty) {
                    Toolbar(ui, onAction)
                    if (ui.filtersVisible) FilterPanel(ui, view?.offices.orEmpty(), onAction)
                    StatusFilterRow(
                        selected = ui.status,
                        counts = view?.counts,
                        onSelect = { onAction(CenterListAction.StatusSelected(it)) },
                    )
                }
                if (view != null) ResultCount(ui, view)
            }

            RefreshableScreenContent(
                state = rows,
                onRefresh = { onAction(CenterListAction.Refresh) },
                loading = { SkeletonGrid() },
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
                if (loaded.rows.isEmpty()) {
                    ListMessage(
                        icon = AppIcons.Search,
                        title = stringResource(Res.string.feature_center_filtered_empty_title),
                        body = stringResource(Res.string.feature_center_filtered_empty_body),
                        actionLabel = stringResource(Res.string.feature_center_filter_clear),
                        onAction = { onAction(CenterListAction.FiltersCleared) },
                        modifier = Modifier.testTag(CenterListTestTags.FILTERED_EMPTY),
                    )
                } else {
                    CenterGrid(loaded, rowsClickable, onAction)
                }
            }
        }
    }
}

@Composable
private fun Toolbar(ui: CenterListState, onAction: (CenterListAction) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        AppOutlinedTextField(
            value = ui.query,
            onValueChange = { onAction(CenterListAction.QueryChanged(it)) },
            label = stringResource(Res.string.feature_center_search_hint),
            leadingIcon = AppIcons.Search,
            showClearIcon = ui.query.isNotEmpty(),
            onClickClearIcon = { onAction(CenterListAction.QueryChanged("")) },
            modifier = Modifier.weight(1f).testTag(CenterListTestTags.SEARCH),
        )
        IconButton(
            onClick = { onAction(CenterListAction.FilterVisibilityToggled) },
            modifier = Modifier.testTag(CenterListTestTags.FILTER_TOGGLE),
        ) {
            Icon(AppIcons.FilterList, contentDescription = stringResource(Res.string.feature_center_filter))
        }
    }
}

@Composable
private fun FilterPanel(ui: CenterListState, offices: List<String>, onAction: (CenterListAction) -> Unit) {
    Column(
        modifier = Modifier.testTag(CenterListTestTags.FILTERS),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        Text(stringResource(Res.string.feature_center_sort_by), style = KptTheme.typography.labelLarge)
        ChipRow {
            CenterSort.entries.forEach { sort ->
                FilterChip(
                    selected = ui.sort == sort,
                    // Tapping the active sort clears it — back to the server's order.
                    onClick = { onAction(CenterListAction.SortChanged(sort.takeIf { ui.sort != it })) },
                    label = { Text(stringResource(sort.labelRes())) },
                )
            }
        }
        if (offices.size > 1) {
            Text(stringResource(Res.string.feature_center_office), style = KptTheme.typography.labelLarge)
            ChipRow {
                // Derived from the loaded rows, never a second fetch.
                offices.forEach { office ->
                    FilterChip(
                        selected = office in ui.selectedOffices,
                        onClick = { onAction(CenterListAction.OfficeFilterToggled(office)) },
                        label = { Text(office) },
                    )
                }
            }
        }
        TextButton(
            onClick = { onAction(CenterListAction.FiltersCleared) },
            modifier = Modifier.testTag(CenterListTestTags.FILTERS_CLEAR),
        ) {
            Text(stringResource(Res.string.feature_center_filter_clear))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) { content() }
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

@Composable
private fun CenterGrid(view: CenterListView, rowsClickable: Boolean, onAction: (CenterListAction) -> Unit) {
    BoxWithConstraints {
        LazyVerticalGrid(
            columns = GridCells.Fixed(portfolioColumns(maxWidth)),
            // Bottom padding keeps the FAB off the last card.
            contentPadding = PaddingValues(
                start = KptTheme.spacing.md,
                end = KptTheme.spacing.md,
                top = KptTheme.spacing.sm,
                bottom = FAB_CLEARANCE,
            ),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            modifier = Modifier.testTag(CenterListTestTags.GRID),
        ) {
            items(view.rows, key = { it.id ?: it.hashCode() }) { center ->
                // Bound to a local: `id` is a nullable property of a class in another module, so the
                // compiler cannot smart-cast it inside the lambda.
                val centerId = center.id
                CenterCard(
                    center = center,
                    showOffice = view.showOffice,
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

@Composable
private fun SkeletonGrid() {
    BoxWithConstraints {
        LazyVerticalGrid(
            columns = GridCells.Fixed(portfolioColumns(maxWidth)),
            contentPadding = PaddingValues(KptTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            modifier = Modifier.testTag(CenterListTestTags.SKELETON),
        ) {
            items(SKELETON_CARDS) { SkeletonCard() }
        }
    }
}

/**
 * One center — everything on it comes from the list response, no per-row request. The tick marks a
 * center saved on the device through Settings → Offline sync.
 */
@Composable
internal fun CenterCard(
    center: Center,
    showOffice: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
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
private val FAB_CLEARANCE = 96.dp
