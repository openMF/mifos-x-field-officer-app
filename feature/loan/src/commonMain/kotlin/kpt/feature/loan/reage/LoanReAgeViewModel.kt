/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.reage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.common.utils.DateHelper
import kpt.core.data.loan.LoanCommandRepository
import kpt.core.data.loan.LoanRepository
import kpt.core.model.objects.account.loan.RepaymentSchedule
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.account.loan.reage.LoanReAgePreviewRequest
import kpt.core.model.objects.account.loan.reage.LoanReAgeRequest
import kpt.core.model.objects.account.loan.reage.LoanReAgeTemplate
import kpt.core.model.objects.account.loan.reage.ReAgeInterestHandlingOption
import kpt.core.model.objects.account.loan.reage.ReAgeReasonOption
import kpt.core.model.objects.account.loan.reage.ReAgeTransactionBaseline
import kpt.core.model.objects.account.loan.reage.hasNewReAgeTransactionSince
import kpt.core.model.objects.account.loan.reage.reAgeTransactionBaseline
import kpt.core.model.objects.error.isClientRejectionError
import kpt.core.model.objects.error.serverErrorMessage
import kpt.core.model.utils.ApiDateFormatter
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Re-Age an active loan account (`MIFOSAC-691`).
 *
 * Reads dropdown options and business/start date defaults from [LoanRepository.reAgeTemplateStream]
 * and the loan's disbursement date / currency from [LoanRepository.loanStream]. Both preview
 * (`GET .../reage-preview`) and submission (`POST .../transactions?command=reAge`) run through
 * [LoanCommandRepository]; submission ingests the updated loan so the profile, schedule and
 * transaction streams refresh automatically.
 */
