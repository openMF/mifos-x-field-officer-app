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
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.emptyIfContent
import kpt.core.base.store.screen.mapContent
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.common.utils.DateFormatPattern
import kpt.core.data.standinginstruction.StandingInstructionCommandRepository
import kpt.core.data.standinginstruction.StandingInstructionRefresh
import kpt.core.data.standinginstruction.StandingInstructionRepository
import kpt.core.model.objects.error.serverErrorMessage
import kpt.core.model.standinginstruction.StandingInstructionAccountType
import kpt.core.model.standinginstruction.StandingInstructionUpdate
import kpt.core.model.utils.ApiDateFormatter
import kpt.feature.standinginstruction.list.StandingInstructionListState.DialogState
import kpt.feature.standinginstruction.navigation.StandingInstructionListRoute
import kpt.feature.standinginstruction.ui.StandingInstructionUi
import kpt.feature.standinginstruction.ui.toPlainAmount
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

    private val route = StandingInstructionListRoute(
        clientId = requireNotNull(savedStateHandle.get<Long>("clientId")),
        accountId = savedStateHandle.get<Long>("accountId"),
        accountType = savedStateHandle.get<Int>("accountType"),
        currencyCode = savedStateHandle.get<String>("currencyCode"),
        decimalPlaces = savedStateHandle.get<Int>("decimalPlaces") ?: 2,
    )

    private val accountType = route.accountType?.let { id ->
        requireNotNull(StandingInstructionAccountType.entries.firstOrNull { it.id == id }) {
            "Unknown standing instruction account type: $id"
        }
    }

    private val stream = repository.instructionsStream(
        clientId = route.clientId,
        accountId = route.accountId,
        accountType = accountType,
        scope = viewModelScope,
    )

    val instructions: StateFlow<ScreenState<List<StandingInstructionUi>>> = stream.state
        .mapContent { rows, _ -> rows.map { it.toUi(route.currencyCode, route.decimalPlaces) } }
        .emptyIfContent { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), ScreenState.Loading)

    override fun handleAction(action: StandingInstructionListAction) {
        if (state.dialogState == DialogState.Loading && action != StandingInstructionListAction.NavigateBack) return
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

            StandingInstructionListAction.DismissDialog -> mutableStateFlow.value = state.copy(dialogState = null)

            StandingInstructionListAction.OnConfirmDelete -> confirmDelete()
            StandingInstructionListAction.OnConfirmEdit -> confirmEdit()
        }
    }

    private fun confirmDelete() {
        val dialog = state.dialogState as? DialogState.ConfirmDelete ?: return
        submit {
            commands.deleteStandingInstruction(route.clientId, route.accountId, accountType, dialog.rowData.id)
        }
    }

    private fun confirmEdit() {
        val edit = state.dialogState as? DialogState.Edit ?: return
        if (!edit.canSubmit) return
        val payload = StandingInstructionUpdate(
            amount = edit.amount.normalizedAmount(),
            validFrom = edit.validFrom.ifBlank { null },
            dateFormat = DateFormatPattern.ISO.pattern,
            locale = ApiDateFormatter.LOCALE,
        )
        submit {
            commands.updateStandingInstruction(
                route.clientId,
                route.accountId,
                accountType,
                edit.rowData.id,
                payload,
            )
        }
    }

    private fun submit(command: suspend () -> MutationResult<StandingInstructionRefresh>) {
        mutableStateFlow.value = state.copy(dialogState = DialogState.Loading)
        viewModelScope.launch {
            try {
                mutableStateFlow.value = state.copy(dialogState = command().dialogAfterWrite())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                mutableStateFlow.value = state.copy(dialogState = writeError(error))
            } finally {
                if (state.dialogState == DialogState.Loading) {
                    mutableStateFlow.value = state.copy(dialogState = null)
                }
            }
        }
    }

    private fun MutationResult<StandingInstructionRefresh>.dialogAfterWrite(): DialogState? = when (this) {
        is MutationResult.Applied -> if (value == StandingInstructionRefresh.STALE) DialogState.Stale else null
        is MutationResult.Blocked -> DialogState.Error(offline = reason == BlockReason.OFFLINE)
        is MutationResult.Failed -> writeError(cause)
        is MutationResult.Conflicted -> DialogState.Error()
    }

    private fun writeError(error: Throwable): DialogState.Error {
        Logger.e(tag = TAG, throwable = error) { "Standing instruction change failed" }
        return DialogState.Error(serverMessage = error.serverErrorMessage())
    }

    private fun openEditor(row: StandingInstructionUi) {
        mutableStateFlow.value = state.copy(
            dialogState = DialogState.Edit(
                rowData = row,
                amount = row.rawAmount?.toPlainAmount().orEmpty(),
                decimalPlaces = route.decimalPlaces,
                validFrom = row.rawValidFrom.orEmpty(),
            ),
        )
    }

    private fun updateEditField(field: EditField, value: String) {
        val edit = state.dialogState as? DialogState.Edit ?: return
        val updated = when (field) {
            EditField.AMOUNT -> edit.copy(amount = value)
            EditField.VALID_FROM -> edit.copy(validFrom = value)
        }
        mutableStateFlow.value = state.copy(dialogState = updated)
    }

    private companion object {
        const val TAG = "StandingInstructionListViewModel"
        const val STATE_TIMEOUT_MS = 5_000L
    }
}

private val decimalAmount = Regex("[0-9]+(?:[.][0-9]+)?")

private fun String.normalizedAmount(): String {
    val text = trim()
    return when {
        text.startsWith('.') -> "0$text"
        text.endsWith('.') && text.count { it == '.' } == 1 -> text.dropLast(1)
        else -> text
    }
}

private fun String.isValidAmount(decimalPlaces: Int): Boolean {
    val text = normalizedAmount()
    val value = text.toDoubleOrNull() ?: return false
    val fraction = text.substringAfter('.', "")
    return value.isFinite() && value > 0 && decimalAmount.matches(text) && fraction.length <= decimalPlaces
}

internal enum class EditField {
    AMOUNT,
    VALID_FROM,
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
            val decimalPlaces: Int,
            val isDatePickerShown: Boolean = false,
        ) : DialogState {
            val amountError: Boolean
                get() = (amount.isNotEmpty() || rowData.rawAmount != null) && !amount.isValidAmount(decimalPlaces)

            val dateError: Boolean
                get() = validFrom.isNotBlank() && LocalDate.Formats.ISO.parseOrNull(validFrom) == null

            val canSubmit: Boolean
                get() = amount.isNotBlank() && !amountError && !dateError
        }

        data object Stale : DialogState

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
    data class OnRowClick(val rowData: StandingInstructionUi) : StandingInstructionListAction
    data class OnDeleteClick(val rowData: StandingInstructionUi) : StandingInstructionListAction
    data class OnEditClick(val rowData: StandingInstructionUi) : StandingInstructionListAction
    data class OnEditFieldChanged(val field: EditField, val value: String) : StandingInstructionListAction
    data class OnToggleDatePicker(val show: Boolean) : StandingInstructionListAction
    data object OnConfirmDelete : StandingInstructionListAction
    data object OnConfirmEdit : StandingInstructionListAction
}
