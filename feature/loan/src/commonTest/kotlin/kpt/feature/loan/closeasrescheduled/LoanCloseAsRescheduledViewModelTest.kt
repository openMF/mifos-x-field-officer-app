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

package kpt.feature.loan.closeasrescheduled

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
import kpt.core.model.loan.LoanCloseAsRescheduledRequestDto
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanStatus
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.utils.ApiDateFormatter
import kpt.core.ui.components.ResultStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoanCloseAsRescheduledViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun loanState(
        active: Boolean = true,
        chargedOff: Boolean? = null,
    ) = MutableStateFlow<ScreenState<LoanWithAssociations>>(
        ScreenState.Content(
            LoanWithAssociations(
                id = 7,
                accountNo = "000000042",
                clientName = "Priya Sharma",
                status = LoanStatus(active = active, pendingApproval = !active),
                chargedOff = chargedOff,
            ),
        ),
    )

    private fun viewModel(
        commands: FakeLoanCommandRepository = FakeLoanCommandRepository(),
        repository: FakeLoanRepository = FakeLoanRepository(loan = loanState()),
        loanId: Int = 7,
    ) = LoanCloseAsRescheduledViewModel(
        repository = repository,
        commands = commands,
        savedStateHandle = SavedStateHandle(mapOf("loanId" to loanId)),
    )

    @Test
    fun routeArgumentReachesLoanStream() = runTest(dispatcher) {
        val repository = FakeLoanRepository(loan = loanState())
        val vm = viewModel(repository = repository, loanId = 42)
        testScheduler.advanceUntilIdle()

        assertEquals(listOf<Any>(42), repository.requestedKeys["loan"]?.toList())
        assertEquals(42, vm.stateFlow.value.loanId)
    }

    @Test
    fun requestCloseOpensConfirmDialogForActiveLoan() = runTest(dispatcher) {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.RequestClose)
        testScheduler.advanceUntilIdle()

        assertTrue(vm.stateFlow.value.showConfirmDialog)
    }

    @Test
    fun requestCloseIsIgnoredWhenLoanIsNotActiveChargedOffOrStillLoading() = runTest(dispatcher) {
        val inactiveVm = viewModel(repository = FakeLoanRepository(loan = loanState(active = false)))
        val chargedOffVm = viewModel(
            repository = FakeLoanRepository(loan = loanState(active = true, chargedOff = true)),
        )
        val loadingVm = viewModel(
            repository = FakeLoanRepository(loan = MutableStateFlow(ScreenState.Loading)),
        )
        testScheduler.advanceUntilIdle()

        inactiveVm.actionChannel.trySend(LoanCloseAsRescheduledAction.RequestClose)
        chargedOffVm.actionChannel.trySend(LoanCloseAsRescheduledAction.RequestClose)
        loadingVm.actionChannel.trySend(LoanCloseAsRescheduledAction.RequestClose)
        testScheduler.advanceUntilIdle()

        assertFalse(inactiveVm.stateFlow.value.showConfirmDialog)
        assertFalse(chargedOffVm.stateFlow.value.showConfirmDialog)
        assertFalse(loadingVm.stateFlow.value.showConfirmDialog)
    }

    @Test
    fun dismissConfirmClosesConfirmDialog() = runTest(dispatcher) {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.RequestClose)
        testScheduler.advanceUntilIdle()
        assertTrue(vm.stateFlow.value.showConfirmDialog)

        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.DismissConfirm)
        testScheduler.advanceUntilIdle()
        assertFalse(vm.stateFlow.value.showConfirmDialog)
    }

    @Test
    fun confirmCloseSendsFormattedPayloadGuardsDoubleSubmitAndShowsSuccess() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val commands = FakeLoanCommandRepository(gate = gate)
        val vm = viewModel(commands = commands)
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.UpdateDate(CLOSURE_MILLIS))
        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.UpdateNote("  Moved to rescheduled loan  "))
        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.ConfirmClose)
        testScheduler.advanceUntilIdle()

        assertTrue(vm.stateFlow.value.isSubmitting)
        assertFalse(vm.stateFlow.value.showConfirmDialog)

        // Second submit while in flight is ignored.
        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.ConfirmClose)
        testScheduler.advanceUntilIdle()
        assertEquals(1, commands.closedAsRescheduled.size)

        gate.complete(Unit)
        testScheduler.advanceUntilIdle()

        val (loanId, request) = commands.closedAsRescheduled.single()
        assertEquals(7, loanId)
        assertEquals(
            LoanCloseAsRescheduledRequestDto(
                transactionDate = ApiDateFormatter.formatForApi(CLOSURE_MILLIS),
                note = "Moved to rescheduled loan",
                locale = ApiDateFormatter.LOCALE,
                dateFormat = ApiDateFormatter.DATE_FORMAT,
            ),
            request,
        )
        assertFalse(vm.stateFlow.value.isSubmitting)
        val dialog = assertIs<LoanCloseAsRescheduledState.DialogState.ShowStatusDialog>(
            vm.stateFlow.value.dialogState,
        )
        assertEquals(ResultStatus.SUCCESS, dialog.status)
    }

    @Test
    fun confirmCloseWithBlankNoteSendsNullNote() = runTest(dispatcher) {
        val commands = FakeLoanCommandRepository()
        val vm = viewModel(commands = commands)
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.UpdateNote("   "))
        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.ConfirmClose)
        testScheduler.advanceUntilIdle()

        assertNull(commands.closedAsRescheduled.single().second.note)
    }

    @Test
    fun offlineBlockSurfacesOfflineMessage() = runTest(dispatcher) {
        val vm = viewModel(
            commands = FakeLoanCommandRepository(
                closeAsRescheduledResult = { MutationResult.Blocked(BlockReason.OFFLINE) },
            ),
        )
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.ConfirmClose)
        testScheduler.advanceUntilIdle()

        val dialog = assertIs<LoanCloseAsRescheduledState.DialogState.ShowStatusDialog>(
            vm.stateFlow.value.dialogState,
        )
        assertEquals(ResultStatus.FAILURE, dialog.status)
        assertTrue(dialog.msg.contains("No connection"))
    }

    @Test
    fun serverRejectionSurfacesFineractReason() = runTest(dispatcher) {
        val vm = viewModel(
            commands = FakeLoanCommandRepository(
                closeAsRescheduledResult = {
                    MutationResult.Failed(
                        cause = fineractRejection("Loan closure date cannot be before disbursement date"),
                        rolledBack = false,
                    )
                },
            ),
        )
        testScheduler.advanceUntilIdle()

        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.ConfirmClose)
        testScheduler.advanceUntilIdle()

        val dialog = assertIs<LoanCloseAsRescheduledState.DialogState.ShowStatusDialog>(
            vm.stateFlow.value.dialogState,
        )
        assertEquals(ResultStatus.FAILURE, dialog.status)
        assertEquals("Loan closure date cannot be before disbursement date", dialog.msg)

        vm.actionChannel.trySend(LoanCloseAsRescheduledAction.CloseDialog)
        testScheduler.advanceUntilIdle()
        assertNull(vm.stateFlow.value.dialogState)
    }

    @Test
    fun navigateBackAndRetryActionsWork() = runTest(dispatcher) {
        val repository = FakeLoanRepository(loan = loanState())
        val vm = viewModel(repository = repository)
        testScheduler.advanceUntilIdle()

        repository.refreshes.test {
            vm.actionChannel.trySend(LoanCloseAsRescheduledAction.OnRetry)
            testScheduler.advanceUntilIdle()
            expectMostRecentItem()
            cancelAndIgnoreRemainingEvents()
        }

        vm.eventFlow.test {
            vm.actionChannel.trySend(LoanCloseAsRescheduledAction.NavigateBack)
            assertEquals(LoanCloseAsRescheduledEvent.NavigateBack, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private companion object {
        const val CLOSURE_MILLIS = 1_760_000_000_000L
    }
}
