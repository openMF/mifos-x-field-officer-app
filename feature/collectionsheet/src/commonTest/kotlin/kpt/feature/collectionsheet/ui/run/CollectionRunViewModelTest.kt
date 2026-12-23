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

package kpt.feature.collectionsheet.ui.run

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.submit.SubmitOutbox
import kpt.core.base.store.submit.SubmitOutboxEntry
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.data.collectionsheet.CollectionRunException
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.testing.FakeAccessControl
import kpt.core.data.testing.FakeCollectionSheetCommandRepository
import kpt.core.data.testing.FakeCollectionSheetRepository
import kpt.core.data.testing.FakeDashboardRepository
import kpt.core.model.collectionsheet.ClientCollectionSheet
import kpt.core.model.collectionsheet.CollectionRunDraft
import kpt.core.model.collectionsheet.IndividualCollectionSheet
import kpt.core.model.collectionsheet.RunKind
import kpt.core.model.dashboard.DashboardLoan
import kpt.core.model.objects.account.loan.PaymentTypeOptions
import kpt.core.model.objects.collectionsheets.LoanCollectionSheet
import kpt.core.model.objects.template.loan.Currency
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionRunViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun loan(id: Int, due: Double, code: String = "MXN") = LoanCollectionSheet(
        loanId = id,
        principalDue = due,
        currency = Currency(code = code),
        productShortName = "GL",
    )

    private val sheet = IndividualCollectionSheet(
        clients = arrayListOf(
            ClientCollectionSheet(
                clientId = 5,
                clientName = "LAKSHMI DEVI",
                loans = arrayListOf(loan(3, 500.0), loan(4, 20.0, "USD")),
            ),
            ClientCollectionSheet(clientId = 7, clientName = "Ravi Kumar", loans = arrayListOf(loan(9, 300.0))),
            ClientCollectionSheet(clientId = 8, clientName = "Paid Up", loans = arrayListOf(loan(10, 0.0))),
        ),
        // The server lists a transfer first; cash is known by its name.
        paymentTypeOptions = arrayListOf(
            PaymentTypeOptions(2, "Transferencia Electrònica"),
            PaymentTypeOptions(1, "Efectivo"),
        ),
    )

    private val outbox = MemoryOutbox()
    private val commands = FakeCollectionSheetCommandRepository()

    // Loan 3 is 45 days late on 2026-12-10 (overdue since 2026-10-26); its currency takes amounts in steps of 10.
    private val dashboard = FakeDashboardRepository(
        loansByStatus = mapOf(
            DashboardRepository.STATUS_ACTIVE to listOf(
                DashboardLoan(
                    id = 3,
                    accountNo = "000000003",
                    clientName = "Lakshmi Devi",
                    loanOfficerId = null,
                    submittedByUsername = null,
                    inArrears = true,
                    principalOutstanding = 500.0,
                    principalOverdue = 500.0,
                    totalOutstanding = 500.0,
                    totalOverdue = 500.0,
                    currencyCode = "MXN",
                    currencySymbol = "$",
                    overdueSinceDate = listOf(2026, 10, 26),
                    currencyMultiple = 10,
                ),
            ),
        ),
    )

    private fun TestScope.vm(
        access: FakeAccessControl = FakeAccessControl("SAVE_COLLECTIONSHEET"),
    ): CollectionRunViewModel {
        val vm = CollectionRunViewModel(
            args = RunArgs(RunRequest(RunKind.INDIVIDUAL, null, null, 1, null, "2026-12-10", "")),
            sheets = FakeCollectionSheetRepository(ScreenState.Content(sheet)),
            commands = commands,
            outbox = outbox,
            accessControl = access,
            dashboard = dashboard,
        )
        advanceUntilIdle()
        return vm
    }

    @Test
    fun rowsArePeopleAndEveryoneStartsBlank() = runTest(dispatcher) {
        val s = vm().stateFlow.value
        assertEquals(listOf("Lakshmi Devi", "Ravi Kumar"), s.people.map { it.name })
        assertEquals(2, s.people.first().loans.size)
        assertTrue(s.marks.isEmpty())
        assertTrue(s.collected.isEmpty())
    }

    @Test
    fun aPersonShowsTheirLongestOverdueWhenTheUserMayReadLoans() = runTest(dispatcher) {
        val vm = vm(access = FakeAccessControl("SAVE_COLLECTIONSHEET", "READ_LOAN"))
        assertEquals(45, vm.stateFlow.value.people.first { it.clientId == 5 }.daysLate)
        assertNull(vm.stateFlow.value.people.first { it.clientId == 7 }.daysLate)
    }

    @Test
    fun totalsStayPerCurrency() = runTest(dispatcher) {
        val vm = vm()
        vm.trySendAction(CollectionRunAction.Mark(5, Mark.Paid))
        vm.trySendAction(CollectionRunAction.Mark(7, Mark.Paid))
        advanceUntilIdle()
        val totals = vm.stateFlow.value.collected.associate { it.code to it.value }
        assertEquals(mapOf("MXN" to 800.0, "USD" to 20.0), totals)
        assertEquals(2, vm.stateFlow.value.collectedCount)
    }

    @Test
    fun anAmountThatDoesNotParseIsAnErrorNeverZero() = runTest(dispatcher) {
        val vm = vm()
        vm.trySendAction(CollectionRunAction.OpenPart(5))
        vm.trySendAction(CollectionRunAction.EditPart { it.copy(amounts = it.amounts + (3 to "12a")) })
        vm.trySendAction(CollectionRunAction.SavePart)
        advanceUntilIdle()
        assertEquals(setOf(3), vm.stateFlow.value.part?.errors)
        assertNull(vm.stateFlow.value.marks[5])
    }

    @Test
    fun aPartPaymentAboveTheDueIsRefused() = runTest(dispatcher) {
        val vm = vm()
        vm.trySendAction(CollectionRunAction.OpenPart(7))
        vm.trySendAction(CollectionRunAction.EditPart { it.copy(amounts = it.amounts + (9 to "301")) })
        vm.trySendAction(CollectionRunAction.SavePart)
        advanceUntilIdle()
        assertEquals(setOf(9), vm.stateFlow.value.part?.errors)
    }

    @Test
    fun aPartPaymentOffTheCurrencyStepIsRefusedNotRoundedDown() = runTest(dispatcher) {
        // The server rounds a repayment down to the currency's step: MX$3 on a step-10 loan posted as MX$0 (device,
        // 2026-12-10). The officer is told instead, and nothing is marked. The step comes from the loan accounts.
        val vm = vm(access = FakeAccessControl("SAVE_COLLECTIONSHEET", "READ_LOAN"))
        advanceUntilIdle()
        vm.trySendAction(CollectionRunAction.OpenPart(5))
        vm.trySendAction(CollectionRunAction.EditPart { it.copy(amounts = it.amounts + (3 to "205")) })
        vm.trySendAction(CollectionRunAction.SavePart)
        advanceUntilIdle()
        val part = vm.stateFlow.value.part
        assertEquals(setOf(3), part?.errors)
        assertEquals(mapOf(3 to 10), part?.offStep)
        assertNull(vm.stateFlow.value.marks[5])

        vm.trySendAction(CollectionRunAction.EditPart { it.copy(amounts = it.amounts + (3 to "210")) })
        vm.trySendAction(CollectionRunAction.SavePart)
        advanceUntilIdle()
        assertNull(vm.stateFlow.value.part)
    }

    @Test
    fun wholeStepsAreRecognisedToTheCent() {
        assertTrue(210.0.isWholeStepsOf(10))
        assertTrue(209.999.isWholeStepsOf(10))
        assertFalse(205.0.isWholeStepsOf(10))
        assertFalse(3.0.isWholeStepsOf(10))
    }

    @Test
    fun aPartPaymentPostsOnlyWhatWasEntered() = runTest(dispatcher) {
        val vm = vm()
        vm.trySendAction(CollectionRunAction.OpenPart(5))
        vm.trySendAction(CollectionRunAction.EditPart { it.copy(amounts = it.amounts + (3 to "200")) })
        vm.trySendAction(CollectionRunAction.SavePart)
        vm.trySendAction(CollectionRunAction.Save)
        advanceUntilIdle()
        val sent = commands.runs.single().repayments
        assertEquals(listOf(3 to 200.0), sent.map { it.loanId to it.amount })
    }

    @Test
    fun markAllPaidAsksFirstAndSkipsPeopleAlreadyMarked() = runTest(dispatcher) {
        val vm = vm()
        vm.trySendAction(CollectionRunAction.Mark(7, Mark.NotPaid))
        vm.trySendAction(CollectionRunAction.AskMarkAll)
        advanceUntilIdle()
        assertTrue(vm.stateFlow.value.confirmMarkAll)
        vm.trySendAction(CollectionRunAction.MarkAll)
        advanceUntilIdle()
        assertEquals(mapOf(5 to Mark.Paid, 7 to Mark.NotPaid), vm.stateFlow.value.marks)
    }

    @Test
    fun saveSendsAtOnceAndKeepsNothingWhenOnline() = runTest(dispatcher) {
        val vm = vm()
        vm.trySendAction(CollectionRunAction.Mark(5, Mark.Paid))
        vm.trySendAction(CollectionRunAction.Save)
        advanceUntilIdle()
        assertEquals(1, commands.runs.size)
        assertTrue(vm.stateFlow.value.outcome is RunOutcome.Sent)
        assertTrue(outbox.entries.value.isEmpty())
    }

    @Test
    fun aNetworkFailureKeepsTheRunOnThePhone() = runTest(dispatcher) {
        commands.runOutcome = { throw CollectionRunException.Offline("no connection") }
        val vm = vm()
        vm.trySendAction(CollectionRunAction.Mark(5, Mark.Paid))
        vm.trySendAction(CollectionRunAction.Save)
        advanceUntilIdle()
        assertEquals(1, commands.runs.size, "the server is tried first")
        assertEquals(RunOutcome.SavedOnPhone, vm.stateFlow.value.outcome)
        val kept = outbox.entries.value.single()
        assertEquals(SubmitOutboxStatus.PENDING, kept.status)
        assertEquals("Individual clients · 2026-12-10 · ${kept.payload.idempotencyKey}", kept.uniqueKey)
        assertEquals(listOf(3, 4), kept.payload.repayments.map { it.loanId })
    }

    @Test
    fun twoOfflineRunsOnTheSameDayKeepDistinctOutboxEntries() = runTest(dispatcher) {
        commands.runOutcome = { throw CollectionRunException.Offline("no connection") }
        val firstRun = vm()
        firstRun.trySendAction(CollectionRunAction.Mark(5, Mark.Paid))
        firstRun.trySendAction(CollectionRunAction.Save)
        advanceUntilIdle()

        val secondRun = vm()
        secondRun.trySendAction(CollectionRunAction.Mark(7, Mark.Paid))
        secondRun.trySendAction(CollectionRunAction.Save)
        advanceUntilIdle()

        val kept = outbox.entries.value
        assertEquals(2, kept.size, "a second offline run on the same day must not overwrite the first")
        assertTrue(kept.all { it.status == SubmitOutboxStatus.PENDING })
        assertEquals(2, kept.map { it.uniqueKey }.toSet().size)
        assertEquals(
            setOf(listOf(3, 4), listOf(9)),
            kept.map { entry -> entry.payload.repayments.map { it.loanId } }.toSet(),
        )
    }

    @Test
    fun aServerRejectionIsShownAndNothingIsKept() = runTest(dispatcher) {
        commands.runOutcome = { throw CollectionRunException.Rejected(IllegalStateException("Loan 3 is closed")) }
        val vm = vm()
        vm.trySendAction(CollectionRunAction.Mark(5, Mark.Paid))
        vm.trySendAction(CollectionRunAction.Save)
        advanceUntilIdle()
        assertEquals("Loan 3 is closed", vm.stateFlow.value.rejection)
        assertNull(vm.stateFlow.value.outcome)
        assertTrue(outbox.entries.value.isEmpty())
    }

    @Test
    fun paidInFullAndAnUntouchedPartAreCash() = runTest(dispatcher) {
        val vm = vm()
        assertEquals(listOf(1, 2), (vm.stateFlow.value.sheet as ScreenState.Content).data.paymentTypes.map { it.id })
        vm.trySendAction(CollectionRunAction.Mark(5, Mark.Paid))
        vm.trySendAction(CollectionRunAction.OpenPart(7))
        vm.trySendAction(CollectionRunAction.EditPart { it.copy(amounts = it.amounts + (9 to "100")) })
        vm.trySendAction(CollectionRunAction.SavePart)
        vm.trySendAction(CollectionRunAction.Save)
        advanceUntilIdle()
        assertEquals(setOf(1), commands.runs.single().repayments.map { it.paymentTypeId }.toSet())
    }

    @Test
    fun aNonCashPartCarriesItsPaymentDetails() = runTest(dispatcher) {
        val vm = vm()
        vm.trySendAction(CollectionRunAction.OpenPart(7))
        vm.trySendAction(
            CollectionRunAction.EditPart {
                it.copy(
                    amounts = it.amounts + (9 to "100"),
                    paymentTypeId = 2,
                    details = PaymentDetails(checkNumber = "000123", bankNumber = " "),
                )
            },
        )
        vm.trySendAction(CollectionRunAction.SavePart)
        vm.trySendAction(CollectionRunAction.Save)
        advanceUntilIdle()
        val sent = commands.runs.single().repayments.single()
        assertEquals(2, sent.paymentTypeId)
        assertEquals("000123", sent.checkNumber)
        assertNull(sent.bankNumber, "a blank detail is not sent")
    }

    @Test
    fun withoutTheSavePermissionNothingIsSent() = runTest(dispatcher) {
        val vm = vm(access = FakeAccessControl("READ_COLLECTIONSHEET"))
        vm.trySendAction(CollectionRunAction.Mark(5, Mark.Paid))
        vm.trySendAction(CollectionRunAction.Save)
        advanceUntilIdle()
        assertTrue(commands.runs.isEmpty())
    }
}

