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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.effects.EventsEffect
import kpt.core.base.ui.screen.ScreenContent
import kpt.core.designsystem.fieldofficer.component.AppButton
import kpt.core.designsystem.fieldofficer.component.AppDatePickerTextField
import kpt.core.designsystem.fieldofficer.component.AppOutlinedButton
import kpt.core.designsystem.fieldofficer.component.AppOutlinedTextField
import kpt.core.designsystem.fieldofficer.component.AppScaffold
import kpt.core.designsystem.fieldofficer.component.AppTextFieldDropdown
import kpt.core.designsystem.theme.AppTypography
import kpt.core.designsystem.theme.DesignToken
import kpt.core.model.objects.account.loan.RepaymentSchedule
import kpt.core.model.objects.account.loan.reage.LoanReAgeTemplate
import kpt.core.ui.components.AppStatusDialog
import kpt.core.ui.components.ResultStatus
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loan_back
import kpt.feature.loan.generated.resources.feature_loan_cancel
import kpt.feature.loan.generated.resources.feature_loan_dialog_continue
import kpt.feature.loan.generated.resources.feature_loan_external_id
import kpt.feature.loan.generated.resources.feature_loan_reage_error_external_id_length
import kpt.feature.loan.generated.resources.feature_loan_reage_error_frequency_type
import kpt.feature.loan.generated.resources.feature_loan_reage_error_positive_integer
import kpt.feature.loan.generated.resources.feature_loan_reage_error_start_date
import kpt.feature.loan.generated.resources.feature_loan_reage_error_start_date_before_disbursement
import kpt.feature.loan.generated.resources.feature_loan_reage_error_transaction_amount
import kpt.feature.loan.generated.resources.feature_loan_reage_failed_title
import kpt.feature.loan.generated.resources.feature_loan_reage_frequency_number
import kpt.feature.loan.generated.resources.feature_loan_reage_frequency_type
import kpt.feature.loan.generated.resources.feature_loan_reage_interest_handling
import kpt.feature.loan.generated.resources.feature_loan_reage_note
import kpt.feature.loan.generated.resources.feature_loan_reage_number_of_installments
import kpt.feature.loan.generated.resources.feature_loan_reage_option_none
import kpt.feature.loan.generated.resources.feature_loan_reage_preview
import kpt.feature.loan.generated.resources.feature_loan_reage_preview_failed_title
import kpt.feature.loan.generated.resources.feature_loan_reage_preview_title
import kpt.feature.loan.generated.resources.feature_loan_reage_reason
import kpt.feature.loan.generated.resources.feature_loan_reage_retry_refresh
import kpt.feature.loan.generated.resources.feature_loan_reage_start_date
import kpt.feature.loan.generated.resources.feature_loan_reage_success_message
import kpt.feature.loan.generated.resources.feature_loan_reage_success_message_refresh_failed
import kpt.feature.loan.generated.resources.feature_loan_reage_success_title
import kpt.feature.loan.generated.resources.feature_loan_reage_title
import kpt.feature.loan.generated.resources.feature_loan_reage_transaction_amount
import kpt.feature.loan.generated.resources.feature_loan_reage_transaction_amount_toggle
import kpt.feature.loan.generated.resources.feature_loan_retry
import kpt.feature.loan.generated.resources.feature_loan_select_date
import kpt.feature.loan.generated.resources.feature_loan_submit
import kpt.feature.loan.schedule.ScheduleTable
import kpt.feature.loan.schedule.toScheduleTable
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Re-Age screen for an active loan account (`MIFOSAC-691`).
 *
 * Collects the re-aging parameters, previews the resulting repayment schedule on demand, and
 * submits the `reAge` command through [LoanReAgeViewModel].
 */
