/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.creditbalancerefund

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.effects.EventsEffect
import kpt.core.base.ui.screen.ScreenContent
import kpt.core.common.utils.CurrencyFormatter
import kpt.core.designsystem.fieldofficer.component.AppButton
import kpt.core.designsystem.fieldofficer.component.AppOutlinedTextField
import kpt.core.designsystem.fieldofficer.component.AppScaffold
import kpt.core.ui.components.AppStatusDialog
import kpt.core.ui.components.ResultStatus
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loan_credit_balance_refund
import kpt.feature.loan.generated.resources.feature_loan_dialog_continue
import kpt.feature.loan.generated.resources.feature_loan_profile_label_client_name_placeholder
import kpt.feature.loan.generated.resources.feature_loan_refund_account
import kpt.feature.loan.generated.resources.feature_loan_refund_amount
import kpt.feature.loan.generated.resources.feature_loan_refund_applied
import kpt.feature.loan.generated.resources.feature_loan_refund_date
import kpt.feature.loan.generated.resources.feature_loan_refund_declined
import kpt.feature.loan.generated.resources.feature_loan_refund_external_id
import kpt.feature.loan.generated.resources.feature_loan_refund_invalid_amount
import kpt.feature.loan.generated.resources.feature_loan_refund_load_failed
import kpt.feature.loan.generated.resources.feature_loan_refund_maximum
import kpt.feature.loan.generated.resources.feature_loan_refund_note
import kpt.feature.loan.generated.resources.feature_loan_refund_offline
import kpt.feature.loan.generated.resources.feature_loan_refund_reconnect
import kpt.feature.loan.generated.resources.feature_loan_refund_submitted
import kpt.feature.loan.generated.resources.feature_loan_refund_unavailable
import kpt.feature.loan.generated.resources.feature_loan_refund_unverified
import kpt.feature.loan.generated.resources.feature_loan_retry
import kpt.feature.loan.generated.resources.feature_loan_submit
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun CreditBalanceRefundScreen(
    onBackPressed: () -> Unit,
    viewModel: CreditBalanceRefundViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val details by viewModel.details.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    EventsEffect(viewModel.eventFlow) { onBackPressed() }
    CreditBalanceRefundContent(state, details, isOnline, onAction = { viewModel.trySendAction(it) })
}

@Composable
internal fun CreditBalanceRefundContent(
    state: CreditBalanceRefundState,
    details: ScreenState<RefundDetails>,
    isOnline: Boolean = true,
    onAction: (CreditBalanceRefundAction) -> Unit,
) {
    val title = stringResource(Res.string.feature_loan_credit_balance_refund)
    AppScaffold(
        title = title,
        modifier = Modifier.testTag(CreditBalanceRefundTestTags.SCREEN),
        onBackPressed = if (state.isSubmitting) null else ({ onAction(CreditBalanceRefundAction.Back) }),
    ) { padding ->
        ScreenContent(
            state = details,
            onRetry = { onAction(CreditBalanceRefundAction.RetryLoad) },
            modifier = Modifier.fillMaxSize().padding(padding),
            empty = { Text(stringResource(Res.string.feature_loan_refund_unavailable)) },
            error = {
                Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
                    Text(stringResource(Res.string.feature_loan_refund_load_failed))
                    AppButton(
                        onClick = { onAction(CreditBalanceRefundAction.RetryLoad) },
                        modifier = Modifier.testTag(CreditBalanceRefundTestTags.RETRY),
                    ) { Text(stringResource(Res.string.feature_loan_retry)) }
                }
            },
        ) { refund, _ -> RefundForm(state, refund, isOnline, onAction) }
    }

    state.outcome?.let { outcome ->
        RefundResultDialog(outcome, title) { onAction(CreditBalanceRefundAction.DismissOutcome) }
    }
}

@Composable
private fun RefundForm(
    state: CreditBalanceRefundState,
    refund: RefundDetails,
    isOnline: Boolean,
    onAction: (CreditBalanceRefundAction) -> Unit,
) {
    val amount = state.amount ?: refund.defaultAmount
    val valid = refund.validAmount(amount) != null
    val enabled = !state.isSubmitting && state.outcome == null
    val maximum = CurrencyFormatter.format(refund.maximum, refund.currencyCode, refund.decimalPlaces)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(KptTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
    ) {
        Text(refund.clientName ?: stringResource(Res.string.feature_loan_profile_label_client_name_placeholder))
        refund.accountNumber?.let { Text(stringResource(Res.string.feature_loan_refund_account, it)) }
        Text(stringResource(Res.string.feature_loan_refund_date, refund.date.toString()))
        Text(stringResource(Res.string.feature_loan_refund_maximum, maximum))
        if (!isOnline) Text(stringResource(Res.string.feature_loan_refund_reconnect))
        AppOutlinedTextField(
            value = amount,
            onValueChange = { onAction(CreditBalanceRefundAction.Amount(it)) },
            label = stringResource(Res.string.feature_loan_refund_amount),
            error = if (valid || state.amount == null) {
                null
            } else {
                stringResource(Res.string.feature_loan_refund_invalid_amount)
            },
            keyboardType = KeyboardType.Decimal,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().testTag(CreditBalanceRefundTestTags.AMOUNT),
        )
        AppOutlinedTextField(
            value = state.externalId,
            onValueChange = { onAction(CreditBalanceRefundAction.ExternalId(it)) },
            label = stringResource(Res.string.feature_loan_refund_external_id),
            error = null,
            enabled = enabled,
        )
        AppOutlinedTextField(
            value = state.note,
            onValueChange = { onAction(CreditBalanceRefundAction.Note(it)) },
            label = stringResource(Res.string.feature_loan_refund_note),
            error = null,
            singleLine = false,
            maxLines = 4,
            enabled = enabled,
        )
        AppButton(
            onClick = { onAction(CreditBalanceRefundAction.Submit) },
            enabled = enabled && valid && isOnline,
            modifier = Modifier.fillMaxWidth().testTag(CreditBalanceRefundTestTags.SUBMIT),
        ) { Text(stringResource(Res.string.feature_loan_submit)) }
        if (state.isSubmitting) CircularProgressIndicator()
    }
}

@Composable
private fun RefundResultDialog(outcome: RefundOutcome, title: String, onDismiss: () -> Unit) {
    val message = when (outcome) {
        is RefundOutcome.Applied ->
            stringResource(Res.string.feature_loan_refund_applied, outcome.transactionId.toString())
        RefundOutcome.Submitted -> stringResource(Res.string.feature_loan_refund_submitted)
        RefundOutcome.Unverified -> stringResource(Res.string.feature_loan_refund_unverified)
        RefundOutcome.Declined -> stringResource(Res.string.feature_loan_refund_declined)
        RefundOutcome.Offline -> stringResource(Res.string.feature_loan_refund_offline)
    }
    AppStatusDialog(
        status = if (outcome is RefundOutcome.Applied || outcome == RefundOutcome.Submitted) {
            ResultStatus.SUCCESS
        } else {
            ResultStatus.FAILURE
        },
        onConfirm = onDismiss,
        onDismissRequest = onDismiss,
        btnText = stringResource(Res.string.feature_loan_dialog_continue),
        successTitle = title,
        successMessage = message,
        failureTitle = title,
        failureMessage = message,
        showAsDialog = true,
        modifier = Modifier.testTag(CreditBalanceRefundTestTags.OUTCOME),
    )
}
