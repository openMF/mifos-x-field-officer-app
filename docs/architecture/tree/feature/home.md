# `feature/home/`

> Part of [`feature/`](../feature.md)  
> **Measured:** 92 tracked files — 38× `.kt`, 28× `.png`, 21× `.xml`, 2× `.md`, 1× `.gitignore`

**38 Kotlin files** — 3 screen(s), 2 ViewModel(s).

Screens: `HomeDashboardScreen`, `HomeScreen`, `SearchScreen`

ViewModels: `HomeViewModel`, `SearchViewModel`

**Consumes:** `core/store/access`, `core/store/center`, `core/store/checkerinbox`, `core/store/client`, `core/store/collectionsheet`, `core/store/dashboard`, `core/store/offline`, `core/store/recent`, `core/store/report`, `core/store/search`, `core/store/serverconfig`, `core/store/session`, `core/store/testing`

### Docs in the tree

| Path | |
|---|---|
| `feature/home/MIGRATION.md` | feature/home — migration ledger |
| `feature/home/README.md` | :feature:home |

<!-- tree-scaffold:end -->
## Significance

The dashboard, and the **4-way `combineScreenStates` fan-in**: loans summary, upcoming bills, rates and
an exchange rate, each an independent card with its own loading, empty, error and content state.

It is also a **fork seam**. `HomeDashboard` is public rather than internal because `cmp-navigation`'s
`ForkBackboneRegistry.homeBody` renders it as the default home body, and it lives in the fork-owned `demo/`
package so `--clean` removes it together with that default. A fork replaces the body without touching
the shell.

<!-- api-docs:begin module=feature/home sha=7338bdcf737ed2e241808af2747b1d75baefb4af -->
## API reference

_Generated from `feature/home` at tree `7338bdcf737e` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **fork-owned and writable** — the opposite of `core-base/**`. It is published
here as a WORKED EXAMPLE: this is the shape a generator should produce for a new feature,
with its real Screen / ViewModel / Route wiring. Call into `core/**` and `core-base/**`
rather than re-declaring what they already own.

### `feature/home/src/commonMain/kotlin/kpt/feature/home/HomeDestination.kt`

```kotlin
data object HomeDestination
```
The home graph's route — what other features navigate to.

```kotlin
data object HomeRoute
```
The dashboard screen inside the home graph (its start destination).

```kotlin
fun NavController.navigateToHome(navOptions: NavOptions? = null)
```
Navigates to the home graph.