@Composable
internal fun LoanReAgeScreen(
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoanReAgeViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val template by viewModel.template.collectAsStateWithLifecycle()

    EventsEffect(viewModel.eventFlow) { event ->
        when (event) {
            LoanReAgeEvent.NavigateBack -> onBackPressed()
        }
    }

    LoanReAgeContent(
        state = state,
        template = template,
        onAction = remember(viewModel) { { viewModel.trySendAction(it) } },
        modifier = modifier,
    )
}

/** Stateless half — rendered in tests and previews without Koin. */
@Composable
internal fun LoanReAgeContent(
    state: LoanReAgeState,
    template: ScreenState<LoanReAgeTemplate>,
    onAction: (LoanReAgeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val busy = state.isSubmitting || state.isPreviewing
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = busy,
        onBackCompleted = { onAction(LoanReAgeAction.NavigateBack) },
    )

    AppScaffold(
        title = stringResource(Res.string.feature_loan_reage_title),
        onBackPressed = { onAction(LoanReAgeAction.NavigateBack) },
        modifier = modifier.testTag(LoanReAgeTestTags.SCREEN),
    ) { padding ->
        ScreenContent(
            state = template,
            onRetry = { onAction(LoanReAgeAction.OnRetryTemplate) },
            modifier = Modifier.fillMaxSize().padding(padding).testTag(LoanReAgeTestTags.CONTENT),
        ) { tpl, _ ->
            ReAgeForm(
                state = state,
                template = tpl,
                onAction = onAction,
            )
        }
    }

    state.previewSchedule?.let { schedule ->
        ReAgePreviewDialog(
            schedule = schedule,
            currencyCode = schedule.currency?.code ?: state.currencyCode.orEmpty(),
            decimalPlaces = schedule.currency?.decimalPlaces ?: state.decimalPlaces ?: DEFAULT_DECIMALS,
            onDismiss = { onAction(LoanReAgeAction.DismissPreview) },
        )
    }

    ReAgeDialogHost(
        dialog = state.dialogState,
        refreshFailedAfterSubmit = state.refreshFailedAfterSubmit,
        onAction = onAction,
    )
}

@Composable
private fun ReAgeForm(
    state: LoanReAgeState,
    template: LoanReAgeTemplate,
    onAction: (LoanReAgeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = KptTheme.spacing.md)
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(KptTheme.spacing.md))

        ReAgeRequiredFields(state = state, template = template, onAction = onAction)

        Spacer(Modifier.height(KptTheme.spacing.md))

        ReAgeOptionalFields(state = state, template = template, onAction = onAction)

        Spacer(Modifier.height(KptTheme.spacing.md))

        ReAgeActionButtons(state = state, onAction = onAction)

        Spacer(Modifier.height(KptTheme.spacing.md))
    }

    if (state.showDatePicker) {
        ReAgeStartDatePicker(
            initialMillis = state.startDateMillis,
            minDisbursementMillis = state.disbursementDateMillis,
            onDateSelected = { onAction(LoanReAgeAction.OnStartDateChanged(it)) },
            onDismiss = { onAction(LoanReAgeAction.OpenDatePicker(false)) },
        )
    }
}

