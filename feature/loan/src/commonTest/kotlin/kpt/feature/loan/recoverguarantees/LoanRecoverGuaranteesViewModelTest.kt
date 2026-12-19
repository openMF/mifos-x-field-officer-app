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

package kpt.feature.loan.recoverguarantees

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.testing.FakeLoanCommandRepository
import kpt.core.data.testing.FakeLoanRepository
import kpt.core.data.testing.fineractRejection
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanStatus
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.ui.components.ResultStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoanRecoverGuaranteesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun activeLoanState(active: Boolean = true) =
        MutableStateFlow<ScreenState<LoanWithAssociations>>(
            ScreenState.Content(
                LoanWithAssociations(
                    id = 7,
                    accountNo = "000000042",
                    clientName = "Priya Sharma",
                    status = LoanStatus(active = active, pendingApproval = !active),
                ),
            ),
        )

    private fun viewModel(
        commands: FakeLoanCommandRepository = FakeLoanCommandRepository(),
        repository: FakeLoanRepository = FakeLoanRepository(loan = activeLoanState()),
        loanId: Int = 7,
    ) = LoanRecoverGuaranteesViewModel(
        repository = repository,
        commands = commands,
        savedStateHandle = SavedStateHandle(mapOf("loanId" to loanId)),
    )

    @Test
    fun routeArgumentReachesLoanStream() = runTest(dispatcher) {
        val repository = FakeLoanRepository(loan = activeLoanState())
        val vm = viewModel(repository = repository, loanId = 42)
        testScheduler.advanceUntilIdle()

        assertEquals(listOf<Any>(42), repository.requestedKeys["loan"]?.toList())
        assertEquals(42, vm.stateFlow.value.loanId)
    }

    @Test
    fun requestRecoverOpensConfirmDialogForActiveLoan() = runTest(dispatcher) {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanRecoverGuaranteesAction.RequestRecover)
        testScheduler.advanceUntilIdle()

        assertTrue(vm.stateFlow.value.showConfirmDialog)
    }

    @Test
    fun requestRecoverIsIgnoredWhenLoanIsNotActiveOrStillLoading() = runTest(dispatcher) {
        val inactiveVm = viewModel(repository = FakeLoanRepository(loan = activeLoanState(active = false)))
        val loadingVm = viewModel(
            repository = FakeLoanRepository(loan = MutableStateFlow(ScreenState.Loading)),
        )
        testScheduler.advanceUntilIdle()

        inactiveVm.actionChannel.trySend(LoanRecoverGuaranteesAction.RequestRecover)
        loadingVm.actionChannel.trySend(LoanRecoverGuaranteesAction.RequestRecover)
        testScheduler.advanceUntilIdle()

        assertFalse(inactiveVm.stateFlow.value.showConfirmDialog)
        assertFalse(loadingVm.stateFlow.value.showConfirmDialog)
    }

    @Test
    fun dismissConfirmClosesConfirmDialog() = runTest(dispatcher) {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanRecoverGuaranteesAction.RequestRecover)
        testScheduler.advanceUntilIdle()
        assertTrue(vm.stateFlow.value.showConfirmDialog)

        vm.actionChannel.trySend(LoanRecoverGuaranteesAction.DismissConfirm)
        testScheduler.advanceUntilIdle()
        assertFalse(vm.stateFlow.value.showConfirmDialog)
    }

    @Test
    fun confirmRecoverSetsSubmittingThenShowsSuccessDialog() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val vm = viewModel(commands = FakeLoanCommandRepository(gate = gate))
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanRecoverGuaranteesAction.RequestRecover)
        testScheduler.advanceUntilIdle()
        vm.actionChannel.trySend(LoanRecoverGuaranteesAction.ConfirmRecover)
        testScheduler.advanceUntilIdle()

        assertTrue(vm.stateFlow.value.isSubmitting)
        assertFalse(vm.stateFlow.value.showConfirmDialog)

        gate.complete(Unit)
        testScheduler.advanceUntilIdle()

        assertFalse(vm.stateFlow.value.isSubmitting)
        val dialog = assertIs<LoanRecoverGuaranteesState.DialogState.ShowStatusDialog>(
            vm.stateFlow.value.dialogState,
        )
        assertEquals(ResultStatus.SUCCESS, dialog.status)
    }

    @Test
    fun confirmRecoverWhenOfflineShowsOfflineMessage() = runTest(dispatcher) {
        val vm = viewModel(
            commands = FakeLoanCommandRepository(
                recoverGuaranteesResult = { MutationResult.Blocked(BlockReason.OFFLINE) },
            ),
        )
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanRecoverGuaranteesAction.ConfirmRecover)
        testScheduler.advanceUntilIdle()

        val dialog = assertIs<LoanRecoverGuaranteesState.DialogState.ShowStatusDialog>(
            vm.stateFlow.value.dialogState,
        )
        assertEquals(ResultStatus.FAILURE, dialog.status)
        assertTrue(dialog.msg.contains("No connection"))
    }

    @Test
    fun confirmRecoverServerRejectionSurfacesServerMessage() = runTest(dispatcher) {
        val vm = viewModel(
            commands = FakeLoanCommandRepository(
                recoverGuaranteesResult = {
                    MutationResult.Failed(
                        cause = fineractRejection("Guarantor balance is insufficient"),
                        rolledBack = false,
                    )
                },
            ),
        )
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanRecoverGuaranteesAction.ConfirmRecover)
        testScheduler.advanceUntilIdle()

        val dialog = assertIs<LoanRecoverGuaranteesState.DialogState.ShowStatusDialog>(
            vm.stateFlow.value.dialogState,
        )
        assertEquals(ResultStatus.FAILURE, dialog.status)
        assertEquals("Guarantor balance is insufficient", dialog.msg)
    }

    @Test
    fun closeDialogClearsStatusDialogAndNavigateBackEmitsEvent() = runTest(dispatcher) {
        val vm = viewModel(
            commands = FakeLoanCommandRepository(
                recoverGuaranteesResult = { MutationResult.Blocked(BlockReason.OFFLINE) },
            ),
        )
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanRecoverGuaranteesAction.ConfirmRecover)
        testScheduler.advanceUntilIdle()
        assertIs<LoanRecoverGuaranteesState.DialogState.ShowStatusDialog>(vm.stateFlow.value.dialogState)

        vm.actionChannel.trySend(LoanRecoverGuaranteesAction.CloseDialog)
        testScheduler.advanceUntilIdle()
        assertNull(vm.stateFlow.value.dialogState)

        vm.eventFlow.test {
            vm.actionChannel.trySend(LoanRecoverGuaranteesAction.NavigateBack)
            assertEquals(LoanRecoverGuaranteesEvent.NavigateBack, awaitItem())
        }
    }

    @Test
    fun onRetryRefreshesLoanStream() = runTest(dispatcher) {
        val repository = FakeLoanRepository(loan = activeLoanState())
        val vm = viewModel(repository = repository)
        testScheduler.advanceUntilIdle()

        repository.refreshes.test {
            vm.actionChannel.trySend(LoanRecoverGuaranteesAction.OnRetry)
            awaitItem()
        }
    }
}
