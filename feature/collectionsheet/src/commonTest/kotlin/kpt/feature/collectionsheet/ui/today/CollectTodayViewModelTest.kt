/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(
    kpt.core.data.testing.ExperimentalDataTestingApi::class,
    kpt.core.base.store.screen.ExperimentalScreenDataStreamTestingApi::class,
)

package kpt.feature.collectionsheet.ui.today

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.screenDataStreamForTesting
import kpt.core.base.store.submit.SubmitOutbox
import kpt.core.base.store.submit.SubmitOutboxEntry
import kpt.core.data.office.OfficeRepository
import kpt.core.data.staff.StaffRepository
import kpt.core.data.testing.FakeAccessControl
import kpt.core.data.testing.FakeCenterRepository
import kpt.core.data.testing.FakeCollectionSheetCommandRepository
import kpt.core.data.testing.FakeCollectionSheetRepository
import kpt.core.data.testing.FakeDashboardRepository
import kpt.core.data.testing.FakeSessionRepository
import kpt.core.model.collectionsheet.ClientCollectionSheet
import kpt.core.model.collectionsheet.CollectionRunDraft
import kpt.core.model.collectionsheet.IndividualCollectionSheet
import kpt.core.model.collectionsheet.RunRepayment
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.objects.collectionsheets.LoanCollectionSheet
import kpt.core.model.objects.template.loan.Currency
import kpt.core.model.objects.users.User
import kpt.core.model.office.Office
import kpt.core.model.staff.Staff
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CollectTodayViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val sheet = IndividualCollectionSheet(
        clients = arrayListOf(
            ClientCollectionSheet(
                clientId = 5,
                clientName = "MARIA LOPEZ",
                loans = arrayListOf(
                    LoanCollectionSheet(loanId = 3, principalDue = 50.0, currency = Currency(code = "MXN")),
                ),
            ),
        ),
    )

    private val sheets = FakeCollectionSheetRepository(ScreenState.Content(sheet))

    private val commands = FakeCollectionSheetCommandRepository()

    private val offices = object : OfficeRepository {
        override fun officesStream(scope: CoroutineScope) = screenDataStreamForTesting(
            flowOf<ScreenState<List<Office>>>(
                ScreenState.Content(listOf(Office(id = 1, name = "Head Office"), Office(id = 2, name = "Rampur"))),
            ),
        )
    }

    private val staff = object : StaffRepository {
        override fun staffStream(officeId: Int, scope: CoroutineScope) = screenDataStreamForTesting(
            flowOf<ScreenState<List<Staff>>>(
                ScreenState.Content(
                    listOf(
                        Staff(id = officeId * 10, displayName = "Officer $officeId", isLoanOfficer = true),
                        Staff(id = officeId * 10 + 1, displayName = "Clerk $officeId", isLoanOfficer = false),
                    ),
                ),
            ),
        )
    }

    private fun dashboard(staffId: Long?) = FakeDashboardRepository(
        user = DashboardUser(id = 7, officeId = 1, staffId = staffId),
        businessDate = "2026-12-10",
    )

    private fun TestScope.vm(dashboard: FakeDashboardRepository): CollectTodayViewModel {
        val vm = CollectTodayViewModel(
            sessionRepository = FakeSessionRepository(User(userId = 7, officeId = 1)),
            dashboardRepository = dashboard,
            sheets = sheets,
            centers = FakeCenterRepository(),
            accessControl = FakeAccessControl("READ_COLLECTIONSHEET"),
            outbox = NoOutbox,
            offices = offices,
            staff = staff,
            commands = commands,
        )
        advanceUntilIdle()
        return vm
    }

    @Test
    fun aUserWithoutAStaffRecordCollectsForTheirOffice() = runTest(dispatcher) {
        // Regression: a null staff id was dropped as "not known yet", so the list waited forever.
        val vm = vm(dashboard(staffId = null))
        val s = vm.stateFlow.value
        assertEquals(CollectScope(1, null, "2026-12-10"), s.scope)
        assertNull(sheets.requested.single().staffId)
        val today = assertIs<ScreenState.Content<TodayView>>(s.today).data
        assertEquals(listOf("Maria Lopez"), today.people.map { it.name })
    }

    @Test
    fun anOfficerCollectsTheirOwnBook() = runTest(dispatcher) {
        val vm = vm(dashboard(staffId = 4))
        assertEquals(CollectScope(1, 4, "2026-12-10"), vm.stateFlow.value.scope)
    }

    @Test
    fun aFailedUserReadStillShowsTheOffice() = runTest(dispatcher) {
        val dashboard = FakeDashboardRepository(businessDate = "2026-12-10")
        dashboard.user.value = ScreenState.Error(IllegalStateException("403"))
        val vm = vm(dashboard)
        assertEquals(CollectScope(1, null, "2026-12-10"), vm.stateFlow.value.scope)
    }

    @Test
    fun anOfficeWideUserPicksAnotherOfficeOfficerAndDay() = runTest(dispatcher) {
        val vm = vm(dashboard(staffId = null))
        vm.trySendAction(CollectTodayAction.OpenScope)
        advanceUntilIdle()
        val editor = assertNotNull(vm.stateFlow.value.scopeEditor)
        assertEquals(listOf("Head Office", "Rampur"), editor.offices.map { it.name })
        assertEquals(listOf("Officer 1"), editor.officers.map { it.name }, "loan officers only")

        vm.trySendAction(CollectTodayAction.ScopeOffice(2))
        advanceUntilIdle()
        vm.trySendAction(CollectTodayAction.ScopeOfficer(20))
        vm.trySendAction(CollectTodayAction.ScopeDay(-1))
        vm.trySendAction(CollectTodayAction.ApplyScope)
        advanceUntilIdle()

        assertEquals(CollectScope(2, 20, "2026-12-09"), vm.stateFlow.value.scope)
        assertNull(vm.stateFlow.value.scopeEditor)
        assertEquals(20, sheets.requested.last().staffId)
    }

    @Test
    fun aDayPickedFromTheCalendarIsTheScopeDay() = runTest(dispatcher) {
        val vm = vm(dashboard(staffId = null))
        vm.trySendAction(CollectTodayAction.OpenScope)
        advanceUntilIdle()
        vm.trySendAction(CollectTodayAction.ScopeDate("2026-11-23"))
        vm.trySendAction(CollectTodayAction.ApplyScope)
        advanceUntilIdle()

        assertEquals("2026-11-23", vm.stateFlow.value.scope?.date)
    }

    @Test
    fun whoWasVisitedTodayIsCollectedPartlyOrNotPaidAndCounts() = runTest(dispatcher) {
        commands.visits.value = mapOf(
            "2026-12-10" to listOf(
                // Maria paid 20 of her 50: the server's sheet still lists the loan.
                RunRepayment(loanId = 3, clientId = 5, amount = 20.0, due = 50.0, currencyCode = "MXN"),
                // Lakshmi paid everything: the sheet no longer lists her, the day's record does.
                RunRepayment(
                    loanId = 8,
                    clientId = 9,
                    amount = 4500.0,
                    due = 4500.0,
                    currencyCode = "MXN",
                    clientName = "LAKSHMI DEVI",
                ),
            ),
        )
        val vm = vm(dashboard(staffId = 4))
        val view = assertIs<ScreenState.Content<TodayView>>(vm.stateFlow.value.today).data

        val maria = view.people.single { it.clientId == 5 }
        assertEquals(Visit.PARTLY, maria.visit)
        assertEquals(listOf(Amount(20.0, "MXN")), maria.collected)
        val lakshmi = view.people.single { it.clientId == 9 }
        assertEquals("Lakshmi Devi", lakshmi.name)
        assertEquals(Visit.COLLECTED, lakshmi.visit)
        assertEquals(listOf(Amount(4500.0, "MXN")), lakshmi.due)
        assertEquals(2, view.visited)

        vm.trySendAction(CollectTodayAction.Filter(TodayFilter.PARTLY))
        advanceUntilIdle()
        assertEquals(listOf(5), vm.stateFlow.value.visiblePeople(view).map { it.clientId })
        vm.trySendAction(CollectTodayAction.Filter(TodayFilter.NOT_YET))
        advanceUntilIdle()
        assertTrue(vm.stateFlow.value.visiblePeople(view).isEmpty())
    }

    @Test
    fun aNotPaidVisitCountsButCollectsNothing() = runTest(dispatcher) {
        commands.visits.value = mapOf(
            "2026-12-10" to listOf(
                RunRepayment(loanId = 3, clientId = 5, amount = 0.0, due = 50.0, currencyCode = "MXN"),
            ),
        )
        val view = assertIs<ScreenState.Content<TodayView>>(vm(dashboard(staffId = 4)).stateFlow.value.today).data

        assertEquals(Visit.NOT_PAID, view.people.single().visit)
        assertEquals(1, view.visited)
        assertEquals(1, view.total)
    }

    @Test
    fun anOfficerWithAStaffRecordGetsNoPicker() = runTest(dispatcher) {
        val vm = vm(dashboard(staffId = 4))
        vm.trySendAction(CollectTodayAction.OpenScope)
        advanceUntilIdle()
        assertNull(vm.stateFlow.value.scopeEditor)
    }
}