@Composable
private fun ReAgeRequiredFields(
    state: LoanReAgeState,
    template: LoanReAgeTemplate,
    onAction: (LoanReAgeAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md)) {
        AppOutlinedTextField(
            value = state.numberOfInstallments,
            onValueChange = { onAction(LoanReAgeAction.OnInstallmentsChanged(it)) },
            label = stringResource(Res.string.feature_loan_reage_number_of_installments),
            keyboardType = KeyboardType.Number,
            isError = ReAgeField.NUMBER_OF_INSTALLMENTS in state.errors,
            errorText = state.errorFor(ReAgeField.NUMBER_OF_INSTALLMENTS),
            modifier = Modifier.fillMaxWidth().testTag(LoanReAgeTestTags.INSTALLMENTS),
        )

        AppOutlinedTextField(
            value = state.frequencyNumber,
            onValueChange = { onAction(LoanReAgeAction.OnFrequencyNumberChanged(it)) },
            label = stringResource(Res.string.feature_loan_reage_frequency_number),
            keyboardType = KeyboardType.Number,
            isError = ReAgeField.FREQUENCY_NUMBER in state.errors,
            errorText = state.errorFor(ReAgeField.FREQUENCY_NUMBER),
            modifier = Modifier.fillMaxWidth().testTag(LoanReAgeTestTags.FREQUENCY_NUMBER),
        )

        AppTextFieldDropdown(
            value = state.frequencyType.orEmpty(),
            onOptionSelected = { index, _ ->
                template.periodFrequencyOptions.getOrNull(index)
                    ?.let { onAction(LoanReAgeAction.OnFrequencyTypeSelected(it)) }
            },
            options = template.periodFrequencyOptions,
            label = stringResource(Res.string.feature_loan_reage_frequency_type),
            readOnly = true,
            errorMessage = state.errorFor(ReAgeField.FREQUENCY_TYPE),
            modifier = Modifier.fillMaxWidth().testTag(LoanReAgeTestTags.FREQUENCY_TYPE),
        )

        AppDatePickerTextField(
            value = state.startDateMillis?.let(::formatUtcDate).orEmpty(),
            label = stringResource(Res.string.feature_loan_reage_start_date),
            errorMessage = state.errorFor(ReAgeField.START_DATE),
            openDatePicker = { onAction(LoanReAgeAction.OpenDatePicker(true)) },
            modifier = Modifier.fillMaxWidth().testTag(LoanReAgeTestTags.START_DATE),
        )
    }
}

@Composable
private fun ReAgeOptionalFields(
    state: LoanReAgeState,
    template: LoanReAgeTemplate,
    onAction: (LoanReAgeAction) -> Unit,
) {
    val noneLabel = stringResource(Res.string.feature_loan_reage_option_none)
    Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md)) {
        AppTextFieldDropdown(
            value = state.interestHandling?.value.orEmpty(),
            onOptionSelected = { index, _ ->
                val selected = if (index == 0) {
                    null
                } else {
                    template.reAgeInterestHandlingOptions.getOrNull(index - 1)
                }
                onAction(LoanReAgeAction.OnInterestHandlingSelected(selected))
            },
            options = if (template.reAgeInterestHandlingOptions.isEmpty()) {
                emptyList()
            } else {
                listOf(noneLabel) + template.reAgeInterestHandlingOptions.map { it.value }
            },
            label = stringResource(Res.string.feature_loan_reage_interest_handling),
            readOnly = true,
            modifier = Modifier.fillMaxWidth().testTag(LoanReAgeTestTags.INTEREST_HANDLING),
        )

        AppTextFieldDropdown(
            value = state.reason?.name.orEmpty(),
            onOptionSelected = { index, _ ->
                val selected = if (index == 0) {
                    null
                } else {
                    template.reAgeReasonOptions.getOrNull(index - 1)
                }
                onAction(LoanReAgeAction.OnReasonSelected(selected))
            },
            options = if (template.reAgeReasonOptions.isEmpty()) {
                emptyList()
            } else {
                listOf(noneLabel) + template.reAgeReasonOptions.map { it.name }
            },
            label = stringResource(Res.string.feature_loan_reage_reason),
            readOnly = true,
            modifier = Modifier.fillMaxWidth().testTag(LoanReAgeTestTags.REASON),
        )

        AppOutlinedTextField(
            value = state.externalId,
            onValueChange = { onAction(LoanReAgeAction.OnExternalIdChanged(it)) },
            label = stringResource(Res.string.feature_loan_external_id),
            isError = ReAgeField.EXTERNAL_ID in state.errors,
            errorText = state.errorFor(ReAgeField.EXTERNAL_ID),
            modifier = Modifier.fillMaxWidth().testTag(LoanReAgeTestTags.EXTERNAL_ID),
        )

        AppOutlinedTextField(
            value = state.note,
            onValueChange = { onAction(LoanReAgeAction.OnNoteChanged(it)) },
            label = stringResource(Res.string.feature_loan_reage_note),
            singleLine = false,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth().testTag(LoanReAgeTestTags.NOTE),
        )

        TransactionAmountToggleRow(
            checked = state.addTransactionAmount,
            onToggle = { onAction(LoanReAgeAction.OnTransactionAmountToggled(it)) },
        )

        if (state.addTransactionAmount) {
            AppOutlinedTextField(
                value = state.transactionAmount,
                onValueChange = { onAction(LoanReAgeAction.OnTransactionAmountChanged(it)) },
                label = stringResource(Res.string.feature_loan_reage_transaction_amount),
                keyboardType = KeyboardType.Decimal,
                isError = ReAgeField.TRANSACTION_AMOUNT in state.errors,
                errorText = state.errorFor(ReAgeField.TRANSACTION_AMOUNT),
                trailingIcon = state.currencyCode?.takeIf { it.isNotBlank() }?.let { code ->
                    {
                        Text(
                            text = code,
                            style = AppTypography.labelMedium,
                            color = KptTheme.colorScheme.secondary,
                            modifier = Modifier.padding(end = KptTheme.spacing.sm),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag(LoanReAgeTestTags.TRANSACTION_AMOUNT),
            )
        }
    }
}

@Composable
private fun TransactionAmountToggleRow(
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onToggle,
            )
            .padding(vertical = KptTheme.spacing.xs)
            .testTag(LoanReAgeTestTags.TRANSACTION_AMOUNT_TOGGLE),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) {
        Switch(checked = checked, onCheckedChange = null)
        Text(
            text = stringResource(Res.string.feature_loan_reage_transaction_amount_toggle),
            style = AppTypography.labelLarge,
        )
    }
}

