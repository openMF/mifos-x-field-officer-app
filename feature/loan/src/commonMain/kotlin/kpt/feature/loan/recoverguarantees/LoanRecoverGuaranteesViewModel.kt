/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.recoverguarantees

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
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.error.serverErrorMessage
import kpt.core.ui.components.ResultStatus

internal class LoanRecoverGuaranteesViewModel(
    repository: LoanRepository,
    private val commands: LoanCommandRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<
    LoanRecoverGuaranteesState,
    LoanRecoverGuaranteesEvent,
    LoanRecoverGuaranteesAction,
    >(
    LoanRecoverGuaranteesState(loanId = savedStateHandle.get<Int>(LOAN_ID_KEY) ?: -1),
) {

    private val stream = repository.loanStream(state.loanId, viewModelScope)

    val loan: StateFlow<ScreenState<LoanWithAssociations>> = stream.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, ScreenState.Loading)

    override fun handleAction(action: LoanRecoverGuaranteesAction) {
        when (action) {
            LoanRecoverGuaranteesAction.NavigateBack ->
                sendEvent(LoanRecoverGuaranteesEvent.NavigateBack)

            LoanRecoverGuaranteesAction.OnRetry -> stream.retry()

            LoanRecoverGuaranteesAction.RequestRecover -> {
                if (canRecover()) {
                    mutableStateFlow.value = state.copy(showConfirmDialog = true)
                }
            }

            LoanRecoverGuaranteesAction.DismissConfirm ->
                mutableStateFlow.value = state.copy(showConfirmDialog = false)

            LoanRecoverGuaranteesAction.ConfirmRecover -> recover()

            LoanRecoverGuaranteesAction.CloseDialog ->
                mutableStateFlow.value = state.copy(dialogState = null)
        }
    }

    private fun canRecover(): Boolean {
        val currentLoan = (loan.value as? ScreenState.Content)?.data
        return !state.isSubmitting && currentLoan?.status?.active == true
    }

    private fun recover() {
        if (!canRecover()) {
            mutableStateFlow.value = state.copy(showConfirmDialog = false)
            return
        }

        mutableStateFlow.value = state.copy(
            isSubmitting = true,
            showConfirmDialog = false,
            dialogState = null,
        )

        viewModelScope.launch {
            val dialogState = when (val result = commands.recoverLoanGuarantees(state.loanId)) {
                is MutationResult.Applied -> LoanRecoverGuaranteesState.DialogState.ShowStatusDialog(
                    status = ResultStatus.SUCCESS,
                )

                is MutationResult.Blocked -> LoanRecoverGuaranteesState.DialogState.ShowStatusDialog(
                    status = ResultStatus.FAILURE,
                    msg = if (result.reason == BlockReason.OFFLINE) OFFLINE_MSG else FAILED_MSG,
                )

                is MutationResult.Failed -> {
                    Logger.e(tag = TAG, throwable = result.cause) { "recoverGuarantees failed" }
                    LoanRecoverGuaranteesState.DialogState.ShowStatusDialog(
                        status = ResultStatus.FAILURE,
                        msg = result.cause.serverErrorMessage() ?: FAILED_MSG,
                    )
                }

                is MutationResult.Conflicted -> LoanRecoverGuaranteesState.DialogState.ShowStatusDialog(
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
        const val TAG = "LoanRecoverGuarantees"
        const val LOAN_ID_KEY = "loanId"
        const val OFFLINE_MSG = "No connection — guarantee recovery was not sent."
        const val FAILED_MSG = "Could not recover from guarantor."
    }
}

internal data class LoanRecoverGuaranteesState(
    val loanId: Int = -1,
    val isSubmitting: Boolean = false,
    val showConfirmDialog: Boolean = false,
    val dialogState: DialogState? = null,
) {
    sealed interface DialogState {
        data class ShowStatusDialog(val status: ResultStatus, val msg: String = "") : DialogState
    }
}

internal sealed interface LoanRecoverGuaranteesEvent {
    data object NavigateBack : LoanRecoverGuaranteesEvent
}

internal sealed interface LoanRecoverGuaranteesAction {
    data object NavigateBack : LoanRecoverGuaranteesAction
    data object OnRetry : LoanRecoverGuaranteesAction
    data object RequestRecover : LoanRecoverGuaranteesAction
    data object DismissConfirm : LoanRecoverGuaranteesAction
    data object ConfirmRecover : LoanRecoverGuaranteesAction
    data object CloseDialog : LoanRecoverGuaranteesAction
}
