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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.common.utils.CurrencyFormatter
import kpt.core.data.standinginstruction.StandingInstructionRefresh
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
import kpt.feature.standinginstruction.ui.toUi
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
        validity = "19 Dec 2026",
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
        accountId: Long = 42L,
        decimalPlaces: Int = 2,
        currencyCode: String? = null,
        commands: FakeStandingInstructionCommandRepository = FakeStandingInstructionCommandRepository(),
    ) = StandingInstructionListViewModel(
        repository = repository,
        commands = commands,
        savedStateHandle = SavedStateHandle(
            mapOf(
                "clientId" to clientId,
                "accountId" to accountId,
                "accountType" to StandingInstructionAccountType.SAVINGS.id,
                "decimalPlaces" to decimalPlaces,
                "currencyCode" to currencyCode,
            ),
        ),
    )

    @Test
    fun savingsRouteRequestsSavingsInstructions() = runTest(dispatcher) {
        val repository = FakeStandingInstructionRepository()

        viewModel(repository = repository, accountId = 1520L)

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
                        validFrom = listOf(2026, 12, 19),
                    ),
                ),
            )

            val content = assertIs<ScreenState.Content<List<StandingInstructionUi>>>(awaitItem())
            val row = content.data.single()
            assertEquals(1L, row.id)
            assertEquals("1500", row.amount)
            assertEquals(1500.0, row.rawAmount)
            assertEquals("19 Dec 2026", row.validity)
            assertEquals("2026-12-19", row.rawValidFrom)
            assertEquals("--", row.beneficiary)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun formatsUsingSavingsCurrencyPrecisionAndPreservesTheRawValue() = runTest(dispatcher) {
        for ((code, places) in listOf("JPY" to 0, "KWD" to 3)) {
            val repository = FakeStandingInstructionRepository()
            val vm = viewModel(repository, currencyCode = code, decimalPlaces = places)
            vm.instructions.test {
                assertEquals(ScreenState.Loading, awaitItem())
                val value = 1234.567
                repository.instructions.value = ScreenState.Content(listOf(StandingInstruction(id = 1, amount = value)))
                val row = assertIs<ScreenState.Content<List<StandingInstructionUi>>>(awaitItem()).data.single()
                assertEquals(CurrencyFormatter.format(value, code, places), row.amount)
                assertEquals(value, row.rawAmount)
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun largeAndSmallAmountsRemainPlainDecimalsThroughSubmission() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository()
        val vm = viewModel(FakeStandingInstructionRepository(), decimalPlaces = 4, commands = commands)
        for ((value, expected) in listOf(10_000_000.50 to "10000000.5", 0.0001 to "0.0001")) {
            val row = sampleRow.copy(rawAmount = value)
            val edit = assertIs<DialogState.Edit>(vm.dispatch(StandingInstructionListAction.OnEditClick(row)))
            assertEquals(expected, edit.amount)
            vm.dispatch(StandingInstructionListAction.OnConfirmEdit)
            assertEquals(expected, commands.updated.last().payload?.amount)
        }
    }

    @Test
    fun acceptsDecimalShorthandWithoutSendingAnIncompleteNumber() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository()
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        for ((input, expected) in listOf(".5" to "0.5", "1." to "1", " 12.30 " to "12.30")) {
            vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))
            vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, input))
            vm.dispatch(StandingInstructionListAction.OnConfirmEdit)
            assertEquals(expected, commands.updated.last().payload?.amount)
        }
    }

    @Test
    fun zeroDecimalAccountRejectsFractionalInput() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository()
        val vm = viewModel(FakeStandingInstructionRepository(), decimalPlaces = 0, commands = commands)
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))
        for (amount in listOf("1.50", "1.00")) {
            vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, amount))
            assertIs<DialogState.Edit>(vm.dispatch(StandingInstructionListAction.OnConfirmEdit))
        }
        assertTrue(commands.updated.isEmpty())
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
        assertEquals("1500", edit.amount)
        assertEquals("2026-12-19", edit.validFrom)
    }

    @Test
    fun deleteClickRequestsConfirmationForSelectedRow() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        vm.dispatch(StandingInstructionListAction.OnRowClick(sampleRow))

        val dialog = vm.dispatch(StandingInstructionListAction.OnDeleteClick(sampleRow))

        assertEquals(DialogState.ConfirmDelete(sampleRow), dialog)
    }

    @Test
    fun missingAmountStartsBlankWithoutEnablingSubmit() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        val action = StandingInstructionListAction.OnEditClick(sampleRow.copy(rawAmount = null))
        val edit = assertIs<DialogState.Edit>(vm.dispatch(action))
        assertFalse(edit.amountError)
        assertFalse(edit.canSubmit)
    }

    @Test
    fun invalidAmountsShowValidationError() = runTest(dispatcher) {
        val vm = viewModel(FakeStandingInstructionRepository())
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))

        for (value in listOf("", "abc", "0", "-100", "NaN", "Infinity", "1e7", "+1", "0.001", "1.500")) {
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
    fun missingOrInvalidStartDatesLeaveTheEditorBlank() {
        for (date in listOf(null, listOf(2026), listOf(2026, 13, 1), listOf(2026, 2, 30))) {
            val row = StandingInstruction(id = 1, validFrom = date).toUi(null, 2)
            assertEquals("--", row.validity)
            assertNull(row.rawValidFrom)
        }
    }

    @Test
    fun editSendsRawAmountAndConvertsTheUnchangedServerDate() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository()
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        val row = StandingInstruction(id = 1, validFrom = listOf(2026, 6, 1)).toUi(null, 2)
        assertEquals("1 Jun 2026", row.validity)
        vm.dispatch(StandingInstructionListAction.OnEditClick(row))
        vm.dispatch(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, " 250.50 "))
        assertNull(vm.dispatch(StandingInstructionListAction.OnConfirmEdit))
        val write = commands.updated.single()
        assertEquals(3L, write.clientId)
        assertEquals(42L, write.accountId)
        assertEquals(StandingInstructionAccountType.SAVINGS, write.accountType)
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
            StandingInstructionUpdate("1500", "2027-01-15", "en", "yyyy-MM-dd"),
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
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        vm.dispatch(StandingInstructionListAction.OnDeleteClick(sampleRow))
        assertEquals(DialogState.Loading, vm.dispatch(StandingInstructionListAction.OnConfirmDelete))
        vm.eventFlow.test {
            vm.dispatch(StandingInstructionListAction.NavigateBack)
            assertEquals(StandingInstructionListEvent.NavigateBack, awaitItem())
        }
        assertEquals(DialogState.Loading, vm.dispatch(StandingInstructionListAction.DismissDialog))
        vm.dispatch(StandingInstructionListAction.OnConfirmDelete)
        gate.complete(Unit)
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(vm.stateFlow.value.dialogState)
        vm.dispatch(StandingInstructionListAction.OnConfirmDelete)
        val write = commands.deleted.single()
        assertEquals(1L, write.standingInstructionId)
        assertEquals(42L, write.accountId)
        assertEquals(StandingInstructionAccountType.SAVINGS, write.accountType)
    }

    @Test
    fun failedReadAfterSuccessfulDeleteOffersRefreshWithoutRepeatingDelete() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository {
            MutationResult.Applied(StandingInstructionRefresh.STALE, synced = true)
        }
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        vm.dispatch(StandingInstructionListAction.OnDeleteClick(sampleRow))
        assertEquals(DialogState.Stale, vm.dispatch(StandingInstructionListAction.OnConfirmDelete))
        vm.dispatch(StandingInstructionListAction.DismissDialog)
        vm.dispatch(StandingInstructionListAction.OnRefresh)
        assertEquals(1, commands.deleted.size)
    }

    @Test
    fun cancelledCommandClearsLoading() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository { throw CancellationException() }
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        vm.dispatch(StandingInstructionListAction.OnDeleteClick(sampleRow))
        assertNull(vm.dispatch(StandingInstructionListAction.OnConfirmDelete))
        assertIs<DialogState.Options>(vm.dispatch(StandingInstructionListAction.OnRowClick(sampleRow)))
    }

    @Test
    fun unexpectedCommandFailureReleasesLoading() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository { error("Connection failed") }
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))
        assertIs<DialogState.Error>(vm.dispatch(StandingInstructionListAction.OnConfirmEdit))
    }

    @Test
    fun rejectedDeleteShowsServerReason() = runTest(dispatcher) {
        val body = """Client request(PUT x) invalid: 403. Text: "{"errors":[{"defaultUserMessage":"Access denied"}]}""""
        val commands = FakeStandingInstructionCommandRepository {
            MutationResult.Failed(IllegalStateException(body), rolledBack = false)
        }
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        vm.dispatch(StandingInstructionListAction.OnDeleteClick(sampleRow))
        val error = assertIs<DialogState.Error>(vm.dispatch(StandingInstructionListAction.OnConfirmDelete))
        assertEquals("Access denied", error.serverMessage)
    }

    @Test
    fun deletingLastRowShowsEmptyList() = runTest(dispatcher) {
        val repository = FakeStandingInstructionRepository(ScreenState.Content(listOf(StandingInstruction(id = 1))))
        val commands = FakeStandingInstructionCommandRepository {
            repository.instructions.value = ScreenState.Content(emptyList())
            MutationResult.Applied(StandingInstructionRefresh.UPDATED, synced = true)
        }
        val vm = viewModel(repository, commands = commands)
        vm.instructions.test {
            assertEquals(ScreenState.Loading, awaitItem())
            assertIs<ScreenState.Content<*>>(awaitItem())
            vm.dispatch(StandingInstructionListAction.OnDeleteClick(sampleRow))
            vm.dispatch(StandingInstructionListAction.OnConfirmDelete)
            assertEquals(ScreenState.Empty, awaitItem())
        }
    }

    @Test
    fun offlineEditShowsConnectivityError() = runTest(dispatcher) {
        val commands = FakeStandingInstructionCommandRepository { MutationResult.Blocked(BlockReason.OFFLINE) }
        val vm = viewModel(FakeStandingInstructionRepository(), commands = commands)
        vm.dispatch(StandingInstructionListAction.OnEditClick(sampleRow))
        assertEquals(DialogState.Error(offline = true), vm.dispatch(StandingInstructionListAction.OnConfirmEdit))
        assertNull(vm.dispatch(StandingInstructionListAction.DismissDialog))
    }

    @Test
    fun failedOrConflictedDeleteShowsErrorWithoutRetry() = runTest(dispatcher) {
        val outcomes = listOf(
            MutationResult.Failed(IllegalStateException(), rolledBack = false),
            MutationResult.Conflicted("conflict", StandingInstructionRefresh.UPDATED),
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