@Composable
private fun ReAgeActionButtons(
    state: LoanReAgeState,
    onAction: (LoanReAgeAction) -> Unit,
) {
    val busy = state.isPreviewing || state.isSubmitting
    Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
        ) {
            AppOutlinedButton(
                onClick = { onAction(LoanReAgeAction.OnPreview) },
                enabled = state.isPreviewValid && !busy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(DesignToken.spacing.dp44)
                    .testTag(LoanReAgeTestTags.PREVIEW),
            ) {
                if (state.isPreviewing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(KptTheme.spacing.md),
                        strokeWidth = DesignToken.strokes.dp2,
                    )
                } else {
                    Text(text = stringResource(Res.string.feature_loan_reage_preview))
                }
            }

            AppButton(
                onClick = { onAction(LoanReAgeAction.OnSubmit) },
                enabled = state.isFormValid && !busy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(DesignToken.spacing.dp44)
                    .testTag(LoanReAgeTestTags.SUBMIT),
            ) {
                Text(text = stringResource(Res.string.feature_loan_submit))
            }
        }

        AppOutlinedButton(
            onClick = { onAction(LoanReAgeAction.NavigateBack) },
            enabled = !busy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(DesignToken.spacing.dp44)
                .testTag(LoanReAgeTestTags.CANCEL),
        ) {
            Text(text = stringResource(Res.string.feature_loan_cancel))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
private fun ReAgeStartDatePicker(
    initialMillis: Long?,
    minDisbursementMillis: Long?,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val minDate = remember(minDisbursementMillis) {
        minDisbursementMillis?.let {
            Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date
        }
    }
    val selectableDates = remember(minDate) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val min = minDate ?: return true
                val candidate = Instant.fromEpochMilliseconds(utcTimeMillis)
                    .toLocalDateTime(TimeZone.UTC)
                    .date
                return candidate >= min
            }
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        selectableDates = selectableDates,
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let(onDateSelected)
                    onDismiss()
                },
            ) { Text(stringResource(Res.string.feature_loan_select_date)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.feature_loan_cancel))
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
private fun ReAgePreviewDialog(
    schedule: RepaymentSchedule,
    currencyCode: String,
    decimalPlaces: Int,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = DesignToken.shapes.medium,
            color = KptTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(PREVIEW_WIDTH_FRACTION)
                .fillMaxHeight(PREVIEW_HEIGHT_FRACTION)
                .testTag(LoanReAgeTestTags.PREVIEW_DIALOG),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(KptTheme.spacing.md),
            ) {
                Text(
                    text = stringResource(Res.string.feature_loan_reage_preview_title),
                    style = AppTypography.titleMediumEmphasized,
                )

                Spacer(Modifier.height(KptTheme.spacing.sm))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    ScheduleTable(schedule.toScheduleTable(currencyCode, decimalPlaces))
                }

                Spacer(Modifier.height(KptTheme.spacing.sm))

                AppButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(DesignToken.spacing.dp44)
                        .testTag(LoanReAgeTestTags.PREVIEW_BACK),
                ) {
                    Text(text = stringResource(Res.string.feature_loan_back))
                }
            }
        }
    }
}

