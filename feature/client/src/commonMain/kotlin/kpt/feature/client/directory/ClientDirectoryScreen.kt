/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.client.directory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.screen.DefaultErrorContent
import kpt.core.base.ui.screen.RefreshableScreenContent
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.access.AppFeature
import kpt.core.model.access.UserAction
import kpt.core.ui.access.isAllowed
import kpt.core.ui.directory.DirectoryCallButton
import kpt.core.ui.directory.DirectoryChevron
import kpt.core.ui.directory.DirectoryList
import kpt.core.ui.directory.DirectoryListSkeleton
import kpt.core.ui.directory.DirectoryRow
import kpt.core.ui.portfolio.ListMessage
import kpt.core.ui.portfolio.OfflineListBanner
import kpt.core.ui.portfolio.StatusFilter
import kpt.feature.client.generated.resources.Res
import kpt.feature.client.generated.resources.feature_client_create
import kpt.feature.client.generated.resources.feature_client_directory_centres_empty_body
import kpt.feature.client.generated.resources.feature_client_directory_centres_empty_title
import kpt.feature.client.generated.resources.feature_client_directory_create_centre
import kpt.feature.client.generated.resources.feature_client_directory_create_group
import kpt.feature.client.generated.resources.feature_client_directory_filter
import kpt.feature.client.generated.resources.feature_client_directory_filter_active
import kpt.feature.client.generated.resources.feature_client_directory_filter_all
import kpt.feature.client.generated.resources.feature_client_directory_filter_closed
import kpt.feature.client.generated.resources.feature_client_directory_filter_pending
import kpt.feature.client.generated.resources.feature_client_directory_filter_title
import kpt.feature.client.generated.resources.feature_client_directory_groups_empty_body
import kpt.feature.client.generated.resources.feature_client_directory_groups_empty_title
import kpt.feature.client.generated.resources.feature_client_directory_search_centres
import kpt.feature.client.generated.resources.feature_client_directory_search_clients
import kpt.feature.client.generated.resources.feature_client_directory_search_groups
import kpt.feature.client.generated.resources.feature_client_directory_tab_centres
import kpt.feature.client.generated.resources.feature_client_directory_tab_clients
import kpt.feature.client.generated.resources.feature_client_directory_tab_groups
import kpt.feature.client.generated.resources.feature_client_empty_body
import kpt.feature.client.generated.resources.feature_client_empty_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The Clients directory (D8) — one screen with the Clients · Groups · Centres tabs, each an A–Z
 * roster. The toolbar search is a launcher into the global search, pre-scoped to the active tab; the
 * tune icon opens the status filter. A client row carries a Call button and opens the client profile;
 * a group or centre row opens its detail. Any of the three open-callbacks is null when the caller has
 * no permission for that detail — the row then draws no chevron and takes no tap (never a dead tap).
 */