/** An in-memory outbox: enough of [SubmitOutbox] for the draft handler. */
private class MemoryOutbox : SubmitOutbox<CollectionRunDraft> {
    val entries = MutableStateFlow<List<SubmitOutboxEntry<CollectionRunDraft>>>(emptyList())
    private var next = 1L

    private fun put(formKey: String, uniqueKey: String?, payload: CollectionRunDraft): Long {
        val existing = entries.value.firstOrNull { it.formKey == formKey && it.uniqueKey == uniqueKey }
        if (existing != null) {
            entries.value = entries.value.map { if (it.id == existing.id) it.copy(payload = payload) else it }
            return existing.id
        }
        val id = next++
        entries.value += SubmitOutboxEntry(id, formKey, payload, SubmitOutboxStatus.PENDING, 0L, uniqueKey)
        return id
    }

    override suspend fun save(formKey: String, payload: CollectionRunDraft) = put(formKey, null, payload)
    override suspend fun saveByUniqueKey(formKey: String, uniqueKey: String, payload: CollectionRunDraft) =
        put(formKey, uniqueKey, payload)
    override suspend fun getPending(formKey: String) = entries.value.firstOrNull { it.formKey == formKey }
    override suspend fun getPendingByUniqueKey(formKey: String, uniqueKey: String) =
        entries.value.firstOrNull { it.formKey == formKey && it.uniqueKey == uniqueKey }
    override fun observePending(formKey: String): Flow<SubmitOutboxEntry<CollectionRunDraft>?> =
        entries.map { l -> l.firstOrNull { it.formKey == formKey } }
    override fun observePendingByUniqueKey(formKey: String, uniqueKey: String) =
        entries.map { l -> l.firstOrNull { it.formKey == formKey && it.uniqueKey == uniqueKey } }
    override fun observeAllByFormKey(formKey: String) = entries.map { l -> l.filter { it.formKey == formKey } }
    override suspend fun getAllPending() = entries.value
    override suspend fun markRetrying(id: Long) = Unit
    override suspend fun markSubmitted(id: Long) {
        entries.value = entries.value.filterNot { it.id == id }
    }
    override suspend fun markFailed(id: Long, error: String?) = Unit
    override suspend fun deleteByFormKey(formKey: String) {
        entries.value = entries.value.filterNot { it.formKey == formKey }
    }
    override suspend fun deleteByUniqueKey(formKey: String, uniqueKey: String) {
        entries.value = entries.value.filterNot { it.formKey == formKey && it.uniqueKey == uniqueKey }
    }
    override suspend fun deleteAll() {
        entries.value = emptyList()
    }
}