@Composable
private fun ReAgeDialogHost(
    dialog: LoanReAgeState.DialogState?,
    refreshFailedAfterSubmit: Boolean,
    onAction: (LoanReAgeAction) -> Unit,
) {
    when (dialog) {
        null -> Unit
        LoanReAgeState.DialogState.Submitted -> SubmittedStatusDialog(
            refreshFailedAfterSubmit = refreshFailedAfterSubmit,
            onAction = onAction,
        )

        is LoanReAgeState.DialogState.PreviewFailed -> AppStatusDialog(
            status = ResultStatus.FAILURE,
            btnText = stringResource(Res.string.feature_loan_dialog_continue),
            onConfirm = { onAction(LoanReAgeAction.CloseDialog) },
            onDismissRequest = { onAction(LoanReAgeAction.CloseDialog) },
            successTitle = "",
            successMessage = "",
            failureTitle = stringResource(Res.string.feature_loan_reage_preview_failed_title),
            failureMessage = dialog.msg,
            modifier = Modifier.fillMaxSize().testTag(LoanReAgeTestTags.STATUS_DIALOG),
        )

        is LoanReAgeState.DialogState.SubmitFailed -> AppStatusDialog(
            status = ResultStatus.FAILURE,
            btnText = stringResource(
                if (dialog.retryable) Res.string.feature_loan_retry else Res.string.feature_loan_dialog_continue,
            ),
            onConfirm = {
                onAction(if (dialog.retryable) LoanReAgeAction.OnRetrySubmit else LoanReAgeAction.CloseDialog)
            },
            onDismissRequest = { onAction(LoanReAgeAction.CloseDialog) },
            secondaryBtnText = if (dialog.retryable) {
                stringResource(Res.string.feature_loan_dialog_continue)
            } else {
                null
            },
            onSecondary = if (dialog.retryable) {
                { onAction(LoanReAgeAction.CloseDialog) }
            } else {
                null
            },
            successTitle = stringResource(Res.string.feature_loan_reage_success_title),
            successMessage = stringResource(Res.string.feature_loan_reage_success_message),
            failureTitle = stringResource(Res.string.feature_loan_reage_failed_title),
            failureMessage = dialog.msg,
            modifier = Modifier.fillMaxSize().testTag(LoanReAgeTestTags.STATUS_DIALOG),
        )
    }
}

