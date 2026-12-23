/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.standinginstruction.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.emptyIfContent
import kpt.core.base.store.screen.mapContent
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.common.utils.DateFormatPattern
import kpt.core.data.standinginstruction.StandingInstructionCommandRepository
import kpt.core.data.standinginstruction.StandingInstructionRepository
import kpt.core.model.objects.error.serverErrorMessage
import kpt.core.model.standinginstruction.StandingInstructionAccountType
import kpt.core.model.standinginstruction.StandingInstructionUpdate
import kpt.core.model.utils.ApiDateFormatter
import kpt.feature.standinginstruction.list.StandingInstructionListState.DialogState
import kpt.feature.standinginstruction.navigation.StandingInstructionListRoute
import kpt.feature.standinginstruction.ui.StandingInstructionUi
import kpt.feature.standinginstruction.ui.toUi

internal class StandingInstructionListViewModel(
    repository: StandingInstructionRepository,
    private val commands: StandingInstructionCommandRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<
    StandingInstructionListState,
    StandingInstructionListEvent,
    StandingInstructionListAction,
    >(StandingInstructionListState()) {

    private val route = savedStateHandle.toRoute<StandingInstructionListRoute>()

    private val accountType = route.accountType?.let { id ->
        StandingInstructionAccountType.entries.first { it.id == id }
    }

    private val stream = repository.instructionsStream(
        clientId = route.clientId,
        accountId = route.accountId,
        accountType = accountType,
        scope = viewModelScope,
    )

    val instructions: StateFlow<ScreenState<List<StandingInstructionUi>>> = stream.state
        .mapContent { rows, _ -> rows.map { it.toUi(route.currencyCode) } }
        .emptyIfContent { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), ScreenState.Loading)

    override fun handleAction(action: StandingInstructionListAction) {
        if (state.dialogState == DialogState.Loading) return
        when (action) {
            StandingInstructionListAction.NavigateBack -> sendEvent(StandingInstructionListEvent.NavigateBack)
            StandingInstructionListAction.OnRefresh -> stream.refresh(forceFresh = true)

            is StandingInstructionListAction.OnRowClick ->
                mutableStateFlow.value = state.copy(dialogState = DialogState.Options(action.rowData))

            is StandingInstructionListAction.OnDeleteClick ->
                mutableStateFlow.value = state.copy(dialogState = DialogState.ConfirmDelete(action.rowData))

            is StandingInstructionListAction.OnEditClick -> openEditor(action.rowData)

            is StandingInstructionListAction.OnEditFieldChanged -> updateEditField(action.field, action.value)

            is StandingInstructionListAction.OnToggleDatePicker -> {
                val edit = state.dialogState as? DialogState.Edit ?: return
                mutableStateFlow.value = state.copy(dialogState = edit.copy(isDatePickerShown = action.show))
            }

            StandingInstructionListAction.DismissDialog,
            StandingInstructionListAction.DismissErrorDialog,
            -> mutableStateFlow.value = state.copy(dialogState = null)

            StandingInstructionListAction.OnConfirmDelete -> confirmDelete()
            StandingInstructionListAction.OnConfirmEdit -> confirmEdit()
        }
    }

    private fun confirmDelete() {
        val dialog = state.dialogState as? DialogState.ConfirmDelete ?: return
        submit {
            commands.deleteStandingInstruction(route.clientId, route.accountId, accountType, dialog.rowData.id.toLong())
        }
    }

    private fun confirmEdit() {
        val edit = state.dialogState as? DialogState.Edit ?: return
        if (!edit.canSubmit) return
        val payload = StandingInstructionUpdate(
            amount = edit.amount,
            validFrom = edit.validFrom.ifBlank { null },
            dateFormat = DateFormatPattern.ISO.pattern,
            locale = ApiDateFormatter.LOCALE,
        )
        submit {
            commands.updateStandingInstruction(
                route.clientId,
                route.accountId,
                accountType,
                edit.rowData.id.toLong(),
                payload,
            )
        }
    }

    private fun submit(command: suspend () -> MutationResult<Unit>) {
        mutableStateFlow.value = state.copy(dialogState = DialogState.Loading)
        viewModelScope.launch {
            val dialog = when (val result = command()) {
                is MutationResult.Applied -> null
                is MutationResult.Blocked -> DialogState.Error(offline = result.reason == BlockReason.OFFLINE)
                is MutationResult.Failed -> DialogState.Error(serverMessage = result.cause.serverErrorMessage())
                is MutationResult.Conflicted -> DialogState.Error()
            }
            mutableStateFlow.value = state.copy(dialogState = dialog)
        }
    }

    private fun openEditor(row: StandingInstructionUi) {
        mutableStateFlow.value = state.copy(
            dialogState = DialogState.Edit(
                rowData = row,
                amount = row.rawAmount?.toString().orEmpty(),
                validFrom = row.rawValidFrom?.let { apiDate.parseOrNull(it)?.toString() ?: it }.orEmpty(),
                beneficiary = row.beneficiary,
                fromAccount = row.fromAccount,
                toAccount = row.toAccount,
            ),
        )
    }

    private fun updateEditField(field: EditField, value: String) {
        val edit = state.dialogState as? DialogState.Edit ?: return
        val updated = when (field) {
            EditField.AMOUNT -> {
                val amount = value.toDoubleOrNull()
                edit.copy(amount = value, amountError = amount == null || !amount.isFinite() || amount <= 0)
            }
            EditField.VALID_FROM -> edit.copy(validFrom = value)
            EditField.BENEFICIARY -> edit.copy(beneficiary = value)
            EditField.FROM_ACCOUNT -> edit.copy(fromAccount = value)
            EditField.TO_ACCOUNT -> edit.copy(toAccount = value)
        }
        mutableStateFlow.value = state.copy(dialogState = updated)
    }

    private companion object {
        val apiDate = LocalDate.Format {
            dayOfMonth()
            char(' ')
            monthName(MonthNames.ENGLISH_FULL)
            char(' ')
            year()
        }
        const val STATE_TIMEOUT_MS = 5_000L
    }
}

