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

package kpt.feature.standinginstruction

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.testing.FakeStandingInstructionCommandRepository
import kpt.core.data.testing.FakeStandingInstructionRepository
import kpt.core.data.testing.FakeStandingInstructionRepository.StreamRequest
import kpt.core.model.standinginstruction.StandingInstruction
import kpt.core.model.standinginstruction.StandingInstructionAccountType
import kpt.core.model.standinginstruction.StandingInstructionUpdate
import kpt.feature.standinginstruction.list.EditField
import kpt.feature.standinginstruction.list.StandingInstructionListAction
import kpt.feature.standinginstruction.list.StandingInstructionListEvent
import kpt.feature.standinginstruction.list.StandingInstructionListState.DialogState
import kpt.feature.standinginstruction.list.StandingInstructionListViewModel
import kpt.feature.standinginstruction.ui.StandingInstructionUi
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StandingInstructionListViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sampleRow = StandingInstructionUi(
        id = 1,
        client = "John",
        fromAccount = "000123",
        beneficiary = "Alex",
        toAccount = "000456",
        amount = "₹1,500.00",
        validity = "19 December 2026",
        rawAmount = 1500.0,
        rawValidFrom = "2026-12-19",
    )

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        repository: FakeStandingInstructionRepository,
        clientId: Long = 3L,
        accountId: Long? = null,
        accountType: Int? = null,
        currencyCode: String? = null,
        commands: FakeStandingInstructionCommandRepository = FakeStandingInstructionCommandRepository(),
    ) = StandingInstructionListViewModel(
        repository = repository,
        commands = commands,
        savedStateHandle = SavedStateHandle(
            mapOf(
                "clientId" to clientId,
                "accountId" to accountId,
                "accountType" to accountType,
                "currencyCode" to currencyCode,
            ),
        ),
    )

    @Test
    fun clientRouteRequestsAllClientInstructions() = runTest(dispatcher) {
        val repository = FakeStandingInstructionRepository()

        viewModel(repository)

        assertEquals(
            listOf(StreamRequest(3L, null, null)),
            repository.streamRequests,
        )
    }

    @Test
    fun loanRouteRequestsLoanInstructions() = runTest(dispatcher) {
        val repository = FakeStandingInstructionRepository()

        viewModel(repository = repository, accountId = 1462L, accountType = 1)

        assertEquals(
            listOf(StreamRequest(3L, 1462L, StandingInstructionAccountType.LOAN)),
            repository.streamRequests,
        )
    }

    @Test
    fun savingsRouteRequestsSavingsInstructions() = runTest(dispatcher) {
        val repository = FakeStandingInstructionRepository()

        viewModel(repository = repository, accountId = 1520L, accountType = 2)

        assertEquals(
            listOf(StreamRequest(3L, 1520L, StandingInstructionAccountType.SAVINGS)),
            repository.streamRequests,
        )
    }

    @Test
    fun initiallyShowsLoading() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())

        vm.instructions.test {
            assertEquals(ScreenState.Loading, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun contentMapsDisplayValuesAndPreservesRawEditValues() = runTest(dispatcher) {
        val repository = FakeStandingInstructionRepository()
        val vm = viewModel(repository)

        vm.instructions.test {
            assertEquals(ScreenState.Loading, awaitItem())
            repository.instructions.value = ScreenState.Content(
                listOf(
                    StandingInstruction(
                        id = 1,
                        amount = 1500.0,
                        validFrom = "2026-12-19",
                    ),
                ),
            )

            val content = assertIs<ScreenState.Content<List<StandingInstructionUi>>>(awaitItem())
            val row = content.data.single()
            assertEquals(1, row.id)
            assertEquals("1500.0", row.amount)
            assertEquals(1500.0, row.rawAmount)
            assertEquals("2026-12-19", row.validity)
            assertEquals("2026-12-19", row.rawValidFrom)
            assertEquals("--", row.beneficiary)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun emptyListShowsEmptyState() = runTest(dispatcher) {
        val repository = FakeStandingInstructionRepository()
        val vm = viewModel(repository)

        vm.instructions.test {
            assertEquals(ScreenState.Loading, awaitItem())
            repository.instructions.value = ScreenState.Content(emptyList())

            assertEquals(ScreenState.Empty, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun repositoryErrorReachesScreenUnchanged() = runTest(dispatcher) {
        val repository = FakeStandingInstructionRepository()
        val vm = viewModel(repository)

        vm.instructions.test {
            assertEquals(ScreenState.Loading, awaitItem())
            val error = ScreenState.Error(IllegalStateException("Failed to load instructions"))
            repository.instructions.value = error

            assertEquals(error, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refreshActionRefreshesExistingStream() = runTest(dispatcher) {
        val repository = FakeStandingInstructionRepository()
        val vm = viewModel(repository)

        repository.refreshes.test {
            vm.trySendAction(StandingInstructionListAction.OnRefresh)
            testScheduler.advanceUntilIdle()

            assertEquals(Unit, awaitItem())
            assertEquals(1, repository.streamRequests.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun navigateBackActionEmitsNavigateBackEvent() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())

        vm.eventFlow.test {
            vm.trySendAction(StandingInstructionListAction.NavigateBack)
            testScheduler.advanceUntilIdle()

            assertEquals(StandingInstructionListEvent.NavigateBack, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun StandingInstructionListViewModel.dispatch(action: StandingInstructionListAction): DialogState? {
        trySendAction(action)
        dispatcher.scheduler.advanceUntilIdle()
        return stateFlow.value.dialogState
    }

    @Test
    fun rowClickOpensDropdownForSelectedRow() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())

        val dialog = vm.dispatch(StandingInstructionListAction.OnRowClick(sampleRow))

        assertEquals(DialogState.Options(sampleRow), dialog)
    }

    @Test
    fun editClickUsesRawValues() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        vm.dispatch(StandingInstructionListAction.OnRowClick(sampleRow))

        val edit = assertIs<DialogState.Edit>(vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow)))

        assertEquals(sampleRow, edit.rowData)
        assertEquals("1500.0", edit.amount)
        assertEquals("2026-12-19", edit.validFrom)
        assertEquals("Alex", edit.beneficiary)
        assertEquals("000123", edit.fromAccount)
        assertEquals("000456", edit.toAccount)
    }

    @Test
    fun deleteClickRequestsConfirmationForSelectedRow() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        vm.dispatch(StandingInstructionListAction.OnRowClick(sampleRow))

        val dialog = vm.dispatch(StandingInstructionListAction.OnDeleteClick(sampleRow))

        assertEquals(DialogState.ConfirmDelete(sampleRow), dialog)
    }

    @Test
    fun invalidAmountsShowValidationError() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))

        for (value in listOf("", "abc", "0", "-100", "NaN", "Infinity")) {
            val dialog = vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, value))
            val edit = assertIs<DialogState.Edit>(dialog)
            assertEquals(value, edit.amount)
            assertTrue(edit.amountError, "Expected an error for '$value'")
        }
    }

    @Test
    fun validAmountClearsPreviousError() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))
        val invalid = vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, "0"))
        assertTrue(assertIs<DialogState.Edit>(invalid).amountError)

        val valid = vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, "1500.50"))
        val edit = assertIs<DialogState.Edit>(valid)
        assertEquals("1500.50", edit.amount)
        assertFalse(edit.amountError)
    }

    @Test
    fun selectingDateUpdatesValidFrom() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))

        val dialog = vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.VALID_FROM, "2027-01-15"))

        assertEquals("2027-01-15", assertIs<DialogState.Edit>(dialog).validFrom)
    }

    @Test
    fun datePickerOpensAndClosesWithoutLosingEdits() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))
        val changed = vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, "25"))
        val edit = assertIs<DialogState.Edit>(changed)
        assertFalse(edit.isDatePickerShown)

        val opened = vm.dispatch(StandingInstructionListAction.OnToggleDatePicker(true))
        assertEquals(edit.copy(isDatePickerShown = true), opened)
        assertEquals(edit, vm.dispatch(StandingInstructionListAction.OnToggleDatePicker(false)))
    }

    @Test
    fun dismissDialogClearsActiveDialog() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        assertIs<DialogState.Options>(vm.dispatch(StandingInstructionListAction.OnRowClick(sampleRow)))

        assertNull(vm.dispatch(StandingInstructionListAction.DismissDialog))
    }

    @Test
    fun editSendsRawAmountAndConvertsTheUnchangedServerDate() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository()
        val vm = viewModel(FakeStandingInstructionRepository(), accountId = 42L, accountType = 1, commands = commands)
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow.copy(rawValidFrom = "01 June 2026")))
        vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, "250.50"))
        assertNull(vm.dispatch(StandingInstructionListAction.OnConfirmEdit))
        val write = commands.updated.single()
        assertEquals(3L, write.clientId)
        assertEquals(42L, write.accountId)
        assertEquals(StandingInstructionAccountType.LOAN, write.accountType)
        assertEquals(1L, write.standingInstructionId)
        assertEquals(StandingInstructionUpdate("250.50", "2026-06-01", "en", "yyyy-MM-dd"), write.payload)
    }

    @Test
    fun changingDatePreservesRawAmount() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository()
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))
        vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.VALID_FROM, "2027-01-15"))
        vm.dispatch(StandingInstructionListAction.OnConfirmEdit)
        assertEquals(
            StandingInstructionUpdate("1500.0", "2027-01-15", "en", "yyyy-MM-dd"),
            commands.updated.single().payload,
        )
    }

    @Test
    fun invalidOrCancelledEditCannotSubmit() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository()
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))
        vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, "NaN"))
        assertIs<DialogState.Edit>(vm.dispatch(StandingInstructionListAction.OnConfirmEdit))
        vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, "100"))
        vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.VALID_FROM, "2027-02-30"))
        assertIs<DialogState.Edit>(vm.dispatch(StandingInstructionListAction.OnConfirmEdit))
        vm.dispatch(StandingInstructionListAction.DismissDialog)
        vm.dispatch(StandingInstructionListAction.OnConfirmEdit)
        assertTrue(commands.updated.isEmpty())
    }

    @Test
    fun duplicateTapsAndDismissalDuringDeleteCannotReplayTheWrite() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val commands = FakeStandingInstructionCommandRepository(gate)
        val vm = viewModel(FakeStandingInstructionRepository(), accountId = 42L, accountType = 1, commands = commands)
        vm.dispatch(StandingInstructionListAction.OnDeleteClick(sampleRow))
        assertEquals(DialogState.Loading, vm.dispatch(StandingInstructionListAction.OnConfirmDelete))
        assertEquals(DialogState.Loading, vm.dispatch(StandingInstructionListAction.DismissDialog))
        vm.dispatch(StandingInstructionListAction.OnConfirmDelete)
        gate.complete(Unit)
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(vm.stateFlow.value.dialogState)
        vm.dispatch(StandingInstructionListAction.OnConfirmDelete)
        val write = commands.deleted.single()
        assertEquals(1L, write.standingInstructionId)
        assertEquals(42L, write.accountId)
        assertEquals(StandingInstructionAccountType.LOAN, write.accountType)
    }

    @Test
    fun offlineEditShowsConnectivityError() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository { MutationResult.Blocked(BlockReason.OFFLINE) }
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))
        assertEquals(DialogState.Error(offline = true), vm.dispatch(StandingInstructionListAction.OnConfirmEdit))
        assertNull(vm.dispatch(StandingInstructionListAction.DismissErrorDialog))
    }

    @Test
    fun failedOrConflictedDeleteShowsErrorWithoutRetry() = runTest(dispatcher) {
        val outcomes = listOf(
            MutationResult.Failed(IllegalStateException(), rolledBack = false),
            MutationResult.Conflicted("conflict", Unit),
        )
        outcomes.forEach { outcome ->
            val commands = FakeStandingInstructionCommandRepository { outcome }
            val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
            vm.dispatch(StandingInstructionListAction.OnDeleteClick(sampleRow))
            assertEquals(DialogState.Error(), vm.dispatch(StandingInstructionListAction.OnConfirmDelete))
            vm.dispatch(StandingInstructionListAction.OnRefresh)
            assertEquals(1, commands.deleted.size)
        }
    }
}