/** No runs kept on the phone. */
private object NoOutbox : SubmitOutbox<CollectionRunDraft> {
    override suspend fun save(formKey: String, payload: CollectionRunDraft) = 0L
    override suspend fun saveByUniqueKey(formKey: String, uniqueKey: String, payload: CollectionRunDraft) = 0L
    override suspend fun getPending(formKey: String) = null
    override suspend fun getPendingByUniqueKey(formKey: String, uniqueKey: String) = null
    override fun observePending(formKey: String) = emptyFlow<Nothing?>()
    override fun observePendingByUniqueKey(formKey: String, uniqueKey: String) = emptyFlow<Nothing?>()
    override fun observeAllByFormKey(formKey: String) = flowOf(emptyList<SubmitOutboxEntry<CollectionRunDraft>>())
    override suspend fun getAllPending() = emptyList<SubmitOutboxEntry<CollectionRunDraft>>()
    override suspend fun markRetrying(id: Long) = Unit
    override suspend fun markSubmitted(id: Long) = Unit
    override suspend fun markFailed(id: Long, error: String?) = Unit
    override suspend fun deleteByFormKey(formKey: String) = Unit
    override suspend fun deleteByUniqueKey(formKey: String, uniqueKey: String) = Unit
    override suspend fun deleteAll() = Unit
}
