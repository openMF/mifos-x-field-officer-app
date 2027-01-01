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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.effects.EventsEffect
import kpt.core.base.ui.screen.ScreenContent
import kpt.core.common.utils.CurrencyFormatter
import kpt.core.common.utils.DateHelper
import kpt.core.designsystem.fieldofficer.component.AppButton
import kpt.core.designsystem.fieldofficer.component.AppCard
import kpt.core.designsystem.fieldofficer.component.AppDatePickerTextField
import kpt.core.designsystem.fieldofficer.component.AppOutlinedTextField
import kpt.core.designsystem.fieldofficer.component.AppScaffold
import kpt.core.designsystem.theme.AppTypography
import kpt.core.designsystem.theme.DesignToken
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.ui.components.AppStatusDialog
import kpt.core.ui.components.ResultStatus
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loan_account_no
import kpt.feature.loan.generated.resources.feature_loan_arrears
import kpt.feature.loan.generated.resources.feature_loan_cancel
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_confirm_action
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_confirm_message
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_confirm_title
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_date
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_failure_title
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_note
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_submit
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_submitting
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_success_message
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_success_title
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_title
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_warning_message
import kpt.feature.loan.generated.resources.feature_loan_close_as_rescheduled_warning_title
import kpt.feature.loan.generated.resources.feature_loan_dialog_continue
import kpt.feature.loan.generated.resources.feature_loan_outstanding_balance
import kpt.feature.loan.generated.resources.feature_loan_profile_label_client_name_placeholder
import kpt.feature.loan.generated.resources.feature_loan_select_date
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@Composable
internal fun LoanCloseAsRescheduledScreen(
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoanCloseAsRescheduledViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val loan by viewModel.loan.collectAsStateWithLifecycle()

    EventsEffect(viewModel.eventFlow) { event ->
        when (event) {
            LoanCloseAsRescheduledEvent.NavigateBack -> onBackPressed()
        }
    }

    LoanCloseAsRescheduledContent(
        state = state,
        loan = loan,
        onAction = remember(viewModel) { { viewModel.trySendAction(it) } },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LoanCloseAsRescheduledContent(
    state: LoanCloseAsRescheduledState,
    loan: ScreenState<LoanWithAssociations>,
    onAction: (LoanCloseAsRescheduledAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        title = stringResource(Res.string.feature_loan_close_as_rescheduled_title),
        onBackPressed = { onAction(LoanCloseAsRescheduledAction.NavigateBack) },
        modifier = modifier.testTag(LoanCloseAsRescheduledTestTags.SCREEN),
    ) { padding ->
        ScreenContent(
            state = loan,
            onRetry = { onAction(LoanCloseAsRescheduledAction.OnRetry) },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag(LoanCloseAsRescheduledTestTags.CONTENT),
        ) { currentLoan, _ ->
            CloseAsRescheduledBody(
                state = state,
                loan = currentLoan,
                onAction = onAction,
            )
        }
    }

    if (state.showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.transactionDate,
            selectableDates = remember { NotInTheFuture },
        )
        DatePickerDialog(
            onDismissRequest = { onAction(LoanCloseAsRescheduledAction.UpdateDatePicker(false)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            onAction(LoanCloseAsRescheduledAction.UpdateDate(it))
                        }
                        onAction(LoanCloseAsRescheduledAction.UpdateDatePicker(false))
                    },
                ) {
                    Text(stringResource(Res.string.feature_loan_select_date))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onAction(LoanCloseAsRescheduledAction.UpdateDatePicker(false)) },
                ) {
                    Text(stringResource(Res.string.feature_loan_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (state.showConfirmDialog) {
        val formattedDate = DateHelper.getDateAsStringFromLong(state.transactionDate)
        AlertDialog(
            onDismissRequest = { onAction(LoanCloseAsRescheduledAction.DismissConfirm) },
            title = { Text(stringResource(Res.string.feature_loan_close_as_rescheduled_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        Res.string.feature_loan_close_as_rescheduled_confirm_message,
                        formattedDate,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { onAction(LoanCloseAsRescheduledAction.ConfirmClose) },
                    modifier = Modifier.testTag(LoanCloseAsRescheduledTestTags.CONFIRM_BUTTON),
                ) {
                    Text(stringResource(Res.string.feature_loan_close_as_rescheduled_confirm_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onAction(LoanCloseAsRescheduledAction.DismissConfirm) },
                    modifier = Modifier.testTag(LoanCloseAsRescheduledTestTags.CANCEL_BUTTON),
                ) {
                    Text(stringResource(Res.string.feature_loan_cancel))
                }
            },
            modifier = Modifier.testTag(LoanCloseAsRescheduledTestTags.CONFIRM_DIALOG),
        )
    }

    when (val dialog = state.dialogState) {
        null -> Unit
        is LoanCloseAsRescheduledState.DialogState.ShowStatusDialog -> AppStatusDialog(
            status = dialog.status,
            btnText = stringResource(Res.string.feature_loan_dialog_continue),
            onConfirm = {
                onAction(
                    if (dialog.status == ResultStatus.SUCCESS) {
                        LoanCloseAsRescheduledAction.NavigateBack
                    } else {
                        LoanCloseAsRescheduledAction.CloseDialog
                    },
                )
            },
            onDismissRequest = {
                onAction(
                    if (dialog.status == ResultStatus.SUCCESS) {
                        LoanCloseAsRescheduledAction.NavigateBack
                    } else {
                        LoanCloseAsRescheduledAction.CloseDialog
                    },
                )
            },
            successTitle = stringResource(Res.string.feature_loan_close_as_rescheduled_success_title),
            successMessage = stringResource(Res.string.feature_loan_close_as_rescheduled_success_message),
            failureTitle = stringResource(Res.string.feature_loan_close_as_rescheduled_failure_title),
            failureMessage = dialog.msg,
            modifier = Modifier.fillMaxSize().testTag(LoanCloseAsRescheduledTestTags.STATUS_DIALOG),
        )
    }
}

@Composable
private fun CloseAsRescheduledBody(
    state: LoanCloseAsRescheduledState,
    loan: LoanWithAssociations,
    onAction: (LoanCloseAsRescheduledAction) -> Unit,
) {
    val currency = loan.summary?.currency ?: loan.currency
    val outstandingFormatted = CurrencyFormatter.format(
        balance = loan.summary?.totalOutstanding,
        currencyCode = currency?.code,
        maximumFractionDigits = currency?.decimalPlaces,
    )
    val arrearsFormatted = CurrencyFormatter.format(
        balance = loan.summary?.totalOverdue,
        currencyCode = currency?.code,
        maximumFractionDigits = currency?.decimalPlaces,
    )
    val canClose = loan.status?.active == true && loan.chargedOff != true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(KptTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
    ) {
        AppCard(modifier = Modifier.fillMaxWidth().testTag(LoanCloseAsRescheduledTestTags.SUMMARY_CARD)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KptTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
            ) {
                Text(
                    text = loan.clientName
                        ?.takeIf { it.isNotBlank() }
                        ?: stringResource(Res.string.feature_loan_profile_label_client_name_placeholder),
                    style = AppTypography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(Res.string.feature_loan_account_no, loan.accountNo.orEmpty()),
                    style = AppTypography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(KptTheme.spacing.xs))
                SummaryAmountRow(
                    label = stringResource(Res.string.feature_loan_outstanding_balance),
                    value = outstandingFormatted,
                )
                SummaryAmountRow(
                    label = stringResource(Res.string.feature_loan_arrears),
                    value = arrearsFormatted,
                )
            }
        }

        AppCard(modifier = Modifier.fillMaxWidth().testTag(LoanCloseAsRescheduledTestTags.WARNING_CARD)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KptTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
            ) {
                Text(
                    text = stringResource(Res.string.feature_loan_close_as_rescheduled_warning_title),
                    style = AppTypography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(Res.string.feature_loan_close_as_rescheduled_warning_message),
                    style = AppTypography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AppDatePickerTextField(
            value = DateHelper.getDateAsStringFromLong(state.transactionDate),
            label = stringResource(Res.string.feature_loan_close_as_rescheduled_date),
            openDatePicker = { onAction(LoanCloseAsRescheduledAction.UpdateDatePicker(true)) },
            enabled = !state.isSubmitting && canClose,
            modifier = Modifier.fillMaxWidth().testTag(LoanCloseAsRescheduledTestTags.DATE_FIELD),
        )

        AppOutlinedTextField(
            value = state.note,
            onValueChange = { onAction(LoanCloseAsRescheduledAction.UpdateNote(it)) },
            label = stringResource(Res.string.feature_loan_close_as_rescheduled_note),
            modifier = Modifier.fillMaxWidth().testTag(LoanCloseAsRescheduledTestTags.NOTE_FIELD),
        )

        AppButton(
            onClick = { onAction(LoanCloseAsRescheduledAction.RequestClose) },
            enabled = !state.isSubmitting && canClose,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(DesignToken.spacing.dp44)
                .testTag(LoanCloseAsRescheduledTestTags.SUBMIT_BUTTON),
        ) {
            Text(
                text = stringResource(
                    if (state.isSubmitting) {
                        Res.string.feature_loan_close_as_rescheduled_submitting
                    } else {
                        Res.string.feature_loan_close_as_rescheduled_submit
                    },
                ),
            )
        }
    }
}

@Composable
private fun SummaryAmountRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = AppTypography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = AppTypography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Fineract validates that a loan's rescheduled closure date is not in the future.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
private object NotInTheFuture : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) =
        utcTimeMillis <= Clock.System.now().toEpochMilliseconds()
}

internal object LoanCloseAsRescheduledTestTags {
    const val SCREEN = "loanCloseAsRescheduled:screen"
    const val CONTENT = "loanCloseAsRescheduled:content"
    const val SUMMARY_CARD = "loanCloseAsRescheduled:summaryCard"
    const val WARNING_CARD = "loanCloseAsRescheduled:warningCard"
    const val DATE_FIELD = "loanCloseAsRescheduled:date"
    const val NOTE_FIELD = "loanCloseAsRescheduled:note"
    const val SUBMIT_BUTTON = "loanCloseAsRescheduled:submit"
    const val CONFIRM_DIALOG = "loanCloseAsRescheduled:confirmDialog"
    const val CONFIRM_BUTTON = "loanCloseAsRescheduled:confirm"
    const val CANCEL_BUTTON = "loanCloseAsRescheduled:cancel"
    const val STATUS_DIALOG = "loanCloseAsRescheduled:statusDialog"
}
