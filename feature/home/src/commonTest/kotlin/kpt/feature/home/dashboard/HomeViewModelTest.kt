/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kpt.core.data.testing.ExperimentalDataTestingApi::class)

package kpt.feature.home.dashboard

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonPrimitive
import kpt.core.base.store.infra.DraftInventory
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.testing.FakeAccessControl
import kpt.core.data.testing.FakeCenterRepository
import kpt.core.data.testing.FakeCheckerInboxCommandRepository
import kpt.core.data.testing.FakeCheckerInboxRepository
import kpt.core.data.testing.FakeClientRepository
import kpt.core.data.testing.FakeCollectionSheetRepository
import kpt.core.data.testing.FakeDashboardRepository
import kpt.core.data.testing.FakeNetworkMonitor
import kpt.core.data.testing.FakeOfflineSyncRepository
import kpt.core.data.testing.FakeRecentRecordsRepository
import kpt.core.data.testing.FakeReportRepository
import kpt.core.data.testing.FakeServerConfigRepository
import kpt.core.data.testing.FakeSessionRepository
import kpt.core.model.center.Center
import kpt.core.model.center.CenterWithAssociations
import kpt.core.model.center.CentreLocation
import kpt.core.model.center.GeoPoint
import kpt.core.model.collectionsheet.ClientCollectionSheet
import kpt.core.model.collectionsheet.CollectionSheetResponse
import kpt.core.model.collectionsheet.GroupCollectionSheet
import kpt.core.model.collectionsheet.IndividualCollectionSheet
import kpt.core.model.dashboard.DashboardClient
import kpt.core.model.dashboard.DashboardLoan
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.dashboard.PortfolioBook
import kpt.core.model.objects.checkerinboxtask.CheckerTask
import kpt.core.model.objects.collectionsheets.CollectionMeetingCalendar
import kpt.core.model.objects.collectionsheets.LoanCollectionSheet
import kpt.core.model.objects.noncoreobjects.Identifier
import kpt.core.model.objects.template.loan.Currency
import kpt.core.model.objects.users.User
import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** D4 Home (MIFOSAC-860): one Home per role, each module from its own permitted source. */
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val officer = setOf(
        "READ_COLLECTIONSHEET", "READ_LOAN", "READ_CLIENT", "READ_CALENDAR", "READ_CENTER", "READ_REPORT",
        "READ_Active Loans", "CREATE_CLIENT", "CREATE_LOAN", "REPAYMENT_LOAN", "CREATE_SAVINGSACCOUNT",
    )

    private fun loan(id: Long, by: String = "fieldofficer", arrears: Boolean = false, overdue: Double = 0.0) =
        DashboardLoan(
            id = id, accountNo = "$id", clientName = "Lakshmi Devi", loanOfficerId = 1, submittedByUsername = by,
            inArrears = arrears, principalOutstanding = 1000.0, principalOverdue = overdue, totalOutstanding = 1000.0,
            totalOverdue = overdue, currencyCode = "INR", currencySymbol = "₹", productName = "Business loan",
            principal = 30000.0,
        )

    private fun centre(id: Int, time: String, dates: List<List<Int>>) = CenterWithAssociations(
        id = id,
        name = "Centre $id",
        collectionMeetingCalendar = CollectionMeetingCalendar(
            nextTenRecurringDates = dates,
            meetingTime = JsonPrimitive(time),
        ),
    )

    private class Drafts(initial: List<DraftRecord> = emptyList()) : DraftInventory {
        val rows = MutableStateFlow(initial)
        val retried = mutableListOf<Long>()
        override fun observeAll(): Flow<List<DraftRecord>> = rows
        override suspend fun discard(id: Long) = Unit
        override suspend fun retry(id: Long) {
            retried += id
        }
        override suspend fun pruneExpired() = Unit
    }

    private fun draft(id: Long, status: SubmitOutboxStatus) =
        DraftRecord(id, "form", null, status, createdAtMs = 0, updatedAtMs = 0, errorMessage = null)

    private class Fixture(
        val permissions: Set<String>,
        val dashboard: FakeDashboardRepository = FakeDashboardRepository(
            user = DashboardUser(id = 32, firstname = "IRVING", lastname = "ZAMBRANO", staffId = 1),
            loansByStatus = mapOf(100 to emptyList(), 200 to emptyList(), 300 to emptyList()),
            clientsByStatus = mapOf("pending" to emptyList()),
        ),
        val centers: FakeCenterRepository = FakeCenterRepository(),
        val inbox: FakeCheckerInboxRepository = FakeCheckerInboxRepository(),
        val drafts: Drafts = Drafts(),
        val network: FakeNetworkMonitor = FakeNetworkMonitor(),
        val recent: List<RecentRecord> = emptyList(),
        val sheets: FakeCollectionSheetRepository =
            FakeCollectionSheetRepository(ScreenState.Content(IndividualCollectionSheet())),
        val clients: FakeClientRepository = FakeClientRepository(),
    ) {
        val reports = FakeReportRepository()
        val commands = FakeCheckerInboxCommandRepository(inbox)
        val vm = HomeViewModel(
            sessionRepository = FakeSessionRepository(
                User(
                    username = "fieldofficer",
                    userId = 32,
                    officeId = 1,
                    officeName = "CENTRAL",
                    permissions = permissions.toList(),
                ),
            ),
            dashboardRepository = dashboard,
            checkerInboxRepository = inbox,
            checkerInboxCommands = commands,
            collectionSheetRepository = sheets,
            centerRepository = centers,
            reportRepository = reports,
            draftInventory = drafts,
            offlineSyncRepository = FakeOfflineSyncRepository(),
            networkMonitor = network,
            serverConfigRepository = FakeServerConfigRepository(),
            recentRecordsRepository = FakeRecentRecordsRepository(recent),
            clientRepository = clients,
            accessControl = FakeAccessControl(*permissions.toTypedArray()),
        )
    }

    /**
     * The cards are exposed streams (vm-stream-idiom); merge them into the state exactly as the screen does,
     * so the existing assertions on `it.approvals` / `it.nextStop` / `it.greeting` read the rendered whole.
     */
    private fun Fixture.merged(): Flow<HomeState> = combine(
        vm.stateFlow,
        vm.greeting,
        vm.nextStop ?: flowOf<ScreenState<NextStop>?>(null),
        vm.attention ?: flowOf<ScreenState<Attention>?>(null),
        vm.submissions ?: flowOf<ScreenState<List<Submission>>?>(null),
    ) { base, g, ns, at, sub ->
        base.copy(greeting = g, nextStop = ns, attention = at, submissions = sub)
    }
        .combine(vm.approvals ?: flowOf<ScreenState<Approvals>?>(null)) { s, ap -> s.copy(approvals = ap) }
        .combine(vm.branch ?: flowOf<ScreenState<BranchToday>?>(null)) { s, br -> s.copy(branch = br) }
        .combine(vm.portfolio ?: flowOf<ScreenState<Portfolio>?>(null)) { s, pf -> s.copy(portfolio = pf) }
        .combine(vm.reports ?: flowOf<ScreenState<List<HomeReport>>?>(null)) { s, rp -> s.copy(reports = rp) }

    private suspend fun Fixture.settled(): HomeState = merged().first { !it.isLoading }

    /** Waits for one module's content. */
    private suspend fun <T> Fixture.content(module: (HomeState) -> ScreenState<T>?): T =
        (merged().first { module(it) is ScreenState.Content }.let(module) as ScreenState.Content).data

    @Test
    fun modulesFollowPermissionsNotARoleSomeoneWithBothSeesBoth() = runTest(dispatcher) {
        // Collection rights AND a checker right: both the field work and the approvals, no role picked.
        val tasks = listOf(CheckerTask(1, 1, "", "asha", "CREATE", "LOAN", "1"))
        val f = Fixture(officer + "APPROVE_LOAN_CHECKER" + "APPROVE_LOAN", inbox = FakeCheckerInboxRepository(tasks))
        val state = f.merged().first { it.approvals is ScreenState.Content && it.attention is ScreenState.Content }
        assertTrue(HomeQuickAction.COLLECT in state.actions)
        assertTrue(HomeQuickAction.APPROVE_LOANS in state.actions)
        assertTrue(state.canCreate)
    }

    @Test
    fun theFieldOfficerIsGreetedByFirstNameWithTheirActionsInOrder() = runTest(dispatcher) {
        val f = Fixture(officer)
        // The name waits for the user record — never the username first and the name a moment later.
        val state = f.merged().first { !it.isLoading && it.greeting.firstName.isNotEmpty() }
        assertEquals("Irving", state.greeting.firstName)
        assertEquals("IZ", state.greeting.initials)
        assertEquals("2026-10-26", state.greeting.businessDate)
        assertEquals(
            listOf(
                HomeQuickAction.COLLECT,
                HomeQuickAction.REPAYMENT,
                HomeQuickAction.NEW_CLIENT,
                HomeQuickAction.LOAN_APPLICATION,
                HomeQuickAction.OPEN_SAVINGS,
                // READ_REPORT + a readable report: Reports is one more permitted action (the ninth, so under More).
                HomeQuickAction.REPORTS,
            ),
            state.actions,
        )
        assertTrue(state.canCreate)
        assertNull(state.approvals, "no checker right, no Needs your approval")
        assertNull(state.branch, "no approve / activate / checker right, no Branch today")
    }

    @Test
    fun nextStopDueIsThatCentresOwnNotTheWholeDays() = runTest(dispatcher) {
        // The gap agreed on 8 Dec closed 9 Dec: the amount under Next stop is the meeting centre's collection sheet.
        val today = listOf(2026, 10, 26)
        val inr = Currency(code = "INR", displaySymbol = "₹")
        val loanDue = { due: Double -> LoanCollectionSheet(totalDue = due, currency = inr) }
        val sheet = CollectionSheetResponse(
            groups = listOf(
                GroupCollectionSheet(
                    clients = mutableListOf(
                        ClientCollectionSheet(clientId = 5, loans = arrayListOf(loanDue(1200.0))),
                        ClientCollectionSheet(clientId = 6, loans = arrayListOf(loanDue(800.0))),
                        ClientCollectionSheet(clientId = 7, loans = arrayListOf(loanDue(0.0))),
                    ),
                ),
            ),
        )
        val f = Fixture(
            officer,
            centers = FakeCenterRepository(
                centers = listOf(Center(id = 2, staffId = 1)),
                withMeeting = mapOf(2 to centre(2, "10:00", listOf(today)).apply { collectionMeetingCalendar.id = 41 }),
            ),
            sheets = FakeCollectionSheetRepository(ScreenState.Content(IndividualCollectionSheet()), mapOf(2 to sheet)),
        )
        val stop = f.merged()
            .first { ((it.nextStop as? ScreenState.Content)?.data as? NextStop.Meeting)?.clients != null }
            .nextStop.let { assertIs<NextStop.Meeting>((it as ScreenState.Content).data) }
        assertEquals(listOf(Money(2000.0, "INR", "₹")), stop.due)
        assertEquals(2, stop.clients)
        val (centreId, request) = f.sheets.productiveRequested.single()
        assertEquals(2, centreId)
        assertEquals(41, request.calendarId)
    }

    @Test
    fun nextStopCarriesTheCentresSavedPlace() = runTest(dispatcher) {
        val today = listOf(2026, 10, 26)
        val f = Fixture(
            officer,
            centers = FakeCenterRepository(
                centers = listOf(Center(id = 2, staffId = 1)),
                withMeeting = mapOf(2 to centre(2, "10:00", listOf(today))),
                locations = mapOf(2 to listOf(CentreLocation(latitude = 12.9, longitude = 77.6))),
            ),
        )
        val stop = f.merged()
            .first { ((it.nextStop as? ScreenState.Content)?.data as? NextStop.Meeting)?.place != null }
            .nextStop.let { (it as ScreenState.Content).data as NextStop.Meeting }
        assertEquals(GeoPoint(12.9, 77.6), stop.place)
    }

    @Test
    fun withoutASavedPlaceTheNextStopHasNone() = runTest(dispatcher) {
        val today = listOf(2026, 10, 26)
        val f = Fixture(
            officer,
            centers = FakeCenterRepository(
                centers = listOf(Center(id = 2, staffId = 1)),
                withMeeting = mapOf(2 to centre(2, "10:00", listOf(today))),
            ),
        )
        f.settled()
        assertNull(assertIs<NextStop.Meeting>(f.content { it.nextStop }).place)
    }

    @Test
    fun nextStopIsTodaysEarliestMeeting() = runTest(dispatcher) {
        val today = listOf(2026, 10, 26)
        val f = Fixture(
            officer,
            centers = FakeCenterRepository(
                centers = listOf(Center(id = 1, staffId = 1), Center(id = 2, staffId = 1)),
                withMeeting = mapOf(
                    1 to centre(1, "14:00", listOf(today)),
                    2 to centre(2, "10:00", listOf(today)),
                ),
            ),
        )
        f.settled()
        val stop = assertIs<NextStop.Meeting>(f.content { it.nextStop })
        assertEquals("Centre 2", stop.name)
        assertEquals("10:00", stop.time)
        assertEquals(2, f.merged().first { (it.nextStop as? ScreenState.Content)?.data is NextStop.Meeting }.greeting.meetingsToday)
    }

    @Test
    fun withNoMeetingTodayNextStopNamesTheNextMeetingDay() = runTest(dispatcher) {
        val f = Fixture(
            officer,
            centers = FakeCenterRepository(
                centers = listOf(Center(id = 1, staffId = 1)),
                withMeeting = mapOf(1 to centre(1, "10:00", listOf(listOf(2026, 10, 20), listOf(2026, 10, 29)))),
            ),
        )
        assertEquals(NextStop.NoMeetings("2026-10-29"), f.content { it.nextStop })
    }

    @Test
    fun overdueFollowUpsCountTheOfficersLoansInArrears() = runTest(dispatcher) {
        val f = Fixture(
            officer,
            dashboard = FakeDashboardRepository(
                user = DashboardUser(id = 32, staffId = 1),
                loansByStatus = mapOf(
                    100 to emptyList(),
                    300 to listOf(
                        loan(1, arrears = true, overdue = 200.0),
                        loan(2),
                        loan(3, arrears = true, overdue = 50.0),
                    ),
                ),
                clientsByStatus = mapOf("pending" to emptyList()),
            ),
        )
        val attention = f.content { it.attention }
        assertEquals(CountAmount(2, listOf(Money(250.0, "INR", "₹"))), attention.overdue)
        assertFalse(attention.allCaughtUp)
    }

    @Test
    fun nothingOverdueAndNothingDueIsAllCaughtUp() = runTest(dispatcher) {
        val f = Fixture(officer)
        val attention = f.content { it.attention }
        assertTrue(attention.allCaughtUp)
    }

    @Test
    fun documentsMissingCountsTheOfficersClientsWithoutAnIdentifier() = runTest(dispatcher) {
        val f = Fixture(
            officer + "READ_DOCUMENT",
            dashboard = FakeDashboardRepository(
                user = DashboardUser(id = 32, staffId = 1),
                missingKyc = listOf(DashboardClient(5, "Asha"), DashboardClient(6, "Kamla")),
            ),
        )
        val attention = f.merged().first { (it.attention as? ScreenState.Content)?.data?.missingKyc != null }
            .attention.let { (it as ScreenState.Content).data }
        assertEquals(2, attention.missingKyc)
        assertFalse(attention.allCaughtUp)
        assertTrue("missingKyc:1:1" in f.dashboard.requested)
    }

    @Test
    fun withoutReadDocumentThereIsNoDocumentsMissingRow() = runTest(dispatcher) {
        val f = Fixture(officer, dashboard = FakeDashboardRepository(missingKyc = listOf(DashboardClient(5, "Asha"))))
        val attention = f.content { it.attention }
        assertNull(attention.missingKyc)
        assertTrue(f.dashboard.requested.none { it.startsWith("missingKyc") })
    }

    @Test
    fun approvalsNameTheLoanTheClientAndTheSavingsTheyAreAbout() = runTest(dispatcher) {
        // The supervisor frame: "Business loan ₹30,000 / Lakshmi Devi · By Asha", "New client · Meena Kumari / KYC
        // verified · By Asha", "Savings · Sunita Devi". The queue carries the client and the loan id; the loan's
        // product and amount come from the submitted loans Home already reads.
        val tasks = listOf(
            CheckerTask(1, 1, "", "asha", "APPROVE", "LOAN", "7", clientName = "Lakshmi Devi", loanId = 7),
            CheckerTask(2, 2, "", "asha", "ACTIVATE", "CLIENT", "9", clientId = 9, clientName = "Meena Kumari"),
            CheckerTask(
                3, 3, "", "vikram", "APPROVE", "SAVINGSACCOUNT", "4",
                clientName = "Sunita Devi", savingsAccountNo = "000000026",
            ),
        )
        val f = Fixture(
            setOf(
                "READ_LOAN",
                "READ_CLIENT",
                "READ_CLIENTIDENTIFIER",
                "APPROVE_LOAN_CHECKER",
                "ACTIVATE_CLIENT_CHECKER",
            ),
            dashboard = FakeDashboardRepository(
                loansByStatus = mapOf(DashboardRepository.STATUS_SUBMITTED to listOf(loan(7)), 300 to emptyList()),
            ),
            inbox = FakeCheckerInboxRepository(tasks),
            clients = FakeClientRepository(
                identifiers = MutableStateFlow(ScreenState.Content(listOf(Identifier(id = 1, documentKey = "K1")))),
            ),
        )
        val top = f.merged()
            .first { s ->
                val top = (s.approvals as? ScreenState.Content)?.data?.top
                top != null && (top[0].subject as? ApprovalSubject.Loan)?.product != null &&
                    (top[1].subject as? ApprovalSubject.Client)?.kycVerified != null
            }
            .approvals.let { (it as ScreenState.Content).data.top }
        assertEquals(ApprovalSubject.Loan("Business loan", Money(30000.0, "INR", "₹"), "Lakshmi Devi"), top[0].subject)
        assertEquals(ApprovalSubject.Client("Meena Kumari", kycVerified = true), top[1].subject)
        assertEquals(ApprovalSubject.Savings("Sunita Devi", "000000026"), top[2].subject)
    }

    @Test
    fun eachSubmissionSaysHowManyDaysItHasWaited() = runTest(dispatcher) {
        // The business date is 2026-10-26 (Fixture); waiting is counted from the submitted day to it.
        val f = Fixture(
            officer,
            dashboard = FakeDashboardRepository(
                user = DashboardUser(id = 32, staffId = 1),
                loansByStatus = mapOf(
                    100 to listOf(loan(7).copy(submittedOnDate = listOf(2026, 10, 24))),
                    300 to emptyList(),
                ),
                clientsByStatus = mapOf(
                    "pending" to listOf(DashboardClient(9, "Meena Kumari", submittedOnDate = listOf(2026, 10, 26))),
                ),
            ),
        )
        val list = f.content { it.submissions }
        assertEquals(listOf(2, 0), list.map { it.waitedDays })
    }

    @Test
    fun aProductNameTheServerKeepsInCapitalsIsShownInNameCase() = runTest(dispatcher) {
        // Device-found 2026-12-10 (gateway): "CREDITO A LA PALABRA MX$50,0…" cut the amount on the second line.
        val f = Fixture(
            officer,
            dashboard = FakeDashboardRepository(
                user = DashboardUser(id = 32, staffId = 1),
                loansByStatus = mapOf(
                    100 to listOf(loan(7).copy(productName = "CREDITO A LA PALABRA")),
                    300 to emptyList(),
                ),
                clientsByStatus = mapOf("pending" to emptyList()),
            ),
        )
        val loan = f.content { it.submissions }.single() as Submission.Loan
        assertEquals("Credito A La Palabra", loan.product)
    }

    @Test
    fun waitingForApprovalListsOnlyWhatThisUserSubmittedAndPendingClients() = runTest(dispatcher) {
        val f = Fixture(
            officer,
            dashboard = FakeDashboardRepository(
                user = DashboardUser(id = 32, staffId = 1),
                loansByStatus = mapOf(100 to listOf(loan(7), loan(8, by = "someoneelse")), 300 to emptyList()),
                clientsByStatus = mapOf("pending" to listOf(DashboardClient(id = 9, displayName = "Meena Kumari"))),
            ),
        )
        val list = f.content { it.submissions }
        assertEquals(
            listOf(
                Submission.Loan(7, "Business loan", Money(30000.0, "INR", "₹"), "Lakshmi Devi"),
                Submission.Client(9, "Meena Kumari"),
            ),
            list,
        )
    }

    @Test
    fun aModuleWithoutItsPermissionIsAbsentAndNeverRequested() = runTest(dispatcher) {
        val f = Fixture(setOf("READ_CLIENT", "CREATE_CLIENT"))
        val state = f.settled()
        assertNull(state.nextStop)
        assertNull(state.attention)
        assertNull(state.reports)
        assertFalse(f.dashboard.requested.any { it.startsWith("loans:") })
        assertEquals(listOf(HomeQuickAction.NEW_CLIENT), state.actions)
    }

    @Test
    fun theSupervisorSeesTheFirstThreeApprovalsAndTheTotal() = runTest(dispatcher) {
        val tasks = (1..5).map { CheckerTask(it, it.toLong(), "", "asha", "CREATE", "LOAN", "$it") }
        val f = Fixture(officer + "APPROVE_LOAN_CHECKER", inbox = FakeCheckerInboxRepository(tasks))
        val approvals = f.content { it.approvals }
        assertEquals(listOf(1, 2, 3), approvals.top.map { it.auditId })
        assertEquals(5, approvals.total)
        assertEquals(5, f.merged().first { it.approvals is ScreenState.Content }.greeting.pendingApprovals)
    }

    @Test
    fun approvingAsksFirstThenApprovesThatEntry() = runTest(dispatcher) {
        val tasks = listOf(CheckerTask(4, 1, "", "asha", "CREATE", "LOAN", "4"))
        val f = Fixture(officer + "APPROVE_LOAN_CHECKER", inbox = FakeCheckerInboxRepository(tasks))
        f.merged().first { it.approvals is ScreenState.Content }
        val approval = Approval(4, "CREATE", "LOAN", "asha")
        f.vm.trySendAction(HomeAction.Approve(approval))
        advanceUntilIdle()
        assertEquals(approval, f.vm.stateFlow.value.confirming)
        f.vm.trySendAction(HomeAction.ConfirmApprove)
        advanceUntilIdle()
        assertNull(f.vm.stateFlow.value.confirming)
        assertEquals(listOf("approve" to 4), f.commands.decisions)
    }

    @Test
    fun theSyncIconFollowsWaitingFailedAndOffline() = runTest(dispatcher) {
        val drafts = Drafts(listOf(draft(1, SubmitOutboxStatus.PENDING), draft(2, SubmitOutboxStatus.PENDING)))
        val f = Fixture(officer, drafts = drafts)
        assertEquals(SyncIcon.Waiting, f.merged().first { it.sync.waiting == 2 }.sync.icon)
        f.network.online.value = false
        assertEquals(SyncIcon.Offline, f.merged().first { !it.sync.online }.sync.icon)
        drafts.rows.value = drafts.rows.value + draft(3, SubmitOutboxStatus.FAILED)
        assertEquals(SyncIcon.Failed, f.merged().first { it.sync.failed == 1 }.sync.icon)
    }

    @Test
    fun retrySyncRequeuesEveryFailedChange() = runTest(dispatcher) {
        val drafts = Drafts(listOf(draft(1, SubmitOutboxStatus.FAILED), draft(2, SubmitOutboxStatus.PENDING)))
        val f = Fixture(officer, drafts = drafts)
        f.vm.trySendAction(HomeAction.RetrySync)
        advanceUntilIdle()
        assertEquals(listOf(1L), drafts.retried)
    }

    @Test
    fun recentClientsAreTheFiveNewestClients() = runTest(dispatcher) {
        val recent = (1..7).map { RecentRecord(RecentKind.CLIENT, it.toLong(), "Client $it") } +
            RecentRecord(RecentKind.LOAN, 99, "Loan")
        val f = Fixture(officer, recent = recent)
        val state = f.merged().first { it.recent.isNotEmpty() }
        assertEquals((1L..5L).toList(), state.recent.map { it.id })
    }

    @Test
    fun readOnlyPermissionsGiveNoCreateAndNoActions() = runTest(dispatcher) {
        val f = Fixture(setOf("READ_CLIENT", "READ_REPORT", "READ_Active Loans"))
        val state = f.merged().first { it.ready }
        assertFalse(state.canCreate)
        assertEquals(listOf(HomeQuickAction.REPORTS), state.actions)
        assertTrue(state.readOnly)
        assertEquals(SearchHint.Reading, state.searchHint)
    }

    @Test
    fun searchIsOfferedOnlyWithAReadableRecordType() = runTest(dispatcher) {
        // D5 (search ui.yaml#permissions.none_readable): no readable type → no search, never an empty search screen.
        assertTrue(Fixture(setOf("READ_CLIENT")).vm.stateFlow.first { it.ready }.searchable)
        assertFalse(Fixture(setOf("READ_REPORT", "READ_Active Loans")).vm.stateFlow.first { it.ready }.searchable)
    }

    @Test
    fun branchTodayWithNoFigureIsNotShown() = runTest(dispatcher) {
        // Device-found 2026-12-09 (sandbox administrator): no loan book and nothing due drew an empty "— —" card.
        val f = Fixture(officer + "APPROVE_LOAN")
        val state = f.merged().first { it.branch != null && it.branch !is ScreenState.Loading }
        assertIs<ScreenState.Empty>(state.branch)
    }

    private val book = PortfolioBook("INR", "₹", 1000.0, 250.0, activeLoans = 4, clients = 3)

    private fun withBook(staffId: Long?, loans: List<DashboardLoan> = listOf(loan(1))) = FakeDashboardRepository(
        user = DashboardUser(id = 32, firstname = "IRVING", staffId = staffId),
        loansByStatus = mapOf(100 to emptyList(), 300 to loans),
        clientsByStatus = mapOf("pending" to emptyList()),
        portfolio = listOf(book),
    )

    @Test
    fun anOfficerWhoMayRunTheReportSeesTheirOwnBookInEachOfTheirCurrencies() = runTest(dispatcher) {
        val f = Fixture(officer + "READ_Active Loans - Summary", dashboard = withBook(staffId = 1))
        val portfolio = f.content { it.portfolio }
        // The report's totals, with PAR30 from their own loans: loan 1 is not late, so 0%.
        val expected = Portfolio(office = false, books = listOf(book.copy(atRisk30 = 0.0)), fromDevice = false)
        assertEquals(expected, portfolio)
        // Their staff id, and one run per currency their loans are in — the report names currencies by symbol only.
        assertTrue("portfolio:1:1:INR" in f.dashboard.requested)
    }

    @Test
    fun whoeverDecidesOnOthersWorkSeesTheOfficeBookNotTheirOwn() = runTest(dispatcher) {
        val f = Fixture(officer + "READ_Active Loans - Summary" + "APPROVE_LOAN", dashboard = withBook(staffId = 1))
        assertTrue(f.content { it.portfolio }.office)
        assertTrue("portfolio:1:null:INR" in f.dashboard.requested)
    }

    @Test
    fun withoutAStaffRecordTheBookIsTheOffices() = runTest(dispatcher) {
        val f = Fixture(officer + "READ_Active Loans - Summary", dashboard = withBook(staffId = null))
        assertTrue(f.content { it.portfolio }.office)
        assertTrue("portfolio:1:null:INR" in f.dashboard.requested)
    }

    @Test
    fun withoutTheReportTheBookIsWorkedOutFromTheDownloadedLoansAndNeverRequested() = runTest(dispatcher) {
        // Business date 2026-10-26: 45 days late counts its whole 1,000; 6 days late does not count yet.
        val lateLong = loan(1, overdue = 250.0).copy(overdueSinceDate = listOf(2026, 9, 11))
        val lateShort = loan(3, overdue = 250.0).copy(overdueSinceDate = listOf(2026, 10, 20))
        val theirs = loan(2).copy(loanOfficerId = 9, overdueSinceDate = listOf(2026, 1, 1))
        val f = Fixture(officer, dashboard = withBook(staffId = 1, loans = listOf(lateLong, lateShort, theirs)))
        val portfolio = f.content { it.portfolio }
        assertTrue(portfolio.fromDevice)
        assertFalse(portfolio.office)
        assertEquals(2, portfolio.activeLoans)
        assertEquals(50.0, portfolio.books.single().par30Percent!!, 0.001)
        assertTrue(f.dashboard.requested.none { it.startsWith("portfolio") })
    }

    @Test
    fun branchPar30CountsTheWholeBalanceOfLoansMoreThanThirtyDaysLateNotTheMissedAmount() = runTest(dispatcher) {
        // One of four equal loans is 45 days late with 250 missed: PAR30 is 25% (its whole 1,000 of 4,000), not 6.25%.
        val late = loan(1, overdue = 250.0).copy(overdueSinceDate = listOf(2026, 9, 11))
        val book = withBook(staffId = 1, loans = listOf(late) + (2L..4L).map { loan(it) })
        val f = Fixture(officer + "APPROVE_LOAN", dashboard = book)
        assertEquals(25.0, f.content { it.branch }.par30!!, 0.001)
    }

    @Test
    fun withNeitherTheReportNorLoansThereIsNoPortfolioCard() = runTest(dispatcher) {
        val f = Fixture(setOf("READ_CLIENT"))
        f.settled()
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(f.merged().first { it.ready }.portfolio)
        assertTrue(f.dashboard.requested.none { it.startsWith("portfolio") })
    }

    @Test
    fun eachRealGatewayRoleSeesExactlyWhatItsPermissionsAllow() = runTest(dispatcher) {
        // The mifos-bank-1 demo roles' real permission lists (GatewayRoles) against the Home spec's gates. Nobody on
        // that tenant holds READ_COLLECTIONSHEET, REPAYMENT_LOAN or DEPOSIT_SAVINGSACCOUNT, and nobody holds a
        // READ_<report> or REPORTING_SUPER_USER, so no role is offered Collect, Repayment, Deposit or any report.
        val creator = listOf(
            HomeQuickAction.NEW_CLIENT,
            HomeQuickAction.LOAN_APPLICATION,
            HomeQuickAction.ADD_NOTE,
            HomeQuickAction.UPLOAD_DOCUMENT,
        )
        val expected = mapOf(
            GatewayRoles.fieldofficer to creator,
            GatewayRoles.capturist to creator.toMutableList().apply { add(2, HomeQuickAction.OPEN_SAVINGS) },
            GatewayRoles.supervisor to listOf(HomeQuickAction.ACTIVATE_CLIENTS),
            GatewayRoles.controlofficer to listOf(HomeQuickAction.APPROVE_LOANS),
            GatewayRoles.treasurer to listOf(HomeQuickAction.DISBURSE),
        )
        expected.forEach { (perms, actions) ->
            val f = Fixture(perms)
            f.settled()
            dispatcher.scheduler.advanceUntilIdle()
            val home = f.merged().first { it.ready && it.attention is ScreenState.Content }
            assertEquals(actions, home.actions)
            assertEquals(actions.any { it in creator || it == HomeQuickAction.OPEN_SAVINGS }, home.canCreate)
            // READ_CALENDAR + READ_CENTER, READ_LOAN, READ_DOCUMENT + READ_CLIENT and a *_CHECKER right: every role.
            assertTrue(home.nextStop != null && home.attention != null && home.submissions != null)
            assertTrue((home.attention as ScreenState.Content).data.missingKyc != null)
            assertTrue(home.approvals != null && home.branch != null)
            assertNull(home.reports)
            // No role may run Active Loans - Summary, so every book comes from the loans on the device.
            assertTrue((home.portfolio as ScreenState.Content).data.fromDevice)
        }
    }
}
