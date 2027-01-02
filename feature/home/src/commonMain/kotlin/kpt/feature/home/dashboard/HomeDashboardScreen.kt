/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(ExperimentalMaterial3Api::class)

package kpt.feature.home.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.designsystem.layout.currentWindowWidth
import kpt.core.base.store.screen.ScreenState
import kpt.core.model.dashboard.PORTFOLIO_REPORT
import kpt.core.model.search.SearchScope
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_d4_create
import kpt.feature.home.search.GlobalSearchBar
import kpt.feature.home.search.GlobalSearchOverlay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

/**
 * The D4 Home (MIFOSAC-860; Stitch "Home", "Supervisor Home", "Home — Report viewer", tablet and wide): the search
 * bar on top, then the role's modules — one column on phones, two from 600dp in a column capped at 1200dp. The app
 * shell draws the navigation around it; on phones Home adds the extended Create button above the bar.
 *
 * @param onNavigate where a tap leaves Home; the nav graph owns the destinations
 */
@Composable
fun HomeDashboardScreen(
    onNavigate: (HomeNavigation) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    // The cards are exposed streams (vm-stream-idiom); collect each and merge into the state the content
    // renders, so one slow or failing card never blanks the others and the combined loading/error still holds.
    val base by viewModel.stateFlow.collectAsStateWithLifecycle()
    val greeting by viewModel.greeting.collectAsStateWithLifecycle(HomeGreeting())
    val nextStop by (viewModel.nextStop ?: flowOf<ScreenState<NextStop>?>(null)).collectAsStateWithLifecycle(null)
    val attention by (viewModel.attention ?: flowOf<ScreenState<Attention>?>(null)).collectAsStateWithLifecycle(null)
    val submissions by (viewModel.submissions ?: flowOf<ScreenState<List<Submission>>?>(null))
        .collectAsStateWithLifecycle(null)
    val approvals by (viewModel.approvals ?: flowOf<ScreenState<Approvals>?>(null)).collectAsStateWithLifecycle(null)
    val branch by (viewModel.branch ?: flowOf<ScreenState<BranchToday>?>(null)).collectAsStateWithLifecycle(null)
    val portfolio by (viewModel.portfolio ?: flowOf<ScreenState<Portfolio>?>(null)).collectAsStateWithLifecycle(null)
    val reports by (viewModel.reports ?: flowOf<ScreenState<List<HomeReport>>?>(null)).collectAsStateWithLifecycle(null)
    val state = base.copy(
        greeting = greeting,
        nextStop = nextStop,
        attention = attention,
        submissions = submissions,
        approvals = approvals,
        branch = branch,
        portfolio = portfolio,
        reports = reports,
    )
    // Global search (D5): the bar is its collapsed end, the overlay grows out of it. Everything Home can read.
    val search = rememberSearchBarState()
    HomeContent(
        state = state,
        onAction = viewModel::trySendAction,
        onNavigate = onNavigate,
        modifier = modifier,
        search = search,
        searchOverlay = {
            GlobalSearchOverlay(
                state = search,
                scope = SearchScope.Everything,
                onOpen = { type, id -> onNavigate(HomeNavigation.SearchResult(type, id)) },
                onOpenRecent = { onNavigate(HomeNavigation.Record(it.kind, it.id)) },
            )
        },
    )
}

/** Stateless Home, for previews and tests. [hour] picks the greeting; [width] the layout. */
@Composable
internal fun HomeContent(
    state: HomeState,
    onAction: (HomeAction) -> Unit,
    onNavigate: (HomeNavigation) -> Unit,
    modifier: Modifier = Modifier,
    hour: Int = currentHour(),
    width: WindowWidth = currentWindowWidth(),
    search: SearchBarState? = null,
    searchOverlay: @Composable () -> Unit = {},
) {
    val compact = width == WindowWidth.Compact
    // With the overlay, everything that asks for Search (the bar, an action that first picks a client) opens it.
    val coroutines = rememberCoroutineScope()
    val navigate: (HomeNavigation) -> Unit = { target ->
        if (target is HomeNavigation.Search && search != null) {
            // The wide-window overlay opens on all kinds; the preselect (when an action set one) is
            // honoured on the compact Search route via navigateToSearch below.
            coroutines.launch { search.animateToExpanded() }
        } else {
            onNavigate(target)
        }
    }
    val fab = compact && state.canCreate && !state.isLoading && !state.isError
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag(HomeTags.SCROLL),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (compact) COMPACT_MAX else WIDE_MAX)
                    .fillMaxWidth()
                    .padding(horizontal = pageMargin(compact)),
            ) {
                Top(state, onAction, navigate, search)
                Spacer(Modifier.height(16.dp))
                Body(state, onAction, navigate, hour, width)
                Spacer(Modifier.height(if (fab) FAB_CLEARANCE else 24.dp))
            }
        }
        if (fab) {
            CreateFab(
                onClick = { onAction(HomeAction.AllActions(open = true)) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            )
        }
        Overlays(state, onAction, navigate)
        if (search != null && state.searchable) searchOverlay()
    }
}

