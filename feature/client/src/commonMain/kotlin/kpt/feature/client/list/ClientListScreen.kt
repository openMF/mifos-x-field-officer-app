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

import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.contentDescription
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
import kpt.core.model.client.Client
import kpt.core.ui.portfolio.IconTile
import kpt.core.ui.portfolio.InitialsAvatar
import kpt.core.ui.portfolio.ListMessage
import kpt.core.ui.portfolio.MetaItem
import kpt.core.ui.portfolio.MetaRow
import kpt.core.ui.portfolio.OfficerItem
import kpt.core.ui.portfolio.OfflineListBanner
import kpt.core.ui.portfolio.PortfolioCard
import kpt.core.ui.portfolio.RecordDateItem
import kpt.core.ui.portfolio.SkeletonCard
import kpt.core.ui.portfolio.StatusFilterRow
import kpt.core.ui.portfolio.initialsOf
import kpt.core.ui.portfolio.portfolioColumns
import kpt.core.ui.portfolio.recordDateOf
import kpt.feature.client.generated.resources.Res
import kpt.feature.client.generated.resources.feature_client_business
import kpt.feature.client.generated.resources.feature_client_count
import kpt.feature.client.generated.resources.feature_client_count_filtered
import kpt.feature.client.generated.resources.feature_client_create
import kpt.feature.client.generated.resources.feature_client_empty_body
import kpt.feature.client.generated.resources.feature_client_empty_title
import kpt.feature.client.generated.resources.feature_client_filter_clear
import kpt.feature.client.generated.resources.feature_client_filtered_empty_body
import kpt.feature.client.generated.resources.feature_client_filtered_empty_title
import kpt.feature.client.generated.resources.feature_client_filters
import kpt.feature.client.generated.resources.feature_client_office
import kpt.feature.client.generated.resources.feature_client_search_hint
import kpt.feature.client.generated.resources.feature_client_sort_account
import kpt.feature.client.generated.resources.feature_client_sort_activation
import kpt.feature.client.generated.resources.feature_client_sort_by
import kpt.feature.client.generated.resources.feature_client_sort_external_id
import kpt.feature.client.generated.resources.feature_client_sort_name
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ClientListScreen(
    onClientClick: ((Int) -> Unit)?,
    onCreateClient: (() -> Unit)?,
    modifier: Modifier = Modifier,
    viewModel: ClientListViewModel = koinViewModel(),
) {
    // TWO flows: `screenState` is the stream (collected WhileSubscribed, so it stops when the
    // Clients tab is not on display); `stateFlow` is the filter state the chips read.
    val rows by viewModel.screenState.collectAsStateWithLifecycle()
    val ui by viewModel.stateFlow.collectAsStateWithLifecycle()
    val online by viewModel.isOnline.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ClientListEvent.OpenClient -> onClientClick?.invoke(event.clientId)
                ClientListEvent.CreateClient -> onCreateClient?.invoke()
            }
        }
    }

    ClientListContent(
        ui = ui,
        rows = rows,
        onAction = { viewModel.actionChannel.trySend(it) },
        rowsClickable = onClientClick != null,
        canCreate = onCreateClient != null && online,
        isOnline = online,
        modifier = modifier,
    )
}

