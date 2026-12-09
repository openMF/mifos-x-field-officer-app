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
import kpt.core.data.testing.FakeAccessControl
import kpt.core.data.testing.FakeCenterRepository
import kpt.core.data.testing.FakeCheckerInboxCommandRepository
import kpt.core.data.testing.FakeCheckerInboxRepository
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
import kpt.core.model.collectionsheet.IndividualCollectionSheet
import kpt.core.model.dashboard.DashboardClient
import kpt.core.model.dashboard.DashboardLoan
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.objects.checkerinboxtask.CheckerTask
import kpt.core.model.objects.collectionsheets.CollectionMeetingCalendar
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
            collectionSheetRepository = FakeCollectionSheetRepository(ScreenState.Content(IndividualCollectionSheet())),
            centerRepository = centers,
            reportRepository = reports,
            draftInventory = drafts,
            offlineSyncRepository = FakeOfflineSyncRepository(),
            networkMonitor = network,
            serverConfigRepository = FakeServerConfigRepository(),
            recentRecordsRepository = FakeRecentRecordsRepository(recent),
            accessControl = FakeAccessControl(*permissions.toTypedArray()),
        )
    }

    private suspend fun Fixture.settled(): HomeState = vm.stateFlow.first { !it.isLoading }

    /** Waits for one module's content. */
    private suspend fun <T> Fixture.content(module: (HomeState) -> ScreenState<T>?): T =
        (vm.stateFlow.first { module(it) is ScreenState.Content }.let(module) as ScreenState.Content).data

    @Test
    fun modulesFollowPermissionsNotARoleSomeoneWithBothSeesBoth() = runTest(dispatcher) {
        // Collection rights AND a checker right: both the field work and the approvals, no role picked.
        val tasks = listOf(CheckerTask(1, 1, "", "asha", "CREATE", "LOAN", "1"))
        val f = Fixture(officer + "APPROVE_LOAN_CHECKER" + "APPROVE_LOAN", inbox = FakeCheckerInboxRepository(tasks))
        val state = f.vm.stateFlow.first { it.approvals is ScreenState.Content && it.attention is ScreenState.Content }
        assertTrue(HomeQuickAction.COLLECT in state.actions)
        assertTrue(HomeQuickAction.APPROVE_LOANS in state.actions)
        assertTrue(state.canCreate)
    }

    @Test
    fun theFieldOfficerIsGreetedByFirstNameWithTheirActionsInOrder() = runTest(dispatcher) {
        val f = Fixture(officer)
        // The name waits for the user record — never the username first and the name a moment later.
        val state = f.vm.stateFlow.first { !it.isLoading && it.greeting.firstName.isNotEmpty() }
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
        assertEquals(2, f.vm.stateFlow.value.greeting.meetingsToday)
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
        assertEquals(5, f.vm.stateFlow.value.greeting.pendingApprovals)
    }

    @Test
    fun approvingAsksFirstThenApprovesThatEntry() = runTest(dispatcher) {
        val tasks = listOf(CheckerTask(4, 1, "", "asha", "CREATE", "LOAN", "4"))
        val f = Fixture(officer + "APPROVE_LOAN_CHECKER", inbox = FakeCheckerInboxRepository(tasks))
        f.vm.stateFlow.first { it.approvals is ScreenState.Content }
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
        assertEquals(SyncIcon.Waiting, f.vm.stateFlow.first { it.sync.waiting == 2 }.sync.icon)
        f.network.online.value = false
        assertEquals(SyncIcon.Offline, f.vm.stateFlow.first { !it.sync.online }.sync.icon)
        drafts.rows.value = drafts.rows.value + draft(3, SubmitOutboxStatus.FAILED)
        assertEquals(SyncIcon.Failed, f.vm.stateFlow.first { it.sync.failed == 1 }.sync.icon)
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
        val state = f.vm.stateFlow.first { it.recent.isNotEmpty() }
        assertEquals((1L..5L).toList(), state.recent.map { it.id })
    }

    @Test
    fun readOnlyPermissionsGiveNoCreateAndNoActions() = runTest(dispatcher) {
        val f = Fixture(setOf("READ_CLIENT", "READ_REPORT", "READ_Active Loans"))
        val state = f.vm.stateFlow.first { it.ready }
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
        val state = f.vm.stateFlow.first { it.branch != null && it.branch !is ScreenState.Loading }
        assertIs<ScreenState.Empty>(state.branch)
    }
}
