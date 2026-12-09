/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.center.GeoPoint
import kpt.core.model.dashboard.PortfolioBook
import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord

/*
 * One preview per D4 Stitch frame (idea-layer/mockups/home/stitch/d4-*), rendered at the frame's width and tall
 * enough to hold the whole page so each golden compares against its `screen.png`. Tablet and wide render Home's
 * content area: the 840dp frame less its 96dp rail, the 1280dp frame less its 280dp drawer (the shell draws those).
 * Literals are PREVIEW FIXTURE DATA (ui.yaml#state_detail demo_data) — never reachable from the running app.
 */

private val inr = { amount: Double -> Money(amount, "INR", "₹") }

private val asha = HomeGreeting(
    firstName = "Asha",
    initials = "AD",
    username = "fieldofficer",
    officeName = "CENTRAL",
    tenant = "mifos-bank-1",
    businessDate = "2026-12-08",
    meetingsToday = 3,
    dueToday = listOf(inr(124_500.0)),
)

private val recent = listOf("Lakshmi Devi", "Meena Kumari", "Sunita Devi", "Ramesh Kumar", "Kamla Bai")
    .mapIndexed { i, name -> RecentRecord(RecentKind.CLIENT, i + 1L, name, detail = "Rampur Centre · CENTRAL") }

private val officer = HomeState(
    ready = true,
    greeting = asha,
    nextStop = ScreenState.Content(
        NextStop.Meeting(1, "Rampur Centre", "10:00", listOf(inr(24_000.0)), 12, place = GeoPoint(27.57, 80.68)),
    ),
    attention = ScreenState.Content(
        Attention(
            overdue = CountAmount(7, listOf(inr(38_200.0))),
            dueToday = CountAmount(5, listOf(inr(11_500.0))),
            missingKyc = 2,
        ),
    ),
    submissions = ScreenState.Content(
        listOf(
            Submission.Loan(1, "Business loan", inr(30_000.0), "Lakshmi Devi", waitedDays = 2),
            Submission.Client(2, "Meena Kumari", waitedDays = 1),
        ),
    ),
    reports = ScreenState.Content(listOf(HomeReport("Collection sheet summary"), HomeReport("Overdue by centre"))),
    recent = recent,
    actions = HomeQuickAction.entries,
    allActions = AllAction.entries,
    canCreate = true,
    sync = SyncStatus(waiting = 3),
)

private val supervisor = HomeState(
    ready = true,
    greeting = HomeGreeting(
        firstName = "Rajesh",
        initials = "RS",
        officeName = "Sitapur Branch",
        businessDate = "2026-12-08",
        pendingApprovals = 12,
    ),
    approvals = ScreenState.Content(
        Approvals(
            top = listOf(
                Approval(
                    1,
                    "CREATE",
                    "LOAN",
                    "Asha",
                    ApprovalSubject.Loan("Business loan", inr(30_000.0), "Lakshmi Devi"),
                ),
                Approval(2, "ACTIVATE", "CLIENT", "Asha", ApprovalSubject.Client("Meena Kumari", kycVerified = true)),
                Approval(3, "APPROVE", "SAVINGSACCOUNT", "Vikram", ApprovalSubject.Savings("Sunita Devi", "000000026")),
            ),
            total = 12,
        ),
    ),
    actions = HomeQuickAction.entries.filter { it.decides || it == HomeQuickAction.REPORTS },
    branch = ScreenState.Content(BranchToday(collectedPercent = 82.0, par30 = 3.1)),
    reports = ScreenState.Content(listOf(HomeReport("Branch collection summary"), HomeReport("PAR30 & overdue aging"))),
)

@Composable
private fun Frame(state: HomeState, width: WindowWidth = WindowWidth.Compact, hour: Int = 9) {
    KptTheme(darkTheme = false) {
        HomeContent(state = state, onAction = {}, onNavigate = {}, hour = hour, width = width)
    }
}

/** "Home" — the field officer's day. */
@Preview(widthDp = 412, heightDp = 1574)
@Composable
internal fun HomeContentPreview() = Frame(officer)

/** "Home — Tablet": the same Home in two columns beside the rail. */
@Preview(widthDp = 744, heightDp = 1180)
@Composable
internal fun HomeContentTabletPreview() = Frame(officer, WindowWidth.Medium)

/** "Home — Wide": two columns beside the permanent drawer. */
@Preview(widthDp = 1000, heightDp = 1024)
@Composable
internal fun HomeContentWidePreview() = Frame(officer, WindowWidth.Expanded)

/** "Supervisor Home". */
@Preview(widthDp = 412, heightDp = 1024)
@Composable
internal fun HomeSupervisorPreview() = Frame(supervisor)