@Composable
private fun SubmittedStatusDialog(
    refreshFailedAfterSubmit: Boolean,
    onAction: (LoanReAgeAction) -> Unit,
) {
    AppStatusDialog(
        status = ResultStatus.SUCCESS,
        btnText = stringResource(Res.string.feature_loan_dialog_continue),
        onConfirm = { onAction(LoanReAgeAction.NavigateBack) },
        onDismissRequest = { onAction(LoanReAgeAction.NavigateBack) },
        secondaryBtnText = if (refreshFailedAfterSubmit) {
            stringResource(Res.string.feature_loan_reage_retry_refresh)
        } else {
            null
        },
        onSecondary = if (refreshFailedAfterSubmit) {
            { onAction(LoanReAgeAction.OnRetryLoanRefresh) }
        } else {
            null
        },
        successTitle = stringResource(Res.string.feature_loan_reage_success_title),
        successMessage = stringResource(
            if (refreshFailedAfterSubmit) {
                Res.string.feature_loan_reage_success_message_refresh_failed
            } else {
                Res.string.feature_loan_reage_success_message
            },
        ),
        failureTitle = stringResource(Res.string.feature_loan_reage_failed_title),
        failureMessage = "",
        modifier = Modifier.fillMaxSize().testTag(LoanReAgeTestTags.STATUS_DIALOG),
    )
}

@Composable
internal fun LoanReAgeState.errorFor(field: ReAgeField): String? =
    if (field !in errors) {
        null
    } else {
        when (field) {
            ReAgeField.NUMBER_OF_INSTALLMENTS,
            ReAgeField.FREQUENCY_NUMBER,
            -> stringResource(Res.string.feature_loan_reage_error_positive_integer)

            ReAgeField.FREQUENCY_TYPE -> stringResource(Res.string.feature_loan_reage_error_frequency_type)

            ReAgeField.START_DATE -> when (startDateError) {
                StartDateError.BEFORE_DISBURSEMENT ->
                    stringResource(Res.string.feature_loan_reage_error_start_date_before_disbursement)

                StartDateError.REQUIRED, null ->
                    stringResource(Res.string.feature_loan_reage_error_start_date)
            }

            ReAgeField.EXTERNAL_ID -> stringResource(Res.string.feature_loan_reage_error_external_id_length)
            ReAgeField.TRANSACTION_AMOUNT -> stringResource(Res.string.feature_loan_reage_error_transaction_amount)
        }
    }

/** Stable handles for UI tests and Maestro flows — see RULE-KMP-COMPOSE-UITEST-001. */
internal object LoanReAgeTestTags {
    const val SCREEN = "loanReAge:screen"
    const val CONTENT = "loanReAge:content"
    const val INSTALLMENTS = "loanReAge:installments"
    const val FREQUENCY_NUMBER = "loanReAge:frequencyNumber"
    const val FREQUENCY_TYPE = "loanReAge:frequencyType"
    const val START_DATE = "loanReAge:startDate"
    const val INTEREST_HANDLING = "loanReAge:interestHandling"
    const val REASON = "loanReAge:reason"
    const val EXTERNAL_ID = "loanReAge:externalId"
    const val NOTE = "loanReAge:note"
    const val TRANSACTION_AMOUNT_TOGGLE = "loanReAge:transactionAmountToggle"
    const val TRANSACTION_AMOUNT = "loanReAge:transactionAmount"
    const val PREVIEW = "loanReAge:preview"
    const val SUBMIT = "loanReAge:submit"
    const val CANCEL = "loanReAge:cancel"
    const val PREVIEW_DIALOG = "loanReAge:previewDialog"
    const val PREVIEW_BACK = "loanReAge:previewBack"
    const val STATUS_DIALOG = "loanReAge:statusDialog"
}

@OptIn(ExperimentalTime::class)
private fun formatUtcDate(millis: Long): String {
    val date = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
    val day = date.day.toString().padStart(DATE_COMPONENT_WIDTH, '0')
    val month = date.month.number.toString().padStart(DATE_COMPONENT_WIDTH, '0')
    return "$day-$month-${date.year}"
}

private const val DATE_COMPONENT_WIDTH = 2
private const val DEFAULT_DECIMALS = 2
private const val PREVIEW_WIDTH_FRACTION = 0.95f
private const val PREVIEW_HEIGHT_FRACTION = 0.85f
