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

package kpt.feature.loan.reage

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.testing.FakeLoanCommandRepository
import kpt.core.data.testing.FakeLoanRepository
import kpt.core.data.testing.fineractRejection
import kpt.core.model.objects.account.loan.Currency
import kpt.core.model.objects.account.loan.RepaymentSchedule
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanTimeline
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.account.loan.loanWithAssociations.SavingAccountCurrency
import kpt.core.model.objects.account.loan.reage.LoanReAgeTemplate
import kpt.core.model.objects.account.loan.reage.ReAgeInterestHandlingOption
import kpt.core.model.objects.account.loan.reage.ReAgeReasonOption
import kpt.core.model.utils.ApiDateFormatter
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoanReAgeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val defaultInterest = ReAgeInterestHandlingOption(id = "DEFAULT", value = "Default")
    private val waiveInterest = ReAgeInterestHandlingOption(id = "WAIVE_INTEREST", value = "Waive Interest")
    private val hardshipReason = ReAgeReasonOption(id = 4, name = "Hardship")

    private val sampleTemplate = LoanReAgeTemplate(
        currency = Currency(code = "USD", decimalPlaces = 2),
        date = listOf(2026, 2, 16),
        calculatedStartDate = listOf(2026, 3, 16),
        periodFrequencyOptions = listOf("DAYS", "WEEKS", "MONTHS", "YEARS"),
        reAgeInterestHandlingOptions = listOf(defaultInterest, waiveInterest),
        reAgeReasonOptions = listOf(hardshipReason),
    )

    private val sampleLoan = LoanWithAssociations(
        id = 7,
        currency = SavingAccountCurrency(code = "USD", decimalPlaces = 2),
        timeline = LoanTimeline(actualDisbursementDate = listOf(2026, 1, 10)),
    )

    private fun viewModel(
        commands: FakeLoanCommandRepository = FakeLoanCommandRepository(),
        templateState: ScreenState<LoanReAgeTemplate> = ScreenState.Content(sampleTemplate),
        loanState: ScreenState<LoanWithAssociations> = ScreenState.Content(sampleLoan),
        loanId: Int = 7,
    ) = LoanReAgeViewModel(
        repository = FakeLoanRepository(
            loan = MutableStateFlow(loanState),
            reAgeTemplate = MutableStateFlow(templateState),
        ),
        commands = commands,
        savedStateHandle = SavedStateHandle(mapOf("loanId" to loanId)),
    )

    @Test
    fun templateDefaultsPrefillStartDateInterestHandlingAndCurrency() = runTest(dispatcher) {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        val state = vm.stateFlow.value
        val expectedMillis = LocalDate(2026, 3, 16).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        assertEquals(expectedMillis, state.startDateMillis)
        assertEquals(defaultInterest, state.interestHandling)
        assertEquals("USD", state.currencyCode)
        assertEquals(2, state.decimalPlaces)
        assertNull(state.frequencyType)
        assertFalse(state.isFormValid)
    }

    @Test
    fun mandatoryFieldsGatePreviewAndSubmitValidity() = runTest(dispatcher) {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        assertFalse(vm.stateFlow.value.isPreviewValid)
        assertFalse(vm.stateFlow.value.isFormValid)

        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyTypeSelected("MONTHS"))
        testScheduler.advanceUntilIdle()
        assertTrue(vm.stateFlow.value.isPreviewValid)
        assertTrue(vm.stateFlow.value.isFormValid)

        vm.actionChannel.trySend(LoanReAgeAction.OnInstallmentsChanged("0"))
        testScheduler.advanceUntilIdle()
        assertFalse(vm.stateFlow.value.isPreviewValid)
        assertFalse(vm.stateFlow.value.isFormValid)
        assertTrue(ReAgeField.NUMBER_OF_INSTALLMENTS in vm.stateFlow.value.errors)

        vm.actionChannel.trySend(LoanReAgeAction.OnInstallmentsChanged("6"))
        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyNumberChanged("abc"))
        testScheduler.advanceUntilIdle()
        assertFalse(vm.stateFlow.value.isFormValid)
        assertTrue(ReAgeField.FREQUENCY_NUMBER in vm.stateFlow.value.errors)
    }

    @Test
    fun startDateBeforeDisbursementIsRejected() = runTest(dispatcher) {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyTypeSelected("MONTHS"))
        val beforeDisbursement = LocalDate(2026, 1, 5).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        vm.actionChannel.trySend(LoanReAgeAction.OnStartDateChanged(beforeDisbursement))
        testScheduler.advanceUntilIdle()

        val state = vm.stateFlow.value
        assertFalse(state.isFormValid)
        assertFalse(state.isPreviewValid)
        assertEquals(StartDateError.BEFORE_DISBURSEMENT, state.startDateError)
        assertTrue(ReAgeField.START_DATE in state.errors)
    }

    @Test
    fun transactionAmountIsRequiredOnlyWhenToggleIsEnabled() = runTest(dispatcher) {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyTypeSelected("MONTHS"))
        testScheduler.advanceUntilIdle()
        assertTrue(vm.stateFlow.value.isFormValid)

        vm.actionChannel.trySend(LoanReAgeAction.OnTransactionAmountToggled(true))
        testScheduler.advanceUntilIdle()
        assertFalse(vm.stateFlow.value.isFormValid)

        vm.actionChannel.trySend(LoanReAgeAction.OnTransactionAmountChanged("0"))
        testScheduler.advanceUntilIdle()
        assertFalse(vm.stateFlow.value.isFormValid)
        assertTrue(ReAgeField.TRANSACTION_AMOUNT in vm.stateFlow.value.errors)

        vm.actionChannel.trySend(LoanReAgeAction.OnTransactionAmountChanged("250.50"))
        testScheduler.advanceUntilIdle()
        assertTrue(vm.stateFlow.value.isFormValid)

        vm.actionChannel.trySend(LoanReAgeAction.OnTransactionAmountToggled(false))
        testScheduler.advanceUntilIdle()
        assertTrue(vm.stateFlow.value.isFormValid)
        assertEquals("", vm.stateFlow.value.transactionAmount)
        assertFalse(ReAgeField.TRANSACTION_AMOUNT in vm.stateFlow.value.errors)
    }

    @Test
    fun previewRequestsScheduleAndDismissClearsIt() = runTest(dispatcher) {
        val expectedSchedule = RepaymentSchedule(loanTermInDays = 180)
        val commands = FakeLoanCommandRepository(
            reAgePreviewResult = { MutationResult.Applied(expectedSchedule, synced = true) },
        )
        val vm = viewModel(commands = commands)
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanReAgeAction.OnInstallmentsChanged("6"))
        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyNumberChanged("1"))
        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyTypeSelected("MONTHS"))
        vm.actionChannel.trySend(LoanReAgeAction.OnInterestHandlingSelected(waiveInterest))
        vm.actionChannel.trySend(LoanReAgeAction.OnPreview)
        testScheduler.advanceUntilIdle()

        val (loanId, req) = commands.reAgePreviews.single()
        assertEquals(7, loanId)
        assertEquals(6, req.numberOfInstallments)
        assertEquals(1, req.frequencyNumber)
        assertEquals("MONTHS", req.frequencyType)
        assertEquals("WAIVE_INTEREST", req.reAgeInterestHandling)
        assertEquals(ApiDateFormatter.DATE_FORMAT, req.dateFormat)
        assertEquals(ApiDateFormatter.LOCALE, req.locale)
        assertEquals(expectedSchedule, vm.stateFlow.value.previewSchedule)

        vm.actionChannel.trySend(LoanReAgeAction.DismissPreview)
        testScheduler.advanceUntilIdle()
        assertNull(vm.stateFlow.value.previewSchedule)
    }

    @Test
    fun previewFailureSurfacesDialogWithoutLosingFormState() = runTest(dispatcher) {
        val commands = FakeLoanCommandRepository(
            reAgePreviewResult = { MutationResult.Blocked(BlockReason.OFFLINE) },
        )
        val vm = viewModel(commands = commands)
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanReAgeAction.OnInstallmentsChanged("4"))
        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyTypeSelected("WEEKS"))
        vm.actionChannel.trySend(LoanReAgeAction.OnPreview)
        testScheduler.advanceUntilIdle()

        assertIs<LoanReAgeState.DialogState.PreviewFailed>(vm.stateFlow.value.dialogState)
        assertEquals("4", vm.stateFlow.value.numberOfInstallments)
        assertEquals("WEEKS", vm.stateFlow.value.frequencyType)
    }

    @Test
    fun submitSendsExactPayloadAndOmitsTransactionAmountWhenToggleOff() = runTest(dispatcher) {
        val commands = FakeLoanCommandRepository()
        val vm = viewModel(commands = commands)
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanReAgeAction.OnInstallmentsChanged("12"))
        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyNumberChanged("2"))
        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyTypeSelected("WEEKS"))
        vm.actionChannel.trySend(LoanReAgeAction.OnReasonSelected(hardshipReason))
        vm.actionChannel.trySend(LoanReAgeAction.OnExternalIdChanged("  EXT-99  "))
        vm.actionChannel.trySend(LoanReAgeAction.OnNoteChanged("  Agreed plan  "))
        vm.actionChannel.trySend(LoanReAgeAction.OnSubmit)
        testScheduler.advanceUntilIdle()

        val (loanId, req) = commands.reAges.single()
        assertEquals(7, loanId)
        assertEquals(12, req.numberOfInstallments)
        assertEquals(2, req.frequencyNumber)
        assertEquals("WEEKS", req.frequencyType)
        assertEquals("DEFAULT", req.reAgeInterestHandling)
        assertEquals(4, req.reasonCodeValueId)
        assertEquals("EXT-99", req.externalId)
        assertEquals("Agreed plan", req.note)
        assertNull(req.transactionAmount)
        assertEquals(ApiDateFormatter.DATE_FORMAT, req.dateFormat)
        assertEquals(ApiDateFormatter.LOCALE, req.locale)
        assertEquals(LoanReAgeState.DialogState.Submitted, vm.stateFlow.value.dialogState)
    }

    @Test
    fun submitWithTransactionAmountIncludesAmountAndRetryResendsDraft() = runTest(dispatcher) {
        var attempt = 0
        val commands = FakeLoanCommandRepository(
            reAgeResult = {
                attempt++
                if (attempt == 1) {
                    MutationResult.Failed(fineractRejection("Loan cannot be re-aged"), rolledBack = true)
                } else {
                    MutationResult.Applied(Unit, synced = true)
                }
            },
        )
        val vm = viewModel(commands = commands)
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyTypeSelected("MONTHS"))
        vm.actionChannel.trySend(LoanReAgeAction.OnTransactionAmountToggled(true))
        vm.actionChannel.trySend(LoanReAgeAction.OnTransactionAmountChanged("500"))
        vm.actionChannel.trySend(LoanReAgeAction.OnSubmit)
        testScheduler.advanceUntilIdle()

        val failed = assertIs<LoanReAgeState.DialogState.SubmitFailed>(vm.stateFlow.value.dialogState)
        assertEquals("Loan cannot be re-aged", failed.msg)
        assertTrue(failed.retryable)

        vm.actionChannel.trySend(LoanReAgeAction.OnRetrySubmit)
        testScheduler.advanceUntilIdle()

        assertEquals(2, commands.reAges.size)
        assertEquals(500.0, commands.reAges[0].second.transactionAmount)
        assertEquals(commands.reAges[0], commands.reAges[1])
        assertEquals(LoanReAgeState.DialogState.Submitted, vm.stateFlow.value.dialogState)
    }

    @Test
    fun doubleSubmitIsIgnoredWhileInFlight() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val commands = FakeLoanCommandRepository(gate = gate)
        val vm = viewModel(commands = commands)
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanReAgeAction.OnFrequencyTypeSelected("MONTHS"))
        vm.actionChannel.trySend(LoanReAgeAction.OnSubmit)
        vm.actionChannel.trySend(LoanReAgeAction.OnSubmit)
        testScheduler.runCurrent()

        assertEquals(1, commands.reAges.size)
        assertTrue(vm.stateFlow.value.isSubmitting)

        gate.complete(Unit)
        testScheduler.advanceUntilIdle()
        assertFalse(vm.stateFlow.value.isSubmitting)
    }

    @Test
    fun navigateBackEmitsEvent() = runTest(dispatcher) {
        val vm = viewModel()
        vm.eventFlow.test {
            vm.actionChannel.trySend(LoanReAgeAction.NavigateBack)
            assertEquals(LoanReAgeEvent.NavigateBack, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