@Composable
internal fun ClientDirectoryScreen(
    onClientClick: (Int) -> Unit,
    onOpenSearch: (DirectoryTab) -> Unit,
    modifier: Modifier = Modifier,
    onGroupClick: ((Int) -> Unit)? = null,
    onCenterClick: ((Int) -> Unit)? = null,
    // The per-tab Create FAB — one per scope, each null (so the FAB is absent, never a dead tap) when the
    // officer may not create that entity.
    onCreateClient: (() -> Unit)? = null,
    onCreateGroup: (() -> Unit)? = null,
    onCreateCenter: (() -> Unit)? = null,
    // The toolbar avatar + its account menu — the SAME one Home opens. Both come from the fork seam
    // (cmp-navigation), because a feature never depends on Home or Settings; null on the full-screen
    // pushed copy (a drill-in from another feature), so the avatar is drawn only on the Clients tab.
    avatarInitials: (@Composable () -> String?)? = null,
    accountOverlay: (@Composable (expanded: Boolean, onDismiss: () -> Unit) -> Unit)? = null,
    viewModel: DirectoryViewModel = koinViewModel(),
) {
    val clients by viewModel.clients.state.collectAsStateWithLifecycle(ScreenState.Loading)
    val groups by viewModel.groups.state.collectAsStateWithLifecycle(ScreenState.Loading)
    val centres by viewModel.centres.state.collectAsStateWithLifecycle(ScreenState.Loading)
    val online by viewModel.isOnline.collectAsStateWithLifecycle()
    // Filter + active tab live in the ViewModel so they (and the scroll under them) survive leaving and
    // returning to the Clients tab, instead of resetting each time the screen re-enters composition.
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    // Permission-gated scope tabs: a tab shows only when the officer may READ that entity (hide, never
    // disable — IA rule 1). The whole directory already sits behind the Clients bottom-nav permission.
    val visibleTabs = buildList {
        if (isAllowed(AppFeature.CLIENT, UserAction.READ)) add(DirectoryTab.Clients)
        if (isAllowed(AppFeature.GROUP, UserAction.READ)) add(DirectoryTab.Groups)
        if (isAllowed(AppFeature.CENTER, UserAction.READ)) add(DirectoryTab.Centres)
    }

    ClientDirectoryContent(
        clients = clients,
        groups = groups,
        centres = centres,
        isOnline = online,
        visibleTabs = visibleTabs,
        onClientClick = onClientClick,
        onGroupClick = onGroupClick,
        onCenterClick = onCenterClick,
        onCall = { phone -> uriHandler.openUri("tel:$phone") },
        onRetry = viewModel::retry,
        onRefresh = viewModel::refresh,
        onCreateFor = { tab ->
            when (tab) {
                DirectoryTab.Clients -> onCreateClient
                DirectoryTab.Groups -> onCreateGroup
                DirectoryTab.Centres -> onCreateCenter
            }
        },
        onOpenSearch = onOpenSearch,
        avatarInitials = avatarInitials,
        accountOverlay = accountOverlay,
        retained = DirectoryRetainedState(
            statusFilter = statusFilter,
            onStatusFilterChange = viewModel::setStatusFilter,
            selectedPage = selectedTab,
            onPageChange = viewModel::setSelectedTab,
            savedScroll = viewModel.savedScroll,
            onScrollChanged = viewModel::saveScroll,
        ),
        modifier = modifier,
    )
}

/**
 * The directory's retained UI state, bundled so the stateless content takes one holder rather than four
 * loose params. The values live in [DirectoryViewModel] (and so survive leaving the Clients tab); the
 * callbacks write back to it.
 *
 * @property statusFilter the active status filter.
 * @property onStatusFilterChange applies a new filter.
 * @property selectedPage the active scope-tab index to open on.
 * @property onPageChange records the tab the officer paged to.
 */
@Immutable
internal class DirectoryRetainedState(
    val statusFilter: StatusFilter = StatusFilter.All,
    val onStatusFilterChange: (StatusFilter) -> Unit = {},
    val selectedPage: Int = 0,
    val onPageChange: (Int) -> Unit = {},
    val savedScroll: Pair<Int, Int> = 0 to 0,
    val onScrollChanged: (index: Int, offset: Int) -> Unit = { _, _ -> },
)

/**
 * True while the list is scrolled up or at rest, false while scrolling down — the signal for the
 * ExtendedFAB's expand/collapse. Tracks the previous first-visible position to infer direction.
 */
@Composable
private fun LazyListState.isScrollingUp(): Boolean {
    var previousIndex by remember(this) { mutableStateOf(firstVisibleItemIndex) }
    var previousOffset by remember(this) { mutableStateOf(firstVisibleItemScrollOffset) }
    return remember(this) {
        derivedStateOf {
            val up = if (previousIndex != firstVisibleItemIndex) {
                previousIndex > firstVisibleItemIndex
            } else {
                previousOffset >= firstVisibleItemScrollOffset
            }
            previousIndex = firstVisibleItemIndex
            previousOffset = firstVisibleItemScrollOffset
            up
        }
    }.value
}