/** Stateless half, so the render is testable without Koin or a signed-in session. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClientListContent(
    ui: ClientListState,
    rows: ScreenState<ClientListView>,
    onAction: (ClientListAction) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Whether a row has somewhere to go. Rows render WITHOUT a click rather than with one that does
     * nothing — a tap that silently does nothing is the dead-clickable defect
     * (RULE-IMPL-DEAD-CLICKABLE-001).
     */
    rowsClickable: Boolean = true,
    /** Whether create-client is offered: the caller supplies it, and the device is online. */
    canCreate: Boolean = true,
    /** False shows the offline banner: the rows are the copy saved on the device. */
    isOnline: Boolean = true,
) {
    val view = (rows as? ScreenState.Content)?.data
    Scaffold(
        modifier = modifier.fillMaxSize().testTag(ClientListTestTags.SCREEN),
        floatingActionButton = {
            if (canCreate) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(ClientListAction.CreateClientClicked) },
                    icon = { Icon(AppIcons.Add, contentDescription = null) },
                    text = { Text(stringResource(Res.string.feature_client_create)) },
                    modifier = Modifier.testTag(ClientListTestTags.CREATE),
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!isOnline) OfflineListBanner()
            // The screen's own TopAppBar is gone: Clients is a TAB ROOT, and the dashboard shell
            // draws one bar (hamburger + search + notifications) above every tab root.
            Column(
                modifier = Modifier.padding(horizontal = KptTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
            ) {
                if (rows !is ScreenState.Empty) {
                    Toolbar(ui, onAction)
                    StatusFilterRow(
                        selected = ui.status,
                        counts = view?.counts,
                        onSelect = { onAction(ClientListAction.StatusSelected(it)) },
                    )
                    if (ui.filtersVisible) FilterPanel(ui, view?.offices.orEmpty(), onAction)
                }
                if (view != null) ResultCount(ui, view)
            }

            val retry = {
                if (ui.isFiltering) onAction(ClientListAction.FiltersCleared) else onAction(ClientListAction.Retry)
            }
            // Pull-to-refresh, as in the original (`PullToRefreshBox` → `refreshClientList`). The
            // pull always refetches; the error state's button keeps its clear-filters-first retry.
            RefreshableScreenContent(
                state = rows,
                onRefresh = { onAction(ClientListAction.Refresh) },
                loading = { SkeletonGrid() },
                empty = {
                    ListMessage(
                        icon = AppIcons.People,
                        title = stringResource(Res.string.feature_client_empty_title),
                        body = stringResource(Res.string.feature_client_empty_body),
                        modifier = Modifier.testTag(ClientListTestTags.EMPTY),
                    )
                },
                error = { DefaultErrorContent(it, retry) },
                modifier = Modifier.fillMaxSize().testTag(ClientListTestTags.REFRESH),
            ) { loaded, _ ->
                if (loaded.rows.isEmpty()) {
                    ListMessage(
                        icon = AppIcons.Search,
                        title = stringResource(Res.string.feature_client_filtered_empty_title),
                        body = stringResource(Res.string.feature_client_filtered_empty_body),
                        actionLabel = stringResource(Res.string.feature_client_filter_clear),
                        onAction = { onAction(ClientListAction.FiltersCleared) },
                        modifier = Modifier.testTag(ClientListTestTags.FILTERED_EMPTY),
                    )
                } else {
                    ClientGrid(loaded, rowsClickable, onAction)
                }
            }
        }
    }
}

@Composable
private fun Toolbar(ui: ClientListState, onAction: (ClientListAction) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        AppOutlinedTextField(
            value = ui.query,
            onValueChange = { onAction(ClientListAction.QueryChanged(it)) },
            label = stringResource(Res.string.feature_client_search_hint),
            leadingIcon = AppIcons.Search,
            showClearIcon = ui.query.isNotEmpty(),
            onClickClearIcon = { onAction(ClientListAction.QueryChanged("")) },
            modifier = Modifier.weight(1f).testTag(ClientListTestTags.SEARCH),
        )
        IconButton(
            onClick = { onAction(ClientListAction.FilterVisibilityToggled) },
            modifier = Modifier.testTag(ClientListTestTags.FILTER_TOGGLE),
        ) {
            Icon(AppIcons.FilterList, contentDescription = stringResource(Res.string.feature_client_filters))
        }
    }
}