/**
 * Stitch "Supervisor Home — Real data" (2026-12-10): the mifos-bank-1 gateway's own data — long names,
 * two currencies, the due amount kept with its word. Pins the long-text rules: titles wrap to two lines.
 */
@Preview(widthDp = 412, heightDp = 1700)
@Composable
internal fun HomeRealDataPreview() = Frame(
    supervisor.copy(
        greeting = supervisor.greeting.copy(
            firstName = "Israel",
            initials = "IM",
            officeName = "CENTRAL",
            businessDate = "2026-03-05",
            pendingApprovals = 8,
            dueToday = listOf(Money(4_480.0, "MXN", "MX$")),
        ),
        approvals = ScreenState.Content(
            Approvals(
                top = List(3) {
                    Approval(it, "ACTIVATE", "CLIENT", "supervisor", ApprovalSubject.Client("Fernando Juarez Robles"))
                },
                total = 8,
            ),
        ),
        attention = ScreenState.Content(
            Attention(
                overdue = CountAmount(59, listOf(Money(1_107_729.0, "MXN", "MX$"), Money(4_295.0, "USD", "US$"))),
                dueToday = CountAmount(1, listOf(Money(4_480.0, "MXN", "MX$"))),
                missingKyc = 94,
            ),
        ),
        submissions = ScreenState.Content(
            listOf(
                Submission.Client(1, "Geralt Of Rivia", waitedDays = 0),
                Submission.Client(2, "Fernando Juarez Robles", waitedDays = 0),
            ),
        ),
        // Active Loans - Summary for CENTRAL, run per currency (2026-12-10); the server prints "$" for both.
        portfolio = ScreenState.Content(
            Portfolio(
                office = true,
                books = listOf(
                    PortfolioBook("MXN", "$", 1_958_790.06, 1_025_509.94, activeLoans = 53, clients = 31),
                    PortfolioBook("USD", "$", 5_938.33, 3_386.98, activeLoans = 7, clients = 1),
                ),
                fromDevice = false,
            ),
        ),
    ),
)

/** "Home — Report viewer": Find a client and Your reports, no Create. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun HomeReportViewerPreview() = Frame(
    HomeState(
        ready = true,
        greeting = asha,
        recent = recent.take(3),
        reports = ScreenState.Content(listOf(HomeReport("Collection sheet summary"), HomeReport("Overdue by centre"))),
    ),
)

/** "Home — No meetings · All caught up". */
@Preview(widthDp = 412, heightDp = 1400)
@Composable
internal fun HomeNoMeetingsPreview() = Frame(
    officer.copy(
        greeting = asha.copy(meetingsToday = 0, dueToday = emptyList()),
        nextStop = ScreenState.Content(NextStop.NoMeetings("2026-12-10")),
        attention = ScreenState.Content(Attention(CountAmount(0, emptyList()), CountAmount(0, emptyList()))),
        sync = SyncStatus(),
    ),
)

/** "Home — First sync": the slim progress row under the search bar. */
@Preview(widthDp = 412, heightDp = 1650)
@Composable
internal fun HomeFirstSyncPreview() = Frame(officer.copy(sync = SyncStatus(firstSync = Progress(52, 124))))

/** "Home — Sync failed": the one Home alert, and the red dot on the sync icon. */
@Preview(widthDp = 412, heightDp = 1650)
@Composable
internal fun HomeSyncFailedPreview() = Frame(officer.copy(sync = SyncStatus(failed = 3)))

/** "Home — Offline": identical to Home; only the sync icon turns amber cloud-off. */
@Preview(widthDp = 412, heightDp = 1574)
@Composable
internal fun HomeOfflinePreview() = Frame(officer.copy(sync = SyncStatus(online = false)))

/** "Home — Error": nothing cached and every module failed; recent clients still show. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun HomeErrorPreview() = Frame(
    HomeState(
        ready = true,
        greeting = asha,
        nextStop = ScreenState.Error(IllegalStateException("preview")),
        attention = ScreenState.Error(IllegalStateException("preview")),
        recent = recent,
        sync = SyncStatus(waiting = 3),
    ),
)

/** "Home — Loading": the Home-shaped shimmer. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun HomeLoadingPreview() = Frame(HomeState())

/** "Home — Avatar menu". */
@Preview(widthDp = 412, heightDp = 915)
@Composable
internal fun HomeAvatarMenuPreview() = Frame(officer.copy(avatarMenuOpen = true))

/** "All actions". */
@Preview(widthDp = 412, heightDp = 1600)
@Composable
internal fun HomeAllActionsPreview() = Frame(officer.copy(allActionsOpen = true))
