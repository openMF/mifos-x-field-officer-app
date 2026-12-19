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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import kpt.core.designsystem.fieldofficer.component.AppButton
import kpt.core.designsystem.fieldofficer.component.AppCard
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
import kpt.feature.loan.generated.resources.feature_loan_dialog_continue
import kpt.feature.loan.generated.resources.feature_loan_outstanding_balance
import kpt.feature.loan.generated.resources.feature_loan_profile_label_client_name_placeholder
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_confirm_action
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_confirm_message
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_confirm_title
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_failure_title
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_submit
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_submitting
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_success_message
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_success_title
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_title
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_warning_message
import kpt.feature.loan.generated.resources.feature_loan_recover_guarantees_warning_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun LoanRecoverGuaranteesScreen(
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoanRecoverGuaranteesViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val loan by viewModel.loan.collectAsStateWithLifecycle()

    EventsEffect(viewModel.eventFlow) { event ->
        when (event) {
            LoanRecoverGuaranteesEvent.NavigateBack -> onBackPressed()
        }
    }

    LoanRecoverGuaranteesContent(
        state = state,
        loan = loan,
        onAction = remember(viewModel) { { viewModel.trySendAction(it) } },
        modifier = modifier,
    )
}

@Composable
internal fun LoanRecoverGuaranteesContent(
    state: LoanRecoverGuaranteesState,
    loan: ScreenState<LoanWithAssociations>,
    onAction: (LoanRecoverGuaranteesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        title = stringResource(Res.string.feature_loan_recover_guarantees_title),
        onBackPressed = { onAction(LoanRecoverGuaranteesAction.NavigateBack) },
        modifier = modifier.testTag(LoanRecoverGuaranteesTestTags.SCREEN),
    ) { padding ->
        ScreenContent(
            state = loan,
            onRetry = { onAction(LoanRecoverGuaranteesAction.OnRetry) },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag(LoanRecoverGuaranteesTestTags.CONTENT),
        ) { loanData, _ ->
            RecoverGuaranteesBody(
                state = state,
                loan = loanData,
                onAction = onAction,
            )
        }
    }

    if (state.showConfirmDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(text = stringResource(Res.string.feature_loan_recover_guarantees_confirm_title))
            },
            text = {
                Text(text = stringResource(Res.string.feature_loan_recover_guarantees_confirm_message))
            },
            confirmButton = {
                TextButton(
                    onClick = { onAction(LoanRecoverGuaranteesAction.ConfirmRecover) },
                    modifier = Modifier.testTag(LoanRecoverGuaranteesTestTags.CONFIRM_BUTTON),
                ) {
                    Text(text = stringResource(Res.string.feature_loan_recover_guarantees_confirm_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onAction(LoanRecoverGuaranteesAction.DismissConfirm) },
                    modifier = Modifier.testTag(LoanRecoverGuaranteesTestTags.CANCEL_BUTTON),
                ) {
                    Text(text = stringResource(Res.string.feature_loan_cancel))
                }
            },
            containerColor = KptTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.testTag(LoanRecoverGuaranteesTestTags.CONFIRM_DIALOG),
        )
    }

    when (val dialog = state.dialogState) {
        null -> Unit
        is LoanRecoverGuaranteesState.DialogState.ShowStatusDialog -> AppStatusDialog(
            status = dialog.status,
            btnText = stringResource(Res.string.feature_loan_dialog_continue),
            onConfirm = {
                onAction(
                    if (dialog.status == ResultStatus.SUCCESS) {
                        LoanRecoverGuaranteesAction.NavigateBack
                    } else {
                        LoanRecoverGuaranteesAction.CloseDialog
                    },
                )
            },
            onDismissRequest = { onAction(LoanRecoverGuaranteesAction.CloseDialog) },
            successTitle = stringResource(Res.string.feature_loan_recover_guarantees_success_title),
            successMessage = stringResource(Res.string.feature_loan_recover_guarantees_success_message),
            failureTitle = stringResource(Res.string.feature_loan_recover_guarantees_failure_title),
            failureMessage = dialog.msg,
            modifier = Modifier.fillMaxSize().testTag(LoanRecoverGuaranteesTestTags.STATUS_DIALOG),
        )
    }
}

@Composable
private fun RecoverGuaranteesBody(
    state: LoanRecoverGuaranteesState,
    loan: LoanWithAssociations,
    onAction: (LoanRecoverGuaranteesAction) -> Unit,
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
    val isActive = loan.status?.active == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(KptTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
    ) {
        AppCard(modifier = Modifier.fillMaxWidth().testTag(LoanRecoverGuaranteesTestTags.SUMMARY_CARD)) {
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

        AppCard(modifier = Modifier.fillMaxWidth().testTag(LoanRecoverGuaranteesTestTags.WARNING_CARD)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KptTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
            ) {
                Text(
                    text = stringResource(Res.string.feature_loan_recover_guarantees_warning_title),
                    style = AppTypography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(Res.string.feature_loan_recover_guarantees_warning_message),
                    style = AppTypography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AppButton(
            onClick = { onAction(LoanRecoverGuaranteesAction.RequestRecover) },
            enabled = !state.isSubmitting && isActive,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(DesignToken.spacing.dp44)
                .testTag(LoanRecoverGuaranteesTestTags.SUBMIT_BUTTON),
        ) {
            Text(
                text = stringResource(
                    if (state.isSubmitting) {
                        Res.string.feature_loan_recover_guarantees_submitting
                    } else {
                        Res.string.feature_loan_recover_guarantees_submit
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

internal object LoanRecoverGuaranteesTestTags {
    const val SCREEN = "loanRecoverGuarantees:screen"
    const val CONTENT = "loanRecoverGuarantees:content"
    const val SUMMARY_CARD = "loanRecoverGuarantees:summaryCard"
    const val WARNING_CARD = "loanRecoverGuarantees:warningCard"
    const val SUBMIT_BUTTON = "loanRecoverGuarantees:submit"
    const val CONFIRM_DIALOG = "loanRecoverGuarantees:confirmDialog"
    const val CONFIRM_BUTTON = "loanRecoverGuarantees:confirm"
    const val CANCEL_BUTTON = "loanRecoverGuarantees:cancel"
    const val STATUS_DIALOG = "loanRecoverGuarantees:statusDialog"
}
