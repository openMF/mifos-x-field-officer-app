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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.testing.FakeLoanCommandRepository
import kpt.core.data.testing.FakeLoanRepository
import kpt.core.model.objects.account.loan.Currency
import kpt.core.model.objects.account.loan.Transaction
import kpt.core.model.objects.account.loan.Type
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanTimeline
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.account.loan.loanWithAssociations.SavingAccountCurrency
import kpt.core.model.objects.account.loan.reage.LoanReAgeTemplate
import kpt.core.model.objects.account.loan.reage.ReAgeInterestHandlingOption
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LoanReAgeReconciliationTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val initialLoan = LoanWithAssociations(
        id = 7,
        currency = SavingAccountCurrency(code = "USD", decimalPlaces = 2),
        timeline = LoanTimeline(actualDisbursementDate = listOf(2026, 1, 1)),
        transactions = emptyList(),
    )

    private val template = LoanReAgeTemplate(
        currency = Currency(code = "USD", decimalPlaces = 2),
        date = listOf(2026, 2, 1),
        calculatedStartDate = listOf(2026, 3, 1),
        periodFrequencyOptions = listOf("DAYS", "WEEKS", "MONTHS"),
        reAgeInterestHandlingOptions = listOf(ReAgeInterestHandlingOption(id = "DEFAULT", value = "Default")),
    )

    private fun setupVm(
        reAgeResult: () -> MutationResult<Unit>,
    ): Triple<LoanReAgeViewModel, FakeLoanRepository, MutableStateFlow<ScreenState<LoanWithAssociations>>> {
        val loanFlow = MutableStateFlow<ScreenState<LoanWithAssociations>>(ScreenState.Content(initialLoan))
        val templateFlow = MutableStateFlow<ScreenState<LoanReAgeTemplate>>(ScreenState.Content(template))
        val repo = FakeLoanRepository(loan = loanFlow, reAgeTemplate = templateFlow)
        val commands = FakeLoanCommandRepository(reAgeResult = reAgeResult)
        val vm = LoanReAgeViewModel(repo, commands, SavedStateHandle(mapOf("loanId" to 7)))
        return Triple(vm, repo, loanFlow)
    }

    private fun LoanReAgeViewModel.fillRequired() {
        trySendAction(LoanReAgeAction.OnInstallmentsChanged("6"))
        trySendAction(LoanReAgeAction.OnFrequencyNumberChanged("1"))
        trySendAction(LoanReAgeAction.OnFrequencyTypeSelected("MONTHS"))
    }

    @Test
    fun lostResponseAfterSubmitReconcilesLoanAndBlocksDuplicateSubmit() = runTest(dispatcher) {
        val commands = FakeLoanCommandRepository(
            reAgeResult = { MutationResult.Failed(IllegalStateException("timeout"), rolledBack = false) },
        )
        val loanFlow = MutableStateFlow<ScreenState<LoanWithAssociations>>(ScreenState.Content(initialLoan))
        val templateFlow = MutableStateFlow<ScreenState<LoanReAgeTemplate>>(ScreenState.Content(template))
        val repo = FakeLoanRepository(loan = loanFlow, reAgeTemplate = templateFlow)
        val vm = LoanReAgeViewModel(repo, commands, SavedStateHandle(mapOf("loanId" to 7)))

        repo.refreshesFor("loan").test {
            testScheduler.advanceUntilIdle()
            vm.fillRequired()
            vm.trySendAction(LoanReAgeAction.OnSubmit)
            testScheduler.advanceUntilIdle()

            awaitItem()
            val dialog = assertIs<LoanReAgeState.DialogState.SubmitFailed>(vm.stateFlow.value.dialogState)
            assertFalse(dialog.retryable)
            assertTrue(dialog.msg.contains("schedule", ignoreCase = true))
            assertTrue(vm.stateFlow.value.uncertainSubmitPendingReconcile)
            assertFalse(vm.stateFlow.value.isFormValid)

            vm.trySendAction(LoanReAgeAction.CloseDialog)
            vm.trySendAction(LoanReAgeAction.OnSubmit)
            testScheduler.advanceUntilIdle()
            assertEquals(1, commands.reAges.size)

            loanFlow.value = ScreenState.Content(
                initialLoan.copy(transactions = listOf(Transaction(id = 44, type = Type(reAge = true)))),
            )
            testScheduler.advanceUntilIdle()

            assertIs<LoanReAgeState.DialogState.Submitted>(vm.stateFlow.value.dialogState)
            assertFalse(vm.stateFlow.value.uncertainSubmitPendingReconcile)
        }
    }

    @Test
    fun readable5xxErrorDoesNotAllowDirectDraftRetry() = runTest(dispatcher) {
        val error500 = IllegalStateException(
            "Server error(POST https://example.test/loans/7/transactions?command=reAge): 500 Internal Server Error. " +
                "Text: \"{\"httpStatusCode\":\"500\",\"defaultUserMessage\":\"Server failure\"}\"",
        )
        val (vm, _, _) = setupVm { MutationResult.Failed(error500, rolledBack = false) }
        testScheduler.advanceUntilIdle()

        vm.fillRequired()
        vm.trySendAction(LoanReAgeAction.OnSubmit)
        testScheduler.advanceUntilIdle()

        val dialog = assertIs<LoanReAgeState.DialogState.SubmitFailed>(vm.stateFlow.value.dialogState)
        assertFalse(dialog.retryable)
        assertTrue(dialog.msg.contains("Server failure"))
        assertTrue(vm.stateFlow.value.uncertainSubmitPendingReconcile)
    }

    @Test
    fun confirmed4xxClientRejectionKeepsRetryableWithoutUncertainLock() = runTest(dispatcher) {
        val error403 = IllegalStateException(
            "Client request(POST https://example.test/loans/7/transactions?command=reAge) invalid: 403 Forbidden. " +
                "Text: \"{\"defaultUserMessage\":\"Validation errors exist.\"," +
                "\"errors\":[{\"defaultUserMessage\":\"Loan cannot be re-aged\"}]}\"",
        )
        val (vm, _, _) = setupVm { MutationResult.Failed(error403, rolledBack = false) }
        testScheduler.advanceUntilIdle()

        vm.fillRequired()
        vm.trySendAction(LoanReAgeAction.OnSubmit)
        testScheduler.advanceUntilIdle()

        val dialog = assertIs<LoanReAgeState.DialogState.SubmitFailed>(vm.stateFlow.value.dialogState)
        assertTrue(dialog.retryable)
        assertEquals("Loan cannot be re-aged", dialog.msg)
        assertFalse(vm.stateFlow.value.uncertainSubmitPendingReconcile)
    }
}