/** Stateless half, so the directory renders in a test without Koin or a session. */
@Composable
internal fun ClientDirectoryContent(
    clients: ScreenState<List<DirectoryEntry>>,
    groups: ScreenState<List<DirectoryEntry>>,
    centres: ScreenState<List<DirectoryEntry>>,
    isOnline: Boolean,
    visibleTabs: List<DirectoryTab>,
    onClientClick: (Int) -> Unit,
    onCall: (String) -> Unit,
    onRetry: (DirectoryTab) -> Unit,
    onRefresh: (DirectoryTab) -> Unit,
    onOpenSearch: (DirectoryTab) -> Unit,
    modifier: Modifier = Modifier,
    onGroupClick: ((Int) -> Unit)? = null,
    onCenterClick: ((Int) -> Unit)? = null,
    // The Create action for a tab, or null when that scope cannot be created (the FAB is then absent).
    onCreateFor: (DirectoryTab) -> (() -> Unit)? = { null },
    avatarInitials: (@Composable () -> String?)? = null,
    accountOverlay: (@Composable (expanded: Boolean, onDismiss: () -> Unit) -> Unit)? = null,
    retained: DirectoryRetainedState = DirectoryRetainedState(),
) {
    if (visibleTabs.isEmpty()) return
    val scope = rememberCoroutineScope()
    val statusFilter = retained.statusFilter
    val pagerState = rememberPagerState(
        initialPage = retained.selectedPage.coerceIn(0, visibleTabs.lastIndex),
        pageCount = { visibleTabs.size },
    )
    val currentTab = visibleTabs[pagerState.currentPage]
    // Persist the paged-to tab so returning to Clients lands where the officer left it.
    LaunchedEffect(pagerState.currentPage) { retained.onPageChange(pagerState.currentPage) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var accountOpen by rememberSaveable { mutableStateOf(false) }
    // The Clients roster's scroll is hoisted here so it (a) drives the FAB's expand/collapse and (b) is
    // kept across tab switches (LazyListState is saveable). Groups/Centres keep their own internal state.
    val clientsListState = rememberLazyListState()
    // Restore the scroll the officer left on (the roster replays its cached rows immediately, so the
    // target item exists), and write any scroll back to the retained holder as it changes.
    LaunchedEffect(Unit) {
        val (index, offset) = retained.savedScroll
        if (index > 0 || offset > 0) clientsListState.scrollToItem(index, offset)
    }
    LaunchedEffect(clientsListState) {
        snapshotFlow { clientsListState.firstVisibleItemIndex to clientsListState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> retained.onScrollChanged(index, offset) }
    }
    val fabExpanded = clientsListState.isScrollingUp()
    // The avatar (and so its account menu) shows only when the caller supplies the account seam — the
    // Clients tab does, the full-screen pushed copy does not.
    val initials = avatarInitials?.invoke()?.takeIf { accountOverlay != null }
    Scaffold(
        modifier = modifier.fillMaxSize().testTag(DirectoryScreenTestTags.SCREEN),
        floatingActionButton = {
            // One Create FAB per tab — client / group / centre — each present only when permitted.
            val onCreate = onCreateFor(currentTab)
            if (onCreate != null) {
                // Collapses to a plain FAB as the list scrolls down and re-expands on scroll up (the M3
                // list↔FAB behaviour), so a long roster is not crowded by the extended label.
                ExtendedFloatingActionButton(
                    onClick = onCreate,
                    expanded = fabExpanded,
                    icon = { Icon(AppIcons.Add, contentDescription = null) },
                    text = { Text(stringResource(createLabelFor(currentTab))) },
                    // The "quiet primary" FAB of the locked design — primary CONTAINER (soft), not the
                    // loud solid-primary fill.
                    containerColor = KptTheme.colorScheme.primaryContainer,
                    contentColor = KptTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag(DirectoryScreenTestTags.CREATE),
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!isOnline) OfflineListBanner()
            SearchLauncherRow(
                hint = stringResource(searchHintFor(currentTab)),
                onSearch = { onOpenSearch(currentTab) },
                onFilter = { showFilterSheet = true },
                filterActive = statusFilter != StatusFilter.All,
                avatarInitials = initials,
                onAvatarClick = { accountOpen = true },
            )
            DirectoryTabRow(
                tabs = visibleTabs,
                selectedIndex = pagerState.currentPage,
                onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
            )
            // Swipeable scope tabs: dragging left/right pages between Clients · Groups · Centres, and the
            // TabRow above follows the pager (and vice versa) — the muscle-memory gesture on a roster screen.
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                val tab = visibleTabs[page]
                DirectoryTabPage(
                    tab = tab,
                    clients = clients,
                    groups = groups,
                    centres = centres,
                    statusFilter = statusFilter,
                    listState = clientsListState.takeIf { tab == DirectoryTab.Clients },
                    onClientClick = onClientClick,
                    onGroupClick = onGroupClick,
                    onCenterClick = onCenterClick,
                    onCall = onCall,
                    onRetry = onRetry,
                    onRefresh = onRefresh,
                )
            }
        }
    }
    if (showFilterSheet) {
        DirectoryFilterSheet(
            current = statusFilter,
            onSelect = {
                retained.onStatusFilterChange(it)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }
    // The account menu — rendered unconditionally (passing whether it is open) so its sign-out dialog,
    // hosted inside the overlay, outlives the menu closing. It is a full-screen Popup, so placement here
    // is fine. Absent on the pushed copy (accountOverlay null).
    accountOverlay?.invoke(accountOpen) { accountOpen = false }
}

/** One pager page: the roster + per-tab empty copy and row action for [tab]. */
@Composable
private fun DirectoryTabPage(
    tab: DirectoryTab,
    clients: ScreenState<List<DirectoryEntry>>,
    groups: ScreenState<List<DirectoryEntry>>,
    centres: ScreenState<List<DirectoryEntry>>,
    statusFilter: StatusFilter,
    listState: LazyListState?,
    onClientClick: (Int) -> Unit,
    onGroupClick: ((Int) -> Unit)?,
    onCenterClick: ((Int) -> Unit)?,
    onCall: (String) -> Unit,
    onRetry: (DirectoryTab) -> Unit,
    onRefresh: (DirectoryTab) -> Unit,
) {
    when (tab) {
        DirectoryTab.Clients -> DirectoryTabContent(
            tab = DirectoryTab.Clients,
            state = clients,
            statusFilter = statusFilter,
            listState = listState,
            emptyTitle = stringResource(Res.string.feature_client_empty_title),
            emptyBody = stringResource(Res.string.feature_client_empty_body),
            onClick = onClientClick,
            showCall = true,
            onCall = onCall,
            onRetry = onRetry,
            onRefresh = onRefresh,
        )

        DirectoryTab.Groups -> DirectoryTabContent(
            tab = DirectoryTab.Groups,
            state = groups,
            statusFilter = statusFilter,
            emptyTitle = stringResource(Res.string.feature_client_directory_groups_empty_title),
            emptyBody = stringResource(Res.string.feature_client_directory_groups_empty_body),
            onClick = onGroupClick,
            showCall = false,
            onCall = onCall,
            onRetry = onRetry,
            onRefresh = onRefresh,
        )

        DirectoryTab.Centres -> DirectoryTabContent(
            tab = DirectoryTab.Centres,
            state = centres,
            statusFilter = statusFilter,
            emptyTitle = stringResource(Res.string.feature_client_directory_centres_empty_title),
            emptyBody = stringResource(Res.string.feature_client_directory_centres_empty_body),
            onClick = onCenterClick,
            showCall = false,
            onCall = onCall,
            onRetry = onRetry,
            onRefresh = onRefresh,
        )
    }
}

@Composable
private fun DirectoryTabContent(
    tab: DirectoryTab,
    state: ScreenState<List<DirectoryEntry>>,
    statusFilter: StatusFilter,
    emptyTitle: String,
    emptyBody: String,
    onClick: ((Int) -> Unit)?,
    showCall: Boolean,
    onCall: (String) -> Unit,
    onRetry: (DirectoryTab) -> Unit,
    onRefresh: (DirectoryTab) -> Unit,
    listState: LazyListState? = null,
) {
    // The caller hoists the Clients list's state (for the FAB + scroll retention); other tabs keep their own.
    val fallbackState = rememberLazyListState()
    val effectiveState = listState ?: fallbackState
    RefreshableScreenContent(
        state = state,
        onRefresh = { onRefresh(tab) },
        loading = { DirectorySkeleton() },
        empty = {
            ListMessage(
                icon = AppIcons.People,
                title = emptyTitle,
                body = emptyBody,
                modifier = Modifier.testTag(DirectoryScreenTestTags.EMPTY),
            )
        },
        error = { DefaultErrorContent(it, onRetry = { onRetry(tab) }) },
        modifier = Modifier.fillMaxSize(),
    ) { entries, _ ->
        // Client-side status filter (All / Active / Pending / Closed), set from the toolbar's tune sheet.
        val shown = entries.filter { statusFilter.matches(it.status) }
        if (shown.isEmpty()) {
            ListMessage(
                icon = AppIcons.FilterList,
                title = emptyTitle,
                body = emptyBody,
                modifier = Modifier.testTag(DirectoryScreenTestTags.EMPTY),
            )
        } else {
            DirectoryList(
                items = shown,
                letterOf = { it.sectionLetter },
                key = { it.id },
                listState = effectiveState,
            ) { entry ->
                DirectoryRow(
                    name = entry.name,
                    status = entry.status,
                    statusLabel = entry.statusLabel,
                    subtitle = entry.subtitle,
                    initials = entry.initials,
                    onClick = onClick?.let { open -> { open(entry.id) } },
                    trailing = {
                        RowTrailing(entry, showCall = showCall, clickable = onClick != null, onCall = onCall)
                    },
                )
            }
        }
    }
}

/** The Call button for a client with a number; a chevron for a row that opens; nothing otherwise. */
@Composable
private fun RowTrailing(entry: DirectoryEntry, showCall: Boolean, clickable: Boolean, onCall: (String) -> Unit) {
    val phone = entry.phone
    when {
        showCall && phone != null -> DirectoryCallButton(onCall = { onCall(phone) })
        clickable -> DirectoryChevron()
        else -> Unit
    }
}

/** The tune sheet: pick the status filter (All / Active / Pending / Closed) applied to the roster. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectoryFilterSheet(current: StatusFilter, onSelect: (StatusFilter) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(Modifier.fillMaxWidth().padding(bottom = KptTheme.spacing.lg)) {
            Text(
                text = stringResource(Res.string.feature_client_directory_filter_title),
                style = KptTheme.typography.titleMedium,
                color = KptTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = KptTheme.spacing.lg, vertical = KptTheme.spacing.sm),
            )
            StatusFilter.entries.forEach { filter ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
                    modifier = Modifier.fillMaxWidth()
                        .clickable { onSelect(filter) }
                        .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.xs),
                ) {
                    RadioButton(selected = filter == current, onClick = { onSelect(filter) })
                    Text(stringResource(filter.labelRes()), style = KptTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/**
 * The pinned toolbar (D8 top app bar): the search-bar launcher, the filter (tune) icon, then the
 * account avatar — the same three, in the same order, the locked design shows. The avatar is drawn
 * only when [avatarInitials] is non-null (the Clients tab supplies it); tapping it opens the account
 * menu via [onAvatarClick].
 */
@Composable
private fun SearchLauncherRow(
    hint: String,
    onSearch: () -> Unit,
    onFilter: () -> Unit,
    filterActive: Boolean,
    avatarInitials: String?,
    onAvatarClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
        modifier = Modifier.fillMaxWidth().padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.xs),
    ) {
        Surface(
            onClick = onSearch,
            shape = RoundedCornerShape(SEARCH_CORNER),
            color = KptTheme.colorScheme.surfaceContainer,
            modifier = Modifier.weight(1f).testTag(DirectoryScreenTestTags.SEARCH),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
                modifier = Modifier.padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm),
            ) {
                Icon(AppIcons.Search, contentDescription = null, tint = KptTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = hint,
                    style = KptTheme.typography.bodyMedium,
                    color = KptTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onFilter, modifier = Modifier.testTag(DirectoryScreenTestTags.FILTER)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    AppIcons.FilterList,
                    contentDescription = stringResource(Res.string.feature_client_directory_filter),
                    tint = if (filterActive) KptTheme.colorScheme.primary else KptTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
                if (filterActive) {
                    // A small red dot — the "a filter is applied" badge, the same affordance the design shows.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(FILTER_DOT_SIZE)
                            .background(KptTheme.colorScheme.error, CircleShape)
                            .testTag(DirectoryScreenTestTags.FILTER_DOT),
                    )
                }
            }
        }
        if (avatarInitials != null) {
            // A 36dp initials circle in a 48dp touch target — the same avatar Home's search bar draws.
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAvatarClick)
                    .testTag(DirectoryScreenTestTags.AVATAR),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(KptTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = avatarInitials,
                        style = KptTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = KptTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectoryTabRow(tabs: List<DirectoryTab>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    TabRow(selectedTabIndex = selectedIndex, containerColor = KptTheme.colorScheme.surface) {
        tabs.forEachIndexed { index, tab ->
            Tab(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                text = { Text(stringResource(tabLabelFor(tab))) },
                modifier = Modifier.testTag(DirectoryScreenTestTags.tabTag(tab)),
            )
        }
    }
}

/**
 * The first-page loading placeholder — the screen-shaped shimmer, never a spinner. The old skeleton
 * drew empty, backgroundless boxes, so loading looked blank; this is [DirectoryRow]'s own shape, so the
 * rows fill in with no layout shift when the data lands. Responsive: it fills the content area and each
 * row scales to its width, matching the real list on every platform.
 */
@Composable
private fun DirectorySkeleton() {
    DirectoryListSkeleton(
        rowCount = SKELETON_ROWS,
        modifier = Modifier.fillMaxSize().testTag(DirectoryScreenTestTags.SKELETON),
    )
}

private fun searchHintFor(tab: DirectoryTab): StringResource = when (tab) {
    DirectoryTab.Clients -> Res.string.feature_client_directory_search_clients
    DirectoryTab.Groups -> Res.string.feature_client_directory_search_groups
    DirectoryTab.Centres -> Res.string.feature_client_directory_search_centres
}

private fun tabLabelFor(tab: DirectoryTab): StringResource = when (tab) {
    DirectoryTab.Clients -> Res.string.feature_client_directory_tab_clients
    DirectoryTab.Groups -> Res.string.feature_client_directory_tab_groups
    DirectoryTab.Centres -> Res.string.feature_client_directory_tab_centres
}

private fun createLabelFor(tab: DirectoryTab): StringResource = when (tab) {
    DirectoryTab.Clients -> Res.string.feature_client_create
    DirectoryTab.Groups -> Res.string.feature_client_directory_create_group
    DirectoryTab.Centres -> Res.string.feature_client_directory_create_centre
}

private fun StatusFilter.labelRes(): StringResource = when (this) {
    StatusFilter.All -> Res.string.feature_client_directory_filter_all
    StatusFilter.Active -> Res.string.feature_client_directory_filter_active
    StatusFilter.Pending -> Res.string.feature_client_directory_filter_pending
    StatusFilter.Closed -> Res.string.feature_client_directory_filter_closed
}

private val SEARCH_CORNER = 28.dp
private val FILTER_DOT_SIZE = 8.dp
private const val SKELETON_ROWS = 7