@OptIn(ExperimentalTime::class)
internal class LoanReAgeViewModel(
    repository: LoanRepository,
    private val commands: LoanCommandRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<LoanReAgeState, LoanReAgeEvent, LoanReAgeAction>(
    LoanReAgeState(
        loanId = savedStateHandle.get<Int>(LOAN_ID_KEY) ?: -1,
        loanContextLoaded = false,
    ),
) {

    private val templateStream = repository.reAgeTemplateStream(state.loanId, viewModelScope)
    private val loanStream = repository.loanStream(state.loanId, viewModelScope)
    private var lastReAgeBaseline: ReAgeTransactionBaseline? = null
    private var uncertainReAgeBaseline: ReAgeTransactionBaseline? = null

    /** Server options and defaults for the re-age form. */
    val template: StateFlow<ScreenState<LoanReAgeTemplate>> = combine(
        templateStream.state,
        loanStream.state,
        mutableStateFlow,
    ) { tplState, loanState, uiState ->
        if (uiState.dialogState is LoanReAgeState.DialogState.Submitted) {
            tplState
        } else {
            mergeTemplateAndLoanState(tplState, loanState)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), ScreenState.Loading)

    init {
        loanStream.state
            .onEach(::handleLoanStreamState)
            .launchIn(viewModelScope)

        loanStream.freshness
            .onEach { signal ->
                if (signal.lastError != null && state.dialogState is LoanReAgeState.DialogState.Submitted) {
                    mutableStateFlow.value = state.copy(refreshFailedAfterSubmit = true)
                }
            }
            .launchIn(viewModelScope)

        templateStream.state
            .filterIsInstance<ScreenState.Content<LoanReAgeTemplate>>()
            .onEach { content -> applyTemplateDefaults(content.data) }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: LoanReAgeAction) {
        when (action) {
            LoanReAgeAction.NavigateBack ->
                if (!state.isSubmitting && !state.isPreviewing) sendEvent(LoanReAgeEvent.NavigateBack)
            LoanReAgeAction.OnRetryTemplate -> {
                templateStream.retry()
                loanStream.retry()
            }
            LoanReAgeAction.OnRetryLoanRefresh -> retryLoanRefresh()
            LoanReAgeAction.CloseDialog -> mutableStateFlow.value = state.copy(
                dialogState = null,
                refreshFailedAfterSubmit = false,
            )
            LoanReAgeAction.DismissPreview -> mutableStateFlow.value = state.copy(previewSchedule = null)
            is LoanReAgeAction.OpenDatePicker ->
                mutableStateFlow.value = state.copy(showDatePicker = action.open)
            LoanReAgeAction.OnPreview -> requestPreview()
            LoanReAgeAction.OnSubmit -> validateAndSubmit()
            LoanReAgeAction.OnRetrySubmit -> retrySubmit()
            else -> handleFormInput(action)
        }
    }

    private fun retryLoanRefresh() {
        if (state.dialogState is LoanReAgeState.DialogState.Submitted) {
            mutableStateFlow.value = state.copy(refreshFailedAfterSubmit = false)
            loanStream.retry()
        }
    }

    private fun retrySubmit() {
        val failed = state.dialogState as? LoanReAgeState.DialogState.SubmitFailed
        if (failed?.retryable == true && !state.uncertainSubmitPendingReconcile) {
            state.draft?.let(::submit)
        }
    }

    private fun handleFormInput(action: LoanReAgeAction) {
        when (action) {
            is LoanReAgeAction.OnInstallmentsChanged -> onInstallmentsChanged(action.value)
            is LoanReAgeAction.OnFrequencyNumberChanged -> onFrequencyNumberChanged(action.value)
            is LoanReAgeAction.OnFrequencyTypeSelected -> onFrequencyTypeSelected(action.value)
            is LoanReAgeAction.OnStartDateChanged -> onStartDateChanged(action.millis)
            is LoanReAgeAction.OnInterestHandlingSelected ->
                mutableStateFlow.value = state.copy(
                    interestHandling = action.option,
                    interestHandlingEdited = true,
                )
            is LoanReAgeAction.OnReasonSelected ->
                mutableStateFlow.value = state.copy(reason = action.option)
            is LoanReAgeAction.OnExternalIdChanged -> onExternalIdChanged(action.value)
            is LoanReAgeAction.OnNoteChanged ->
                mutableStateFlow.value = state.copy(note = action.value)
            is LoanReAgeAction.OnTransactionAmountToggled -> onTransactionAmountToggled(action.enabled)
            is LoanReAgeAction.OnTransactionAmountChanged -> onTransactionAmountChanged(action.value)
            else -> Unit
        }
    }

    private fun handleLoanStreamState(loanState: ScreenState<LoanWithAssociations>) {
        when (loanState) {
            is ScreenState.Content -> applyLoanContext(loanState.data)
            is ScreenState.Error,
            is ScreenState.NoNetwork,
            -> if (state.dialogState is LoanReAgeState.DialogState.Submitted) {
                mutableStateFlow.value = state.copy(refreshFailedAfterSubmit = true)
            }
            else -> Unit
        }
    }

    private fun applyLoanContext(loan: LoanWithAssociations) {
        val disbursementMillis = loan.timeline?.actualDisbursementDate
            ?.filterNotNull()
            ?.toDateMillis()
        lastReAgeBaseline = loan.reAgeTransactionBaseline()
        val uncertainBaseline = uncertainReAgeBaseline
        val reconciledReAgeCommitted = state.uncertainSubmitPendingReconcile &&
            uncertainBaseline != null &&
            loan.hasNewReAgeTransactionSince(uncertainBaseline)
        val nextState = state.copy(
            disbursementDateMillis = disbursementMillis,
            loanContextLoaded = true,
            currencyCode = state.currencyCode ?: loan.currency?.code,
            decimalPlaces = state.decimalPlaces ?: loan.currency?.decimalPlaces,
        ).recomputeStartDateError()
        mutableStateFlow.value = if (reconciledReAgeCommitted) {
            uncertainReAgeBaseline = null
            nextState.copy(
                uncertainSubmitPendingReconcile = false,
                refreshFailedAfterSubmit = false,
                dialogState = LoanReAgeState.DialogState.Submitted,
            )
        } else {
            nextState
        }
    }

    private fun applyTemplateDefaults(tpl: LoanReAgeTemplate) {
        val suggestedDateMillis = tpl.calculatedStartDate.toDateMillis() ?: tpl.date.toDateMillis()
        val nextInterestHandling = if (!state.interestHandlingEdited) {
            tpl.reAgeInterestHandlingOptions.firstOrNull() ?: state.interestHandling
        } else {
            state.interestHandling
        }
        mutableStateFlow.value = state.copy(
            startDateMillis = if (!state.startDateEdited && suggestedDateMillis != null) {
                suggestedDateMillis
            } else {
                state.startDateMillis
            },
            interestHandling = nextInterestHandling,
            currencyCode = tpl.currency?.code ?: state.currencyCode,
            decimalPlaces = tpl.currency?.decimalPlaces ?: state.decimalPlaces,
        ).recomputeStartDateError()
    }

    private fun onInstallmentsChanged(value: String) {
        val next = state.copy(numberOfInstallments = value)
        mutableStateFlow.value = next.withFieldValidation(
            field = ReAgeField.NUMBER_OF_INSTALLMENTS,
            valid = value.isPositiveInt(),
        )
    }

    private fun onFrequencyNumberChanged(value: String) {
        val next = state.copy(frequencyNumber = value)
        mutableStateFlow.value = next.withFieldValidation(
            field = ReAgeField.FREQUENCY_NUMBER,
            valid = value.isPositiveInt(),
        )
    }

    private fun onFrequencyTypeSelected(value: String) {
        mutableStateFlow.value = state.copy(
            frequencyType = value,
            errors = state.errors - ReAgeField.FREQUENCY_TYPE,
        )
    }

    private fun onStartDateChanged(millis: Long) {
        mutableStateFlow.value = state.copy(
            startDateMillis = millis,
            startDateEdited = true,
        ).recomputeStartDateError()
    }

    private fun onExternalIdChanged(value: String) {
        val next = state.copy(externalId = value)
        mutableStateFlow.value = next.withFieldValidation(
            field = ReAgeField.EXTERNAL_ID,
            valid = value.trim().length <= MAX_EXTERNAL_ID_LENGTH,
        )
    }

    private fun onTransactionAmountToggled(enabled: Boolean) {
        mutableStateFlow.value = state.copy(
            addTransactionAmount = enabled,
            transactionAmount = if (enabled) state.transactionAmount else "",
            errors = state.errors - ReAgeField.TRANSACTION_AMOUNT,
        )
    }

    private fun onTransactionAmountChanged(value: String) {
        val next = state.copy(transactionAmount = value)
        mutableStateFlow.value = next.withFieldValidation(
            field = ReAgeField.TRANSACTION_AMOUNT,
            valid = !next.addTransactionAmount || value.isPositiveDouble(),
        )
    }

    private fun requestPreview() {
        val previewErrors = state.previewValidationErrors()
        val ready = state.loanContextLoaded && !state.isPreviewing && !state.isSubmitting
        val request = if (ready && previewErrors.isEmpty()) {
            buildPreviewRequest()
        } else {
            if (previewErrors.isNotEmpty()) {
                mutableStateFlow.value = state.copy(errors = state.errors + previewErrors)
            }
            null
        }
        if (request != null) {
            fetchPreview(request)
        }
    }

    private fun fetchPreview(request: LoanReAgePreviewRequest) {
        mutableStateFlow.value = state.copy(isPreviewing = true, dialogState = null)

        viewModelScope.launch {
            val result = commands.previewLoanReAge(state.loanId, request)
            if (buildPreviewRequest() != request) {
                mutableStateFlow.value = state.copy(isPreviewing = false)
            } else {
                when (result) {
                    is MutationResult.Applied -> mutableStateFlow.value = state.copy(
                        isPreviewing = false,
                        previewSchedule = result.value,
                    )

                    is MutationResult.Blocked -> mutableStateFlow.value = state.copy(
                        isPreviewing = false,
                        dialogState = LoanReAgeState.DialogState.PreviewFailed(
                            if (result.reason == BlockReason.OFFLINE) OFFLINE_PREVIEW_MSG else PREVIEW_FAILED_MSG,
                        ),
                    )

                    is MutationResult.Failed -> {
                        Logger.e(tag = TAG, throwable = result.cause) { "re-age preview failed" }
                        mutableStateFlow.value = state.copy(
                            isPreviewing = false,
                            dialogState = LoanReAgeState.DialogState.PreviewFailed(
                                result.cause.serverErrorMessage() ?: PREVIEW_FAILED_MSG,
                            ),
                        )
                    }

                    is MutationResult.Conflicted -> mutableStateFlow.value = state.copy(
                        isPreviewing = false,
                        dialogState = LoanReAgeState.DialogState.PreviewFailed(PREVIEW_FAILED_MSG),
                    )
                }
            }
        }
    }

    private fun validateAndSubmit() {
        val allErrors = state.allValidationErrors()
        val canSubmit = state.loanContextLoaded &&
            !state.uncertainSubmitPendingReconcile &&
            !state.isSubmitting &&
            !state.isPreviewing
        if (canSubmit) {
            if (allErrors.isNotEmpty()) {
                mutableStateFlow.value = state.copy(errors = allErrors)
            } else {
                buildDraft()?.let(::submit)
            }
        }
    }

    private fun submit(draft: ReAgeDraft) {
        if (state.isSubmitting || state.uncertainSubmitPendingReconcile) return
        val attemptBaseline = lastReAgeBaseline
        mutableStateFlow.value = state.copy(isSubmitting = true, draft = draft, dialogState = null)

        viewModelScope.launch {
            val request = LoanReAgeRequest(
                numberOfInstallments = draft.numberOfInstallments,
                frequencyNumber = draft.frequencyNumber,
                frequencyType = draft.frequencyType,
                startDate = ApiDateFormatter.formatForApi(draft.startDateMillis.toUtcLocalDate()),
                dateFormat = ApiDateFormatter.DATE_FORMAT,
                locale = ApiDateFormatter.LOCALE,
                reAgeInterestHandling = draft.interestHandlingId,
                reasonCodeValueId = draft.reasonId,
                externalId = draft.externalId,
                note = draft.note,
                transactionAmount = draft.transactionAmount,
            )

            when (val result = commands.reAgeLoan(state.loanId, request)) {
                is MutationResult.Applied -> {
                    uncertainReAgeBaseline = null
                    mutableStateFlow.value = state.copy(
                        isSubmitting = false,
                        uncertainSubmitPendingReconcile = false,
                        refreshFailedAfterSubmit = false,
                        dialogState = LoanReAgeState.DialogState.Submitted,
                    )
                    loanStream.retry()
                }

                is MutationResult.Blocked -> mutableStateFlow.value = state.copy(
                    isSubmitting = false,
                    dialogState = LoanReAgeState.DialogState.SubmitFailed(
                        msg = if (result.reason == BlockReason.OFFLINE) OFFLINE_SUBMIT_MSG else SUBMIT_FAILED_MSG,
                        retryable = true,
                    ),
                )

                is MutationResult.Failed -> {
                    Logger.e(tag = TAG, throwable = result.cause) { "re-age submit failed" }
                    val confirmedNoWrite = result.rolledBack || result.cause.isClientRejectionError()
                    if (confirmedNoWrite) {
                        mutableStateFlow.value = state.copy(
                            isSubmitting = false,
                            dialogState = LoanReAgeState.DialogState.SubmitFailed(
                                msg = result.cause.serverErrorMessage() ?: SUBMIT_FAILED_MSG,
                                retryable = true,
                            ),
                        )
                    } else {
                        uncertainReAgeBaseline = attemptBaseline
                        mutableStateFlow.value = state.copy(
                            isSubmitting = false,
                            uncertainSubmitPendingReconcile = true,
                            dialogState = LoanReAgeState.DialogState.SubmitFailed(
                                msg = uncertainSubmitMessage(result.cause),
                                retryable = false,
                            ),
                        )
                        loanStream.retry()
                    }
                }

                is MutationResult.Conflicted -> mutableStateFlow.value = state.copy(
                    isSubmitting = false,
                    dialogState = LoanReAgeState.DialogState.SubmitFailed(
                        msg = SUBMIT_FAILED_MSG,
                        retryable = false,
                    ),
                )
            }
        }
    }

    private fun buildPreviewRequest(): LoanReAgePreviewRequest? {
        val installments = state.numberOfInstallments.trim().toIntOrNull()
        val frequencyNum = state.frequencyNumber.trim().toIntOrNull()
        val freqType = state.frequencyType
        val startMillis = state.startDateMillis
        if (installments == null || frequencyNum == null) return null
        return if (freqType != null && startMillis != null) {
            LoanReAgePreviewRequest(
                numberOfInstallments = installments,
                frequencyNumber = frequencyNum,
                frequencyType = freqType,
                startDate = ApiDateFormatter.formatForApi(startMillis.toUtcLocalDate()),
                dateFormat = ApiDateFormatter.DATE_FORMAT,
                locale = ApiDateFormatter.LOCALE,
                reAgeInterestHandling = state.interestHandling?.id,
            )
        } else {
            null
        }
    }

    private fun buildDraft(): ReAgeDraft? {
        val preview = buildPreviewRequest()
        val txAmount = if (state.addTransactionAmount) {
            state.transactionAmount.trim().toDoubleOrNull()
        } else {
            null
        }
        val txValid = !state.addTransactionAmount || txAmount != null
        return if (preview != null && txValid) {
            ReAgeDraft(
                numberOfInstallments = preview.numberOfInstallments,
                frequencyNumber = preview.frequencyNumber,
                frequencyType = preview.frequencyType,
                startDateMillis = state.startDateMillis ?: 0L,
                interestHandlingId = state.interestHandling?.id,
                reasonId = state.reason?.id,
                externalId = state.externalId.trim().takeIf { it.isNotEmpty() },
                note = state.note.trim().takeIf { it.isNotEmpty() },
                transactionAmount = txAmount,
            )
        } else {
            null
        }
    }

    private companion object {
        const val TAG = "LoanReAge"
        const val LOAN_ID_KEY = "loanId"
        const val STATE_TIMEOUT_MS = 5_000L
        const val MAX_EXTERNAL_ID_LENGTH = 100

        const val OFFLINE_PREVIEW_MSG = "No connection — the preview schedule is calculated on the server."
        const val PREVIEW_FAILED_MSG = "Could not load the re-age schedule preview."
        const val OFFLINE_SUBMIT_MSG = "No connection — the loan was not re-aged."
        const val SUBMIT_FAILED_MSG = "Could not re-age this loan."
    }
}

private const val UNCERTAIN_SUBMIT_MSG =
    "Connection was lost before confirmation. Check the updated loan schedule before submitting again."
private const val UNCERTAIN_SUBMIT_NOTE =
    "Unable to confirm whether the re-age was applied. Check the loan schedule before submitting again."

private fun uncertainSubmitMessage(cause: Throwable): String {
    val serverMsg = cause.serverErrorMessage()
    return if (serverMsg != null) "$serverMsg\n$UNCERTAIN_SUBMIT_NOTE" else UNCERTAIN_SUBMIT_MSG
}

private fun mergeTemplateAndLoanState(
    templateState: ScreenState<LoanReAgeTemplate>,
    loanState: ScreenState<LoanWithAssociations>,
): ScreenState<LoanReAgeTemplate> =
    if (templateState !is ScreenState.Content) {
        templateState
    } else {
        when (loanState) {
            is ScreenState.Content -> templateState
            ScreenState.Loading -> ScreenState.Loading
            ScreenState.Empty -> ScreenState.Empty
            is ScreenState.NoNetwork -> loanState
            ScreenState.Unauthenticated -> ScreenState.Unauthenticated
            is ScreenState.Error -> loanState
        }
    }

private fun String.isPositiveInt(): Boolean = trim().toIntOrNull()?.let { it > 0 } == true

private fun String.isPositiveDouble(): Boolean =
    trim().toDoubleOrNull()?.let { it > 0.0 && it.isFinite() } == true

@OptIn(ExperimentalTime::class)
private fun List<Int>.toDateMillis(): Long? =
    takeIf { it.size >= DATE_PARTS_COUNT }?.let(DateHelper::getDateAsLongFromList)

private fun Long.toUtcLocalDate() = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date

private fun LoanReAgeState.withFieldValidation(field: ReAgeField, valid: Boolean): LoanReAgeState =
    copy(errors = if (valid) errors - field else errors + field)

private fun LoanReAgeState.recomputeStartDateError(): LoanReAgeState {
    val error = startDateValidationError()
    return copy(
        startDateError = error,
        errors = if (error == null) errors - ReAgeField.START_DATE else errors + ReAgeField.START_DATE,
    )
}

internal fun LoanReAgeState.startDateValidationError(): StartDateError? {
    val startMillis = startDateMillis
    val minMillis = disbursementDateMillis
    return when {
        startMillis == null -> StartDateError.REQUIRED
        minMillis != null && startMillis.toUtcLocalDate() < minMillis.toUtcLocalDate() ->
            StartDateError.BEFORE_DISBURSEMENT
        else -> null
    }
}

internal fun LoanReAgeState.previewValidationErrors(): Set<ReAgeField> = buildSet {
    if (!numberOfInstallments.isPositiveInt()) add(ReAgeField.NUMBER_OF_INSTALLMENTS)
    if (!frequencyNumber.isPositiveInt()) add(ReAgeField.FREQUENCY_NUMBER)
    if (frequencyType.isNullOrBlank()) add(ReAgeField.FREQUENCY_TYPE)
    if (startDateValidationError() != null) add(ReAgeField.START_DATE)
}

internal fun LoanReAgeState.allValidationErrors(): Set<ReAgeField> = buildSet {
    addAll(previewValidationErrors())
    if (externalId.trim().length > MAX_EXTERNAL_ID_CHARS) add(ReAgeField.EXTERNAL_ID)
    if (addTransactionAmount && !transactionAmount.isPositiveDouble()) add(ReAgeField.TRANSACTION_AMOUNT)
}

private const val DATE_PARTS_COUNT = 3
private const val MAX_EXTERNAL_ID_CHARS = 100

/** Validated form snapshot so retry submits the exact payload the user confirmed. */
internal data class ReAgeDraft(
    val numberOfInstallments: Int,
    val frequencyNumber: Int,
    val frequencyType: String,
    val startDateMillis: Long,
    val interestHandlingId: String?,
    val reasonId: Int?,
    val externalId: String?,
    val note: String?,
    val transactionAmount: Double?,
)

/** Every field that can carry a validation error. */
internal enum class ReAgeField {
    NUMBER_OF_INSTALLMENTS,
    FREQUENCY_NUMBER,
    FREQUENCY_TYPE,
    START_DATE,
    EXTERNAL_ID,
    TRANSACTION_AMOUNT,
}

/** Specific start date failure reason so the UI shows actionable copy. */
internal enum class StartDateError {
    REQUIRED,
    BEFORE_DISBURSEMENT,
}

@OptIn(ExperimentalTime::class)
internal data class LoanReAgeState(
    val loanId: Int = -1,
    val numberOfInstallments: String = "1",
    val frequencyNumber: String = "1",
    val frequencyType: String? = null,
    val startDateMillis: Long? = Clock.System.now()
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date
        .atStartOfDayIn(TimeZone.UTC)
        .toEpochMilliseconds(),
    val startDateEdited: Boolean = false,
    val disbursementDateMillis: Long? = null,
    val loanContextLoaded: Boolean = true,
    val interestHandling: ReAgeInterestHandlingOption? = null,
    val interestHandlingEdited: Boolean = false,
    val reason: ReAgeReasonOption? = null,
    val externalId: String = "",
    val note: String = "",
    val addTransactionAmount: Boolean = false,
    val transactionAmount: String = "",
    val currencyCode: String? = null,
    val decimalPlaces: Int? = null,
    val errors: Set<ReAgeField> = emptySet(),
    val startDateError: StartDateError? = null,
    val showDatePicker: Boolean = false,
    val isPreviewing: Boolean = false,
    val isSubmitting: Boolean = false,
    val previewSchedule: RepaymentSchedule? = null,
    val draft: ReAgeDraft? = null,
    val refreshFailedAfterSubmit: Boolean = false,
    val uncertainSubmitPendingReconcile: Boolean = false,
    val dialogState: DialogState? = null,
) {
    /** True when the four mandatory fields required for a schedule preview are valid. */
    val isPreviewValid: Boolean
        get() = loanContextLoaded && previewValidationErrors().isEmpty()

    /** True when all required validations (including optional enabled transaction amount) pass. */
    val isFormValid: Boolean
        get() = loanContextLoaded && !uncertainSubmitPendingReconcile && allValidationErrors().isEmpty()

    sealed interface DialogState {
        data object Submitted : DialogState
        data class PreviewFailed(val msg: String) : DialogState
        data class SubmitFailed(val msg: String, val retryable: Boolean = true) : DialogState
    }
}

internal sealed interface LoanReAgeEvent {
    data object NavigateBack : LoanReAgeEvent
}

internal sealed interface LoanReAgeAction {
    data object NavigateBack : LoanReAgeAction
    data object OnRetryTemplate : LoanReAgeAction
    data object CloseDialog : LoanReAgeAction
    data object DismissPreview : LoanReAgeAction
    data class OpenDatePicker(val open: Boolean) : LoanReAgeAction
    data class OnInstallmentsChanged(val value: String) : LoanReAgeAction
    data class OnFrequencyNumberChanged(val value: String) : LoanReAgeAction
    data class OnFrequencyTypeSelected(val value: String) : LoanReAgeAction
    data class OnStartDateChanged(val millis: Long) : LoanReAgeAction
    data class OnInterestHandlingSelected(val option: ReAgeInterestHandlingOption?) : LoanReAgeAction
    data class OnReasonSelected(val option: ReAgeReasonOption?) : LoanReAgeAction
    data class OnExternalIdChanged(val value: String) : LoanReAgeAction
    data class OnNoteChanged(val value: String) : LoanReAgeAction
    data class OnTransactionAmountToggled(val enabled: Boolean) : LoanReAgeAction
    data class OnTransactionAmountChanged(val value: String) : LoanReAgeAction
    data object OnPreview : LoanReAgeAction
    data object OnSubmit : LoanReAgeAction
    data object OnRetrySubmit : LoanReAgeAction
    data object OnRetryLoanRefresh : LoanReAgeAction
}
