/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.closeasrescheduled

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.loan.LoanCommandRepository
import kpt.core.data.loan.LoanRepository
import kpt.core.model.loan.LoanCloseAsRescheduledRequestDto
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.error.serverErrorMessage
import kpt.core.model.utils.ApiDateFormatter
import kpt.core.ui.components.ResultStatus
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

internal class LoanCloseAsRescheduledViewModel(
    repository: LoanRepository,
    private val commands: LoanCommandRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<
    LoanCloseAsRescheduledState,
    LoanCloseAsRescheduledEvent,
    LoanCloseAsRescheduledAction,
    >(
    LoanCloseAsRescheduledState(loanId = savedStateHandle.get<Int>(LOAN_ID_KEY) ?: -1),
) {

    private val stream = repository.loanStream(state.loanId, viewModelScope)

    val loan: StateFlow<ScreenState<LoanWithAssociations>> = stream.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, ScreenState.Loading)

    override fun handleAction(action: LoanCloseAsRescheduledAction) {
        when (action) {
            LoanCloseAsRescheduledAction.NavigateBack ->
                sendEvent(LoanCloseAsRescheduledEvent.NavigateBack)

            LoanCloseAsRescheduledAction.OnRetry -> stream.retry()

            is LoanCloseAsRescheduledAction.UpdateDate ->
                mutableStateFlow.value = state.copy(transactionDate = action.millis)

            is LoanCloseAsRescheduledAction.UpdateDatePicker ->
                mutableStateFlow.value = state.copy(showDatePicker = action.open)

            is LoanCloseAsRescheduledAction.UpdateNote ->
                mutableStateFlow.value = state.copy(note = action.value)

            LoanCloseAsRescheduledAction.RequestClose -> {
                if (canClose()) {
                    mutableStateFlow.value = state.copy(showConfirmDialog = true)
                }
            }

            LoanCloseAsRescheduledAction.DismissConfirm ->
                mutableStateFlow.value = state.copy(showConfirmDialog = false)

            LoanCloseAsRescheduledAction.ConfirmClose -> closeAsRescheduled()

            LoanCloseAsRescheduledAction.CloseDialog ->
                mutableStateFlow.value = state.copy(dialogState = null)
        }
    }

    private fun canClose(): Boolean {
        val currentLoan = (loan.value as? ScreenState.Content)?.data
        return !state.isSubmitting &&
            currentLoan?.status?.active == true &&
            currentLoan.chargedOff != true
    }

    private fun closeAsRescheduled() {
        if (!canClose()) {
            mutableStateFlow.value = state.copy(showConfirmDialog = false)
            return
        }

        mutableStateFlow.value = state.copy(
            isSubmitting = true,
            showConfirmDialog = false,
            dialogState = null,
        )

        viewModelScope.launch {
            val request = LoanCloseAsRescheduledRequestDto(
                transactionDate = ApiDateFormatter.formatForApi(state.transactionDate),
                note = state.note.trim().takeIf { it.isNotEmpty() },
                locale = ApiDateFormatter.LOCALE,
                dateFormat = ApiDateFormatter.DATE_FORMAT,
            )

            val dialogState = when (val result = commands.closeLoanAsRescheduled(state.loanId, request)) {
                is MutationResult.Applied -> LoanCloseAsRescheduledState.DialogState.ShowStatusDialog(
                    status = ResultStatus.SUCCESS,
                )

                is MutationResult.Blocked -> LoanCloseAsRescheduledState.DialogState.ShowStatusDialog(
                    status = ResultStatus.FAILURE,
                    msg = if (result.reason == BlockReason.OFFLINE) OFFLINE_MSG else FAILED_MSG,
                )

                is MutationResult.Failed -> {
                    Logger.e(tag = TAG, throwable = result.cause) { "closeAsRescheduled failed" }
                    LoanCloseAsRescheduledState.DialogState.ShowStatusDialog(
                        status = ResultStatus.FAILURE,
                        msg = result.cause.serverErrorMessage() ?: FAILED_MSG,
                    )
                }

                is MutationResult.Conflicted -> LoanCloseAsRescheduledState.DialogState.ShowStatusDialog(
                    status = ResultStatus.FAILURE,
                    msg = FAILED_MSG,
                )
            }

            mutableStateFlow.value = state.copy(
                isSubmitting = false,
                dialogState = dialogState,
            )
        }
    }

    private companion object {
        const val TAG = "LoanCloseAsRescheduled"
        const val LOAN_ID_KEY = "loanId"
        const val OFFLINE_MSG = "No connection — loan closure was not sent."
        const val FAILED_MSG = "Could not close this loan as rescheduled."
    }
}

@OptIn(ExperimentalTime::class)
internal data class LoanCloseAsRescheduledState(
    val loanId: Int = -1,
    val transactionDate: Long = Clock.System.now().toEpochMilliseconds(),
    val note: String = "",
    val showDatePicker: Boolean = false,
    val isSubmitting: Boolean = false,
    val showConfirmDialog: Boolean = false,
    val dialogState: DialogState? = null,
) {
    sealed interface DialogState {
        data class ShowStatusDialog(val status: ResultStatus, val msg: String = "") : DialogState
    }
}

internal sealed interface LoanCloseAsRescheduledEvent {
    data object NavigateBack : LoanCloseAsRescheduledEvent
}

internal sealed interface LoanCloseAsRescheduledAction {
    data object NavigateBack : LoanCloseAsRescheduledAction
    data object OnRetry : LoanCloseAsRescheduledAction
    data class UpdateDate(val millis: Long) : LoanCloseAsRescheduledAction
    data class UpdateDatePicker(val open: Boolean) : LoanCloseAsRescheduledAction
    data class UpdateNote(val value: String) : LoanCloseAsRescheduledAction
    data object RequestClose : LoanCloseAsRescheduledAction
    data object DismissConfirm : LoanCloseAsRescheduledAction
    data object ConfirmClose : LoanCloseAsRescheduledAction
    data object CloseDialog : LoanCloseAsRescheduledAction
}
