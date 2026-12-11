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

package kpt.feature.loan.creditbalancerefund

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.freshness.FreshnessBand
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.access.AccessControl
import kpt.core.data.testing.FakeLoanCommandRepository
import kpt.core.data.testing.FakeLoanRepository
import kpt.core.data.testing.FakeNetworkMonitor
import kpt.core.model.access.Access
import kpt.core.model.loan.LoanTransactionTemplate
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanStatus
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.account.loan.loanWithAssociations.SavingAccountCurrency
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class CreditBalanceRefundViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val template = MutableStateFlow<ScreenState<LoanTransactionTemplate>>(
        ScreenState.Content(LoanTransactionTemplate(date = listOf(2026, 1, 1), amount = 100.0)),
    )
    private val freshness = MutableStateFlow(
        FreshnessSignal.initial().copy(band = FreshnessBand.Fresh, lastSyncedAt = Clock.System.now()),
    )
    private val repository = FakeLoanRepository(
        loan = MutableStateFlow(
            ScreenState.Content(
                LoanWithAssociations(
                    id = 7,
                    status = LoanStatus(overpaid = true),
                    currency = SavingAccountCurrency(decimalPlaces = 2),
                ),
            ),
        ),
        refundTemplate = template,
        refundFreshness = freshness,
    )
    private val accessControl = object : AccessControl {
        override val access = MutableStateFlow(Access(setOf("ALL_FUNCTIONS")))
    }

    private fun viewModel(
        commands: FakeLoanCommandRepository,
        handle: SavedStateHandle = SavedStateHandle(mapOf("loanId" to 7)),
    ) = CreditBalanceRefundViewModel(repository, commands, accessControl, FakeNetworkMonitor(), handle)

    @Test
    fun repeatedSubmitSendsOneRefundEvenWhenTheResultCannotBeVerified() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val commands = FakeLoanCommandRepository(gate = gate, refundResult = {
            MutationResult.Failed(IllegalStateException("response lost"), rolledBack = false)
        })
        val handle = SavedStateHandle(mapOf("loanId" to 7))
        val vm = viewModel(commands, handle)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.details.collect {} }
        runCurrent()
        assertIs<ScreenState.Content<RefundDetails>>(vm.details.value)

        repeat(2) { vm.trySendAction(CreditBalanceRefundAction.Submit) }
        runCurrent()
        assertTrue(vm.stateFlow.value.isSubmitting)
        assertEquals(7, commands.refunds.single().first)
        gate.complete(Unit)
        runCurrent()
        assertEquals(RefundOutcome.Unverified, vm.stateFlow.value.outcome)
        vm.trySendAction(CreditBalanceRefundAction.Submit)
        runCurrent()
        assertEquals(1, commands.refunds.size)
        assertEquals(RefundOutcome.Unverified, viewModel(commands, handle).stateFlow.value.outcome)
    }

    @Test
    fun invalidAmountStaleDataAndRevokedAccessBlockSubmission() = runTest(dispatcher) {
        val commands = FakeLoanCommandRepository()
        val vm = viewModel(commands)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.details.collect {} }
        runCurrent()
        for (amount in listOf("0", "NaN", "0.001", "100.01")) {
            vm.trySendAction(CreditBalanceRefundAction.Amount(amount))
            vm.trySendAction(CreditBalanceRefundAction.Submit)
        }
        runCurrent()
        val loaded = assertIs<ScreenState.Content<LoanTransactionTemplate>>(template.value)
        template.value = loaded.copy(freshnessSignal = loaded.freshnessSignal.copy(isRefreshing = true))
        runCurrent()
        vm.trySendAction(CreditBalanceRefundAction.Amount("1,25"))
        vm.trySendAction(CreditBalanceRefundAction.Submit)
        runCurrent()
        assertEquals(ScreenState.Loading, vm.details.value)
        assertTrue(commands.refunds.isEmpty())

        template.value = loaded
        freshness.value = freshness.value.copy(lastError = IllegalStateException("refresh failed"))
        runCurrent()
        vm.trySendAction(CreditBalanceRefundAction.Amount("1,25"))
        vm.trySendAction(CreditBalanceRefundAction.Submit)
        runCurrent()
        assertTrue(commands.refunds.isEmpty())

        freshness.value = freshness.value.copy(lastError = null)
        accessControl.access.value = Access.NONE
        vm.trySendAction(CreditBalanceRefundAction.Submit)
        runCurrent()
        assertTrue(commands.refunds.isEmpty())
    }

    @Test
    fun loadFailureCanBeRetriedWithoutSendingARefund() = runTest(dispatcher) {
        val commands = FakeLoanCommandRepository()
        template.value = ScreenState.Error(IllegalStateException("load failed"))
        val vm = viewModel(commands)
        var retries = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.refreshesFor("refundTemplate").collect { retries++ }
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.details.collect {} }
        runCurrent()
        assertIs<ScreenState.Error>(vm.details.value)
        vm.trySendAction(CreditBalanceRefundAction.RetryLoad)
        runCurrent()
        assertEquals(1, retries)
        assertTrue(commands.refunds.isEmpty())
    }
}