```kotlin
fun NavGraphBuilder.homeGraph(
```
The backbone home graph. `homeBody` is the fork-owned home content (default supplied by `cmp-navigation`'s `ForkBackboneRegistry.homeBody`); this template graph carries zero demo imports.

### `feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/AllActions.kt`

```kotlin
enum class AllActionSection
```
The All actions sheet's sections, in the approved frame's order.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeOverlays.kt:314</code></summary>

```kotlin
            }
            // Only for someone who cannot approve, activate or disburse themselves.
            if (actions.none { it.section == AllActionSection.Decide }) SupervisorNote()
        }
    }
}
```

</details>

```kotlin
enum class AllAction(val section: AllActionSection, val feature: AppFeature, val action: UserAction)
```
Every action All actions can offer ("All actions" frame), each with the catalogue permission it needs — a user sees only the ones they hold (hide, never disable) AND the product scope list says the app implements (`ProductScope`, the permission SoT). The frame's Pay client charge, Add collateral and Add guarantor are backlog there, so they are not offered. Actions that act on a client ask which client first, through Search.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeModels.kt:381</code></summary>

```kotlin
    val recent: List<RecentRecord> = emptyList(),
    val actions: List<HomeQuickAction> = emptyList(),
    val allActions: List<AllAction> = emptyList(),
    val canCreate: Boolean = false,
    /** The user can read at least one kind of record, so the bar opens Search (D5: else no search at all). */
    val searchable: Boolean = true,
    val sync: SyncStatus = SyncStatus(),
```

</details>

```kotlin
fun allowedActions(access: Access): List<AllAction> = AllAction.entries.filter
```
`AllAction`s `access` holds, in sheet order.

### `feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt`

```kotlin
fun HomeDashboardScreen(
```
The D4 Home (MIFOSAC-860; Stitch "Home", "Supervisor Home", "Home — Report viewer", tablet and wide): the search bar on top, then the role's modules — one column on phones, two from 600dp in a column capped at 1200dp.

### `feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeModels.kt`

```kotlin
data class Money(val amount: Double, val currencyCode: String, val currencySymbol: String)
```
An amount in one currency — Home never adds amounts across currencies.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDetail.kt:61</code></summary>

```kotlin
                subject = subject.copy(
                    product = loan.productName?.toNameCase(),
                    principal = Money(loan.principal, loan.currencyCode, loan.currencySymbol),
                ),
            )
        }
    },
```

</details>

```kotlin
data class HomeGreeting(
```
The greeting and the day line under it.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:245</code></summary>

```kotlin
    compact: Boolean,
) {
    HomeGreeting(state.greeting, hour, compact)
    when (val stop = (state.nextStop as? ScreenState.Content)?.data) {
        is NextStop.Meeting -> NextStopCard(
            stop = stop,
            onStart = { onNavigate(HomeNavigation.CollectionSheet) }
```

</details>

```kotlin
sealed interface NextStop
```
The next centre meeting (ui.yaml#next_stop_card), or the day with none. Fineract's collection sheet has no per-centre total, so `due` and `clients` are the DAY's (gap 1, 2026-12-09).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:247</code></summary>

```kotlin
    HomeGreeting(state.greeting, hour, compact)
    when (val stop = (state.nextStop as? ScreenState.Content)?.data) {
        is NextStop.Meeting -> NextStopCard(
            stop = stop,
            onStart = { onNavigate(HomeNavigation.CollectionSheet) }
                .takeIf { HomeQuickAction.COLLECT in state.actions },
        )
```

</details>

```kotlin
data class CountAmount(val count: Int, val amounts: List<Money>)
```
A count with the money behind it, one row of Needs attention.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomePreviews.kt:53</code></summary>

```kotlin
    attention = ScreenState.Content(
        Attention(
            overdue = CountAmount(7, listOf(inr(38_200.0))),
            dueToday = CountAmount(5, listOf(inr(11_500.0))),
            missingKyc = 2,
        ),
    ),
```

</details>

```kotlin
data class Attention(val overdue: CountAmount?, val dueToday: CountAmount?, val missingKyc: Int? = null)
```
_No KDoc at source._

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeModules.kt:438</code></summary>

```kotlin
@Composable
internal fun NeedsAttention(
    attention: Attention,
    // Null when the user lacks COLLECT: the overdue / due-today rows then open nothing (they route to
    // the collection sheet, which needs that permission — device 2026-12-12, a non-collect user was
    // taken into the collection sheet). The counts still show; the rows are just not tappable.
    onOpen: (() -> Unit)?,
```

</details>

```kotlin
sealed interface Submission
```
Something this user submitted that someone else must approve (Waiting for approval).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDetail.kt:28</code></summary>

```kotlin

/** [Submission.waitedDays] from the submitted epoch day to [today]; never negative. */
internal fun Submission.waitedSince(today: Long?): Submission {
    val days = waitedDays?.let { since -> today?.let { (it - since).toInt().coerceAtLeast(0) } }
    return when (this) {
        is Submission.Loan -> copy(waitedDays = days)
        is Submission.Client -> copy(waitedDays = days)
```

</details>

```kotlin
data class Approval(
```
One approval waiting on the supervisor (Needs your approval) — a maker-checker entry.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/depositaccounts/ClientDepositAccountsScreen.kt:253</code></summary>

```kotlin
    val productLabel = stringResource(kind.productRes)
    val notAvailable = stringResource(Res.string.feature_client_deposit_accounts_not_available)
    val pendingApproval = stringResource(Res.string.feature_client_deposit_accounts_pending_approval)

    LazyColumn(modifier = modifier.testTag(ClientDepositAccountsTestTags.LIST)) {
        // Keyed by account id, not by index: the originals tracked the open card by LIST POSITION,
        // so a refresh that reordered or removed an account left a DIFFERENT account expanded.
```

</details>

```kotlin
sealed interface ApprovalSubject
```
What an `Approval` is about, as the supervisor frame names it on the row.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDetail.kt:42</code></summary>

```kotlin
    val clientName = clientName?.toNameCase()
    val subject = when {
        "LOAN" in entity && clientName != null -> ApprovalSubject.Loan(null, null, clientName)
        "SAVINGS" in entity && clientName != null -> ApprovalSubject.Savings(clientName, savingsAccountNo)
        entity == "CLIENT" && clientName != null -> ApprovalSubject.Client(clientName)
        else -> null
    }
```

</details>

```kotlin
data class Approvals(val top: List<Approval>, val total: Int)
```
Needs your approval: the first few and how many there are in all.

<details><summary>Used in the template — <code>feature/checkerinbox/src/commonMain/kotlin/kpt/feature/checkerinbox/ui/CheckerInboxScreen.kt:180</code></summary>

```kotlin
            if (state.isDeciding) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (state.tab) {
                InboxTab.APPROVALS -> Approvals(state, inbox, onAction, onRefresh, canDecide)
                InboxTab.RESCHEDULES -> Reschedules(reschedules, onAction, onRefresh)
            }
        }
    }
```

</details>

```kotlin
data class BranchToday(val collectedPercent: Double?, val par30: Double?)
```
Branch today. A null figure is one Home cannot work out from what the user may read; officers in the field has no source yet and is not shown (gap 6).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomePreviews.kt:98</code></summary>

```kotlin
    ),
    actions = HomeQuickAction.entries.filter { it.decides || it == HomeQuickAction.REPORTS },
    branch = ScreenState.Content(BranchToday(collectedPercent = 82.0, par30 = 3.1)),
    reports = ScreenState.Content(listOf(HomeReport("Branch collection summary"), HomeReport("PAR30 & overdue aging"))),
)

@Composable
```

</details>

```kotlin
data class Portfolio(val office: Boolean, val books: List<PortfolioBook>, val fromDevice: Boolean)
```
A loan book (ui.yaml#portfolio): its size and health per currency, never added across currencies.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomePortfolio.kt:60</code></summary>

```kotlin
@Composable
internal fun PortfolioCard(
    portfolio: Portfolio,
    updatedAt: Instant?,
    onOpen: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
```

</details>

```kotlin
data class HomeReport(val name: String)
```
A report the user can run. Fineract has no pins, so Home lists the first three runnable reports; reports run on the server only, so offline each says it needs the network.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:308</code></summary>

```kotlin
@Composable
private fun Reports(
    reports: ScreenState<List<HomeReport>>?,
    title: String,
    online: Boolean,
    onNavigate: (HomeNavigation) -> Unit,
) {
```

</details>

```kotlin
enum class SearchHint
```
Which hint the search bar shows — from what the user can do, never from a role name.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeTop.kt:87</code></summary>

```kotlin
@Composable
internal fun HomeSearchBar(
    hint: SearchHint,
    sync: SyncStatus,
    initials: String,
    firstName: String,
    onSearch: (() -> Unit)?,
```

</details>

```kotlin
enum class SyncIcon
```
The sync icon's state (ui.yaml#search_bar.sync_icon).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeTop.kt:171</code></summary>

```kotlin
@Composable
private fun syncIconDescription(sync: SyncStatus): String = when (sync.icon) {
    SyncIcon.Synced -> stringResource(Res.string.feature_home_d4_sync_cd_synced)
    SyncIcon.Waiting -> pluralStringResource(Res.plurals.feature_home_d4_sync_cd_waiting, sync.waiting, sync.waiting)
    SyncIcon.Offline -> stringResource(Res.string.feature_home_d4_sync_cd_offline)
    SyncIcon.Failed -> stringResource(Res.string.feature_home_d4_sync_cd_failed)
    SyncIcon.Sending -> stringResource(Res.string.feature_home_d6_sync_cd_sending)
```

</details>

```kotlin
data class SyncStatus(
```
What the device holds that the server does not have yet.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomePreviews.kt:69</code></summary>

```kotlin
    allActions = AllAction.entries,
    canCreate = true,
    sync = SyncStatus(waiting = 3),
)

private val supervisor = HomeState(
    ready = true,
```

</details>

```kotlin
data class Progress(val done: Int, val total: Int)
```
A download's progress.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomePreviews.kt:207</code></summary>

```kotlin
@Preview(widthDp = 412, heightDp = 1650)
@Composable
internal fun HomeFirstSyncPreview() = Frame(officer.copy(sync = SyncStatus(firstSync = Progress(52, 124))))

/** "Home — Sync failed": the one Home alert, and the red dot on the sync icon. */
@Preview(widthDp = 412, heightDp = 1650)
@Composable
```

</details>

```kotlin
enum class HomeQuickAction
```
Every quick action, in Your actions order — each shown only with its catalogue permission (no role).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:250</code></summary>

```kotlin
            stop = stop,
            onStart = { onNavigate(HomeNavigation.CollectionSheet) }
                .takeIf { HomeQuickAction.COLLECT in state.actions },
        )
        is NextStop.NoMeetings -> NoMeetingsRow(stop.nextMeetingDate)
        null -> Unit
    }
```

</details>

```kotlin
data class HomeState(
```
Everything Home renders. Each remote module owns its `ScreenState`, so one slow or failing source never blanks the rest; a module whose permission is absent is null and never drawn (IA rules 1 and 4).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:101</code></summary>

```kotlin
@Composable
internal fun HomeContent(
    state: HomeState,
    onAction: (HomeAction) -> Unit,
    onNavigate: (HomeNavigation) -> Unit,
    modifier: Modifier = Modifier,
    hour: Int = currentHour(),
```

</details>

```kotlin
sealed interface HomeAction
```
What the user asked Home to do.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:102</code></summary>

```kotlin
internal fun HomeContent(
    state: HomeState,
    onAction: (HomeAction) -> Unit,
    onNavigate: (HomeNavigation) -> Unit,
    modifier: Modifier = Modifier,
    hour: Int = currentHour(),
    width: WindowWidth = currentWindowWidth(),
```

</details>

```kotlin
sealed interface HomeNavigation
```
Where a tap leaves Home; the nav graph owns the destinations.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/AllActions.kt:101</code></summary>

```kotlin

    /** Where tapping it goes: its own screen, or Search to pick the client it acts on. */
    val target: HomeNavigation
        get() = when (this) {
            COLLECTION_SHEET -> HomeNavigation.CollectionSheet
            NEW_CLIENT -> HomeNavigation.NewClient
            APPROVE_LOANS -> HomeNavigation.LoanQueue(LOAN_SUBMITTED)
```

</details>

### `feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeOverlays.kt`

```kotlin
fun AvatarMenu(
```
The avatar menu (ui.yaml#avatar_menu): `fixed top-20 right-4 w-`300px` rounded-lg bg-light-surface-container-high shadow-lg` over a scrim — the user (40dp avatar, title-md name, body-sm "username · office · tenant"), then Profile · Settings · Offline & sync · Path tracking · Help, and Sign out in the error colour. Public (not internal) because the D8 Clients directory opens the SAME menu from its own toolbar avatar — the fork seam (`cmp-navigation`) renders it over the Clients tab so every tab root reaches the account menu the same way. Home remains its only in-module caller.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:168</code></summary>

```kotlin
            onSearch = onSearch,
            onSync = { onNavigate(HomeNavigation.SyncSheet) },
            onAvatar = { onAction(HomeAction.AvatarMenu(open = true)) },
        )
    }
    if (search != null && state.searchable) {
        GlobalSearchBar(search) { open -> bar(open) }
```

</details>

```kotlin
fun AllActionsOverlay(onNavigate: (HomeNavigation) -> Unit, onDismiss: () -> Unit)
```
All actions opened from the app shell's Create (the rail and the drawer, D4) — the same sheet Home's own Create and More open, listing what `kpt.core.ui.access.LocalAccess` allows.

```kotlin
fun canCreate(access: kpt.core.model.access.Access): Boolean = access.canCreateAnything()
```
Whether the shell's Create shows: the user may create something (hide, never disable).

### `feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeTags.kt`

```kotlin
object HomeTags
```
The D4 Home's test tags — the `testTag` values in home ui.yaml#components; change one there, change it here.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:125</code></summary>

```kotlin
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag(HomeTags.SCROLL),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
```

</details>

- `const val SCROLL = "home_dashboard_scroll"` — The scrolling body.
- `const val SEARCH_BAR = "home_search_bar"` — The search bar at the top of Home.
- `const val SYNC_ICON = "home_sync_icon"` — The search bar's sync icon.
- `const val AVATAR = "home_avatar"` — The search bar's avatar.
- `const val GREETING = "home_greeting"` — The greeting and day line.
- `const val LOADING = "home_loading"` — The Home-shaped shimmer on first open.
- `const val FIRST_SYNC = "home_first_sync"` — The first sign-in download's progress row.
- `const val SYNC_FAILED = "home_sync_failed"` — The sync-failed alert.
- `const val RETRY_SYNC = "home_retry_sync"` — The sync-failed alert's Retry.
- `const val NEXT_STOP = "home_next_stop"` — The Next stop card.
- `const val START_COLLECTION = "home_start_collection"` — Next stop's Start collection.
- `const val DIRECTIONS = "home_directions"` — Next stop's Directions (the centre's saved place).
- `const val MAP_THUMBNAIL = "home_map_thumbnail"` — Next stop's route thumbnail; opens Directions too.
- `const val NO_MEETINGS = "home_no_meetings"` — The no-meetings line in place of Next stop.
  _…more members; read the file._

### `feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeViewModel.kt`

```kotlin
class HomeViewModel(
```
The D4 Home (MIFOSAC-860, home ui.yaml + data-flow.yaml): one Home per role, each module its own stream and its own `ScreenState`, so one slow or failing source never blanks the others.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:76</code></summary>

```kotlin
    onNavigate: (HomeNavigation) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    // Global search (D5): the bar is its collapsed end, the overlay grows out of it. Everything Home can read.
    val search = rememberSearchBarState()
```

</details>

### `feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/LoanQueue.kt`

```kotlin
data class LoanQueueRoute(val status: Int)
```
The officer's own loans in one Fineract status (100 submitted · 200 approved) — the work-queue tap-through.

```kotlin
fun NavController.navigateToLoanQueue(status: Int) = navigate(LoanQueueRoute(status))
```
Opens the loan queue for the loans in Fineract `status`.

```kotlin
fun NavGraphBuilder.loanQueueDestination(onBack: () -> Unit, onLoanClick: (Long) -> Unit)
```
Registered by the fork's nav graph, which owns the loan-profile route the rows open.

```kotlin
class LoanQueueViewModel(
```
Backs the loan queue: the officer's own loans in the route's status, scoped by the same staff-or-office rule as the dashboard count.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/di/HomeModule.kt:24</code></summary>

```kotlin
    viewModelOf(::SearchViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::LoanQueueViewModel)
    viewModelOf(::PendingClientsViewModel)
    viewModelOf(::MissingKycViewModel)
}
```

</details>

### `feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/PendingClients.kt`

```kotlin
data object PendingClientsRoute
```
The work queue's "Clients pending activation": the office's clients waiting to be activated.

```kotlin
fun NavController.navigateToPendingClients() = navigate(PendingClientsRoute)
```
Opens the pending-activation list.

```kotlin
fun NavGraphBuilder.pendingClientsDestination(
```
The pending-activation list. A row opens the client; `activate` — the shell's `AppFlow.ACTIVATE_CLIENT` link — puts Activate on each row for a role with ACTIVATE_CLIENT.

```kotlin
data object MissingKycRoute
```
Home's "Documents missing": the officer's downloaded clients with no identifier.

```kotlin
fun NavController.navigateToMissingKyc() = navigate(MissingKycRoute)
```
Opens the documents-missing list.

```kotlin
fun NavGraphBuilder.missingKycDestination(onBack: () -> Unit, onClientClick: (Long) -> Unit)
```
The documents-missing list; a row opens the client, where the identifier is added.

```kotlin
class MissingKycViewModel(
```
The officer's active clients without an identifier — the list behind Home's count, from the same device-only read (the officer's book, or the office's for a user who is no loan officer).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/di/HomeModule.kt:26</code></summary>

```kotlin
    viewModelOf(::LoanQueueViewModel)
    viewModelOf(::PendingClientsViewModel)
    viewModelOf(::MissingKycViewModel)
}
```

</details>

```kotlin
class PendingClientsViewModel(
```
The office's pending clients — the list behind the Home count, from the same query.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/di/HomeModule.kt:25</code></summary>

```kotlin
    viewModelOf(::HomeViewModel)
    viewModelOf(::LoanQueueViewModel)
    viewModelOf(::PendingClientsViewModel)
    viewModelOf(::MissingKycViewModel)
}
```

</details>

### `feature/home/src/commonMain/kotlin/kpt/feature/home/di/HomeModule.kt`

```kotlin
val HomeModule = module
```
Koin bindings for the home feature's view models: dashboard, search and loan queue.

### `feature/home/src/commonMain/kotlin/kpt/feature/home/search/GlobalSearch.kt`

```kotlin
fun GlobalSearchBar(
```
The collapsed end of global search: `collapsed` draws the screen's own bar or icon and calls `open` on tap. The expanded view animates from where this sits.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:172</code></summary>

```kotlin
    }
    if (search != null && state.searchable) {
        GlobalSearchBar(search) { open -> bar(open) }
    } else {
        bar({ onNavigate(HomeNavigation.Search()) }.takeIf { state.searchable })
    }
    Spacer(Modifier.height(8.dp))
```

</details>

```kotlin
fun GlobalSearchOverlay(
```
The expanded end of global search, over the whole window. Opening a result closes it and leaves through `onOpen` / `onOpenRecent`; closing it (back arrow or system Back) clears the query.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/dashboard/HomeDashboardScreen.kt:88</code></summary>

```kotlin
        search = search,
        searchOverlay = {
            GlobalSearchOverlay(
                state = search,
                scope = SearchScope.Everything,
                onOpen = { type, id -> onNavigate(HomeNavigation.SearchResult(type, id)) },
                onOpenRecent = { onNavigate(HomeNavigation.Record(it.kind, it.id)) },
```

</details>

### `feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchScreen.kt`

```kotlin
fun SearchScreen(
```
Global search (D5, MIFOSAC-861; Stitch "Search — …" frames, export 18). Opened from Home's search bar with the field focused; back returns to Home.

### `feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchTags.kt`

```kotlin
object SearchTags
```
Search's test tags (search ui.yaml#components testTag).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchParts.kt:101</code></summary>

```kotlin
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag(SearchTags.BACK)) {
            Icon(
                AppIcons.Back,
                contentDescription = stringResource(Res.string.feature_home_d5_back),
                tint = colors.onSurface,
```

</details>

- `const val SCREEN = "search_screen"` — The whole screen.
- `const val FIELD = "search_field"` — search_field.
- `const val BACK = "search_back"` — The field's back arrow.
- `const val CLEAR = "search_clear"` — The field's clear (×).
- `const val CHIPS = "search_type_chips"` — type_chips.
- `const val RECENT_SEARCHES = "search_recent_searches"` — recent_searches.
- `const val CLEAR_ALL = "search_clear_all"` — Recent searches' Clear all.
- `const val RECENTLY_OPENED = "search_recently_opened"` — recently_opened.
- `const val NO_RECENTS = "search_no_recents"` — no_recents_hint.
- `const val LOADING = "search_loading"` — results_shimmer.
- `const val RESULTS = "search_results"` — result_groups / result_list.
- `const val NO_RESULTS = "search_no_results"` — no_results_block.
- `const val SEARCH_ALL_TYPES = "search_all_types"` — No results' Search all types.
- `const val OFFLINE = "search_offline"` — offline_line.
  _…more members; read the file._

### `feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchViewModel.kt`

```kotlin
class SearchViewModel(
```
Global search (D5, MIFOSAC-861): search as you type over the records this user may read, in `scope` — everything from Home, a section's own kind from its search bar.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/di/HomeModule.kt:22</code></summary>

```kotlin
/** Koin bindings for the home feature's view models: dashboard, search and loan queue. */
val HomeModule = module {
    viewModelOf(::SearchViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::LoanQueueViewModel)
    viewModelOf(::PendingClientsViewModel)
    viewModelOf(::MissingKycViewModel)
```

</details>

```kotlin
enum class ServerState
```
Where the server's answer stands.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchSamples.kt:51</code></summary>

```kotlin
    val searching = searchedLaks.copy(hits = null)

    val grouped = searchedLaks.copy(hits = clients + others, serverState = ServerState.Done)

    // A chip searches its own type, so the stream holds only that type's rows.
    val clientsOnly = grouped.copy(chip = SearchType.CLIENT, hits = clients)
```

</details>

```kotlin
enum class SearchView
```
What the screen shows under the field (search ui.yaml#states).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchScreen.kt:141</code></summary>

```kotlin
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = topPadding, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(if (state.view == SearchView.Results) 20.dp else 24.dp),
    ) {
        when (state.view) {
            SearchView.Recents -> {
                if (state.recentSearches.isNotEmpty()) item { RecentSearches(state.recentSearches, onAction) }
```

</details>

```kotlin
data class SearchGroup(val type: SearchType, val hits: List<SearchHit>)
```
One type's results.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchResults.kt:76</code></summary>

```kotlin
@Composable
internal fun ResultGroup(
    group: SearchGroup,
    max: Int?,
    onAction: (SearchAction) -> Unit,
    modifier: Modifier = Modifier,
) {
```

</details>

```kotlin
data class SearchState(
```
The search screen's state.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/search/SearchPreviews.kt:18</code></summary>

```kotlin

@Composable
private fun Frame(state: SearchState, width: WindowWidth = WindowWidth.Compact) {
    KptTheme(darkTheme = false) {
        SearchContent(state = state, onAction = {}, onBack = {}, width = width, autofocus = false)
    }
}
```

</details>

```kotlin
sealed interface SearchAction
```
What the user did on the search screen (search ui.yaml#components).

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/search/GlobalSearch.kt:85</code></summary>

```kotlin
    val close: () -> Unit = { coroutines.launch { state.animateToCollapsed() } }
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == SearchBarValue.Collapsed) viewModel.trySendAction(SearchAction.Close)
    }
    EventsEffect(viewModel.eventFlow) { event ->
        state.snapTo(0f)
        when (event) {
```

</details>

```kotlin
sealed interface SearchEvent
```
One-off effects of the search screen.

<details><summary>Used in the template — <code>feature/home/src/commonMain/kotlin/kpt/feature/home/search/GlobalSearch.kt:90</code></summary>

```kotlin
        state.snapTo(0f)
        when (event) {
            is SearchEvent.Open -> onOpen(event.type, event.id)
            is SearchEvent.OpenRecent -> onOpenRecent(event.record)
        }
    }
    val width = currentWindowWidth()
```

</details>

### `feature/home/src/commonMain/kotlin/kpt/feature/home/ui/TestTags.kt`

```kotlin
object TestTags
```
Test-tag registry for the home / bottom-nav dashboard. Consumed by: - `HomeScreen` via `Modifier.testTag(...)`.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/detail/ChargeDetailScreen.kt:106</code></summary>

```kotlin
        title = stringResource(Res.string.feature_charge_details),
        onBackPressed = { onAction(ChargeDetailAction.NavigateBack) },
        modifier = modifier.testTag(TestTags.ChargeDetail.SCREEN),
        actions = {
            // Only with something to edit, and only where Fineract can update it.
            if (canEdit && charge is ScreenState.Content) {
                IconButton(
```

</details>

- `const val SCREEN: String = "home.screen"` — Root `Scaffold` surface of `HomeScreen` — always rendered regardless of dashboard loading state. Stable target for Compose UI tests.
- `const val LOAN_QUEUE: String = "home_loan_queue"` — The loan-queue screen's list.
- `fun loanQueueRow(loanId: Long): String = "home_loan_queue_row_$loanId"` — One loan-queue row, keyed by its loan id.
- `const val PENDING_CLIENTS: String = "home_pending_clients"` — The pending-activation list.
- `fun pendingClientRow(clientId: Long): String = "home_pending_client_row_$clientId"` — One pending client, keyed by its id.
- `fun pendingClientActivate(clientId: Long): String = "home_pending_client_activate_$clientId"` — A pending client's Activate button.
- `const val SEARCH: String = "home.search"` — Search — its own destination behind the top bar's magnifier (SearchNavigation).
- `const val SEARCH_FIELD: String = "home.search.field"` — The search query field.
- `const val SEARCH_FILTERS: String = "home.search.filters"` — The row of record-type filter chips.
- `const val SEARCH_EXACT_MATCH: String = "home.search.exact_match"` — The exact-match switch.
- `const val SEARCH_RESULTS: String = "home.search.results"` — The search results list.
- `fun searchResult(entityId: Int): String = "home.search.result.$entityId"` — One result row, keyed by its entity id — so a test can assert that a CLIENT row is clickable while a SAVING row, whose destination is not ported, is not.

---

_41 type(s), 57 function(s)/property(ies); 97 carry KDoc at source; 0 authored example(s); 39 live call site(s)._
<!-- api-docs:end -->