/** `pt-4 pb-2` around the search bar, then the first-sync row or the sync-failed alert (`pt-1`). */
@Composable
private fun ColumnScope.Top(
    state: HomeState,
    onAction: (HomeAction) -> Unit,
    onNavigate: (HomeNavigation) -> Unit,
    search: SearchBarState?,
) {
    Spacer(Modifier.height(16.dp))
    val bar: @Composable (onSearch: (() -> Unit)?) -> Unit = { onSearch ->
        HomeSearchBar(
            hint = state.searchHint,
            sync = state.sync,
            initials = state.greeting.initials,
            firstName = state.greeting.firstName,
            onSearch = onSearch,
            onSync = { onNavigate(HomeNavigation.SyncSheet) },
            onAvatar = { onAction(HomeAction.AvatarMenu(open = true)) },
        )
    }
    if (search != null && state.searchable) {
        GlobalSearchBar(search) { open -> bar(open) }
    } else {
        bar({ onNavigate(HomeNavigation.Search()) }.takeIf { state.searchable })
    }
    Spacer(Modifier.height(8.dp))
    state.sync.firstSync?.let { progress ->
        FirstSyncRow(progress, onClick = { onNavigate(HomeNavigation.OfflineSync) }, Modifier.padding(top = 4.dp))
    }
    if (state.sync.failed > 0) {
        SyncFailedAlert(state.sync.failed, onRetry = { onAction(HomeAction.RetrySync) }, Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Body(
    state: HomeState,
    onAction: (HomeAction) -> Unit,
    onNavigate: (HomeNavigation) -> Unit,
    hour: Int,
    width: WindowWidth,
) {
    val compact = width == WindowWidth.Compact
    val gap = if (width == WindowWidth.Expanded) 32.dp else 24.dp
    when {
        state.isLoading -> TwoColumns(compact, gap, start = { SkeletonStart() }, end = { SkeletonEnd() })
        state.isError -> Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            HomeError(onRetry = { onAction(HomeAction.Refresh) })
            if (state.recent.isNotEmpty()) RecentClients(state.recent, onOpen = { onNavigate(it.navigation) })
        }
        else -> TwoColumns(
            compact,
            gap,
            start = { Start(state, onAction, onNavigate, hour, compact) },
            end = { End(state, onNavigate) },
        )
    }
}

/** One column (`gap-section`) on phones; two equal columns (`md:grid-cols-2 gap-6 lg:gap-8`) from 600dp. */
@Composable
private fun TwoColumns(
    compact: Boolean,
    gap: Dp,
    start: @Composable ColumnScope.() -> Unit,
    end: @Composable ColumnScope.() -> Unit,
) {
    if (compact) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            start()
            end()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp), content = start)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp), content = end)
        }
    }
}

/**
 * The start column: the greeting, then every module the user's permissions allow — Next stop, Needs your approval,
 * Your actions, and Find a client when there is nothing to act on. No role decides; someone with
 * both collection and checker rights sees both (the frames' field officer, supervisor and read-only Homes are what
 * those permission sets produce).
 */
@Composable
private fun ColumnScope.Start(
    state: HomeState,
    onAction: (HomeAction) -> Unit,
    onNavigate: (HomeNavigation) -> Unit,
    hour: Int,
    compact: Boolean,
) {
    HomeGreeting(state.greeting, hour, compact)
    when (val stop = (state.nextStop as? ScreenState.Content)?.data) {
        is NextStop.Meeting -> NextStopCard(
            stop = stop,
            onStart = { onNavigate(HomeNavigation.CollectionSheet) }
                .takeIf { HomeQuickAction.COLLECT in state.actions },
        )
        is NextStop.NoMeetings -> NoMeetingsRow(stop.nextMeetingDate)
        null -> Unit
    }
    (state.approvals as? ScreenState.Content)?.data?.takeIf { it.total > 0 }?.let { approvals ->
        NeedsYourApproval(
            approvals = approvals,
            onApprove = { onAction(HomeAction.Approve(it)) },
            onViewAll = { onNavigate(HomeNavigation.CheckerInbox) },
        )
    }
    if (state.actions.isNotEmpty()) {
        YourActions(
            actions = state.actions,
            onAction = { onNavigate(it.target) },
            onMore = { onAction(HomeAction.AllActions(open = true)) },
        )
    }
    if (state.readOnly && state.recent.isNotEmpty()) {
        FindAClient(state.recent, onOpen = { onNavigate(it.navigation) })
    }
}