internal enum class EditField {
    AMOUNT,
    VALID_FROM,
    BENEFICIARY,
    FROM_ACCOUNT,
    TO_ACCOUNT,
}

internal data class StandingInstructionListState(
    val dialogState: DialogState? = null,
) {
    sealed interface DialogState {
        data class Error(val offline: Boolean = false, val serverMessage: String? = null) : DialogState

        data class Options(val rowData: StandingInstructionUi) : DialogState

        data class ConfirmDelete(val rowData: StandingInstructionUi) : DialogState

        data class Edit(
            val rowData: StandingInstructionUi,
            val amount: String,
            val validFrom: String,
            val beneficiary: String,
            val fromAccount: String,
            val toAccount: String,
            val amountError: Boolean = false,
            val isDatePickerShown: Boolean = false,
        ) : DialogState {
            val dateError: Boolean
                get() = validFrom.isNotBlank() && LocalDate.Formats.ISO.parseOrNull(validFrom) == null

            val canSubmit: Boolean
                get() = amount.toDoubleOrNull()?.let { it.isFinite() && it > 0 } == true &&
                    !dateError
        }

        data object Loading : DialogState
    }
}

internal sealed interface StandingInstructionListEvent {
    data object NavigateBack : StandingInstructionListEvent
}

internal sealed interface StandingInstructionListAction {
    data object NavigateBack : StandingInstructionListAction
    data object OnRefresh : StandingInstructionListAction
    data object DismissDialog : StandingInstructionListAction
    data object DismissErrorDialog : StandingInstructionListAction
    data class OnRowClick(val rowData: StandingInstructionUi) : StandingInstructionListAction
    data class OnDeleteClick(val rowData: StandingInstructionUi) : StandingInstructionListAction
    data class OnEditClick(val rowData: StandingInstructionUi) : StandingInstructionListAction
    data class OnEditFieldChanged(val field: EditField, val value: String) : StandingInstructionListAction
    data class OnToggleDatePicker(val show: Boolean) : StandingInstructionListAction
    data object OnConfirmDelete : StandingInstructionListAction
    data object OnConfirmEdit : StandingInstructionListAction
}