@Composable
private fun FilterPanel(ui: ClientListState, offices: List<String>, onAction: (ClientListAction) -> Unit) {
    Column(
        modifier = Modifier.testTag(ClientListTestTags.FILTERS),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        Text(stringResource(Res.string.feature_client_sort_by), style = KptTheme.typography.labelLarge)
        ChipRow {
            ClientSort.entries.forEach { sort ->
                FilterChip(
                    selected = ui.sort == sort,
                    // Tapping the active sort clears it — back to the server's order.
                    onClick = { onAction(ClientListAction.SortChanged(sort.takeIf { ui.sort != it })) },
                    label = { Text(stringResource(sort.labelRes())) },
                )
            }
        }
        if (offices.size > 1) {
            Text(stringResource(Res.string.feature_client_office), style = KptTheme.typography.labelLarge)
            ChipRow {
                // Derived from the loaded rows, never a second fetch.
                offices.forEach { office ->
                    FilterChip(
                        selected = office in ui.selectedOffices,
                        onClick = { onAction(ClientListAction.OfficeFilterToggled(office)) },
                        label = { Text(office) },
                    )
                }
            }
        }
        TextButton(
            onClick = { onAction(ClientListAction.FiltersCleared) },
            modifier = Modifier.testTag(ClientListTestTags.CLEAR_FILTERS),
        ) {
            Text(stringResource(Res.string.feature_client_filter_clear))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) { content() }
}

@Composable
private fun ResultCount(ui: ClientListState, view: ClientListView) {
    val text = if (ui.isFiltering) {
        stringResource(Res.string.feature_client_count_filtered, view.rows.size, view.total)
    } else {
        stringResource(Res.string.feature_client_count, view.total)
    }
    Text(
        text = text,
        style = KptTheme.typography.labelMedium,
        color = KptTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(ClientListTestTags.COUNT),
    )
}

@Composable
private fun ClientGrid(view: ClientListView, rowsClickable: Boolean, onAction: (ClientListAction) -> Unit) {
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
            modifier = Modifier.testTag(ClientListTestTags.LIST),
        ) {
            items(view.rows, key = { it.id }) { client ->
                ClientCard(
                    client = client,
                    showOffice = view.showOffice,
                    onClick = if (rowsClickable) {
                        { onAction(ClientListAction.ClientClicked(client.id)) }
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
            modifier = Modifier.testTag(ClientListTestTags.SKELETON),
        ) {
            items(SKELETON_CARDS) { SkeletonCard() }
        }
    }
}

/** One client — everything on it comes from the list response, no per-row request. */
@Composable
internal fun ClientCard(client: Client, showOffice: Boolean, onClick: (() -> Unit)?) {
    val isBusiness = client.legalForm?.code?.endsWith("entity") == true
    val businessLabel = stringResource(Res.string.feature_client_business)
    PortfolioCard(
        title = client.displayName.orEmpty(),
        status = client.recordStatus,
        serverStatusLabel = client.status?.value,
        accountLine = listOfNotNull("#${client.accountNo.orEmpty()}", client.externalId).joinToString(" · "),
        leading = {
            if (isBusiness) {
                IconTile(
                    AppIcons.Business,
                    modifier = Modifier.semantics { contentDescription = businessLabel },
                    container = KptTheme.colorScheme.secondaryContainer,
                    content = KptTheme.colorScheme.onSecondaryContainer,
                )
            } else {
                InitialsAvatar(initialsOf(client.firstname, client.lastname, client.displayName))
            }
        },
        onClick = onClick,
        modifier = Modifier.testTag(ClientListTestTags.CARD),
    ) {
        MetaRow {
            OfficerItem(client.staffName)
            RecordDateItem(recordDateOf(client.activationDate, client.timeline?.submittedOnDate, client.recordStatus))
            client.mobileNo?.takeIf { it.isNotBlank() }?.let { MetaItem(AppIcons.Phone, formatMobile(it)) }
            if (showOffice) client.officeName?.let { MetaItem(AppIcons.Business, it) }
        }
        listOfNotNull(client.clientType?.name, client.clientClassification?.name)
            .filter { it.isNotBlank() }
            .takeIf { it.isNotEmpty() }
            ?.let { TypeTag(it.joinToString(" · ")) }
    }
}

@Composable
private fun TypeTag(text: String) {
    Text(
        text = text,
        style = KptTheme.typography.labelSmall,
        color = KptTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .border(1.dp, KptTheme.colorScheme.outlineVariant, KptTheme.shapes.small)
            .padding(horizontal = KptTheme.spacing.sm, vertical = 2.dp),
    )
}

/** Mexican 10-digit mobiles read 55 1234 5678; any other length is shown as received. */
internal fun formatMobile(raw: String): String {
    val digits = raw.filter(Char::isDigit)
    return if (digits.length == MX_MOBILE_DIGITS) {
        "${digits.take(2)} ${digits.substring(2, 6)} ${digits.substring(6)}"
    } else {
        raw
    }
}

private fun ClientSort.labelRes() = when (this) {
    ClientSort.Name -> Res.string.feature_client_sort_name
    ClientSort.AccountNumber -> Res.string.feature_client_sort_account
    ClientSort.ActivationDate -> Res.string.feature_client_sort_activation
    ClientSort.ExternalId -> Res.string.feature_client_sort_external_id
}

private const val MX_MOBILE_DIGITS = 10
private const val SKELETON_CARDS = 6
private val FAB_CLEARANCE = 96.dp