/** The end column: follow-ups, submissions, the branch, recent clients and reports — each only with its permission. */
@Composable
private fun ColumnScope.End(state: HomeState, onNavigate: (HomeNavigation) -> Unit) {
    (state.attention as? ScreenState.Content)?.data?.let { attention ->
        NeedsAttention(
            attention,
            // The overdue / due-today rows open the collection sheet, so they follow the same COLLECT
            // gate as Next stop (permission SoT: Access + ProductScope) — a user without it sees the
            // counts but the rows do not open the sheet.
            onOpen = { onNavigate(HomeNavigation.CollectionSheet) }
                .takeIf { HomeQuickAction.COLLECT in state.actions },
            onOpenMissingKyc = { onNavigate(HomeNavigation.MissingKyc) },
        )
    }
    (state.submissions as? ScreenState.Content)?.data?.takeIf { it.isNotEmpty() }?.let { items ->
        WaitingForApproval(items, onOpen = onNavigate)
    }
    (state.branch as? ScreenState.Content)?.data?.let { BranchTodayCard(it) }
    // After the lists to act on, the size and health of the book (ui.yaml#portfolio).
    (state.portfolio as? ScreenState.Content)?.let { p ->
        PortfolioCard(
            portfolio = p.data,
            updatedAt = p.fetchedAt,
            onOpen = { onNavigate(HomeNavigation.Report(PORTFOLIO_REPORT)) }.takeIf { !p.data.fromDevice },
        )
    }
    if (!state.readOnly && state.recent.isNotEmpty()) {
        RecentClients(state.recent, onOpen = { onNavigate(it.navigation) })
    }
    Reports(state.reports, yourReportsTitle(), state.sync.online, onNavigate)
}

@Composable
private fun Reports(
    reports: ScreenState<List<HomeReport>>?,
    title: String,
    online: Boolean,
    onNavigate: (HomeNavigation) -> Unit,
) {
    (reports as? ScreenState.Content)?.data?.takeIf { it.isNotEmpty() }?.let { list ->
        YourReports(title, list, onOpen = { onNavigate(HomeNavigation.Report(it.name)) }, online = online)
    }
}

/** `min-h-[56px] px-5 rounded-md bg-light-primary-container`, add (22) and label-lg "Create". */
@Composable
private fun CreateFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp).testTag(HomeTags.CREATE),
        shape = RoundedMd,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
        icon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(22.dp)) },
        text = { Text(stringResource(Res.string.feature_home_d4_create), style = MaterialTheme.typography.labelLarge) },
    )
}

@Composable
private fun Overlays(state: HomeState, onAction: (HomeAction) -> Unit, onNavigate: (HomeNavigation) -> Unit) {
    if (state.avatarMenuOpen) {
        AvatarMenu(
            greeting = state.greeting,
            onNavigate = { target ->
                onAction(HomeAction.AvatarMenu(open = false))
                onNavigate(target)
            },
            onDismiss = { onAction(HomeAction.AvatarMenu(open = false)) },
        )
    }
    if (state.allActionsOpen) {
        AllActionsSheet(
            actions = state.allActions,
            onAction = { action ->
                onAction(HomeAction.AllActions(open = false))
                onNavigate(action.target)
            },
            onDismiss = { onAction(HomeAction.AllActions(open = false)) },
        )
    }
    state.confirming?.let { approval ->
        ApproveDialog(
            approval = approval,
            onConfirm = { onAction(HomeAction.ConfirmApprove) },
            onCancel = { onAction(HomeAction.CancelApprove) },
        )
    }
}

private val kpt.core.model.recent.RecentRecord.navigation: HomeNavigation
    get() = HomeNavigation.Record(kind, id)

private fun currentHour(): Int = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour

/** `max-w-2xl` on phones, `md:max-w-[1200px]` from 600dp. */
private val COMPACT_MAX = 672.dp
private val WIDE_MAX = 1200.dp

/** Room under the last module for the extended Create FAB (56dp + its 16dp margins + air). */
private val FAB_CLEARANCE = 96.dp
