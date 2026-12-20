/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.loanapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.AppTypography
import kpt.core.designsystem.theme.DesignToken
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loan_application_created_message
import kpt.feature.loan.generated.resources.feature_loan_application_created_title
import kpt.feature.loan.generated.resources.feature_loan_application_pending_chip
import kpt.feature.loan.generated.resources.feature_loan_application_saved_offline_chip
import kpt.feature.loan.generated.resources.feature_loan_application_saved_offline_message
import kpt.feature.loan.generated.resources.feature_loan_application_saved_offline_title
import kpt.feature.loan.generated.resources.feature_loanapp_back_to_accounts
import kpt.feature.loan.generated.resources.feature_loanapp_delete_queued_message
import kpt.feature.loan.generated.resources.feature_loanapp_delete_queued_title
import kpt.feature.loan.generated.resources.feature_loanapp_deleted_message
import kpt.feature.loan.generated.resources.feature_loanapp_deleted_title
import kpt.feature.loan.generated.resources.feature_loanapp_modified_message
import kpt.feature.loan.generated.resources.feature_loanapp_modified_title
import kpt.feature.loan.generated.resources.feature_loanapp_view_application
import org.jetbrains.compose.resources.stringResource

/** How much the tonal success panel is softened from the full primary-container tone. */
private const val ILLUSTRATION_PANEL_ALPHA = 0.4f

/** The size of the brand circle's check glyph. */
private const val RESULT_CHECK_SIZE_DP = 52

/**
 * The terminal, full-screen result (design SoT: result frames): created / modified / saved-offline /
 * deleted / delete-queued. All are SUCCESS — the officer's work is safely captured either way. A
 * close (X) top bar, a centred illustration + headline + body + pending-status chip, and one filled
 * "Back to loan accounts" button.
 */
@Composable
internal fun ApplicationResultPage(
    result: ApplicationResult,
    mode: Mode,
    resultLoanId: Int?,
    onAction: (LoanApplicationAction) -> Unit,
    onViewLoan: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (titleRes, messageRes) = when (result) {
        ApplicationResult.Submitted -> if (mode == Mode.MODIFY) {
            Res.string.feature_loanapp_modified_title to Res.string.feature_loanapp_modified_message
        } else {
            Res.string.feature_loan_application_created_title to Res.string.feature_loan_application_created_message
        }

        ApplicationResult.SavedOffline ->
            Res.string.feature_loan_application_saved_offline_title to
                Res.string.feature_loan_application_saved_offline_message

        ApplicationResult.Deleted ->
            Res.string.feature_loanapp_deleted_title to Res.string.feature_loanapp_deleted_message

        ApplicationResult.DeleteQueued ->
            Res.string.feature_loanapp_delete_queued_title to Res.string.feature_loanapp_delete_queued_message
    }
    // A sent-for-approval loan is "Pending approval"; an offline-queued submit or delete is "Pending
    // to send". A completed delete shows no chip.
    val chipRes = when (result) {
        ApplicationResult.Submitted -> Res.string.feature_loan_application_pending_chip
        ApplicationResult.SavedOffline, ApplicationResult.DeleteQueued ->
            Res.string.feature_loan_application_saved_offline_chip

        ApplicationResult.Deleted -> null
    }
    val pendingSend =
        result == ApplicationResult.SavedOffline || result == ApplicationResult.DeleteQueued

    Column(modifier = modifier.fillMaxSize().testTag(LoanApplicationTestTags.result(result))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KptTheme.spacing.sm, vertical = KptTheme.spacing.xs),
        ) {
            IconButton(onClick = { onAction(LoanApplicationAction.NavigateBack) }) {
                Icon(imageVector = AppIcons.Close, contentDescription = null)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KptTheme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.lg, Alignment.CenterVertically),
        ) {
            ResultIllustration()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
            ) {
                Text(
                    text = stringResource(titleRes),
                    style = AppTypography.headlineSmall,
                    color = KptTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(messageRes),
                    style = AppTypography.bodyLarge,
                    color = KptTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            chipRes?.let { ResultChip(text = stringResource(it), pendingSend = pendingSend) }
        }
        ResultActions(resultLoanId = resultLoanId, onAction = onAction, onViewLoan = onViewLoan)
    }
}

/**
 * The result's bottom actions (design SoT: result frames): when the loan has a server id, a filled
 * "View application" over a text "Back to loan accounts"; otherwise a single filled "Back to loan
 * accounts" (an offline-queued create has no id to open yet).
 */
@Composable
private fun ResultActions(
    resultLoanId: Int?,
    onAction: (LoanApplicationAction) -> Unit,
    onViewLoan: (Int) -> Unit,
) {
    val back = { onAction(LoanApplicationAction.NavigateBack) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        Button(
            onClick = if (resultLoanId != null) ({ onViewLoan(resultLoanId) }) else back,
            shape = RoundedCornerShape(percent = 50),
            colors = ButtonDefaults.buttonColors(
                containerColor = KptTheme.colorScheme.primary,
                contentColor = KptTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = DesignToken.spacing.dp44),
        ) {
            Text(
                stringResource(
                    if (resultLoanId != null) {
                        Res.string.feature_loanapp_view_application
                    } else {
                        Res.string.feature_loanapp_back_to_accounts
                    },
                ),
            )
        }
        if (resultLoanId != null) {
            TextButton(
                onClick = back,
                modifier = Modifier.fillMaxWidth().heightIn(min = DesignToken.spacing.dp44),
            ) {
                Text(stringResource(Res.string.feature_loanapp_back_to_accounts))
            }
        }
    }
}

/**
 * The success illustration — a tonal rounded panel with a brand-filled circle and a white check,
 * drawn from theme tokens so it recolours with the fork's palette.
 */
@Composable
private fun ResultIllustration(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 240.dp, height = 180.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(KptTheme.colorScheme.primaryContainer.copy(alpha = ILLUSTRATION_PANEL_ALPHA)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(92.dp).clip(CircleShape).background(KptTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = KptTheme.colorScheme.onPrimary,
                modifier = Modifier.size(RESULT_CHECK_SIZE_DP.dp),
            )
        }
    }
}

/** The pending-status chip — a tonal pill with a leading glyph. */
@Composable
private fun ResultChip(text: String, pendingSend: Boolean) {
    val container = if (pendingSend) {
        KptTheme.colorScheme.tertiaryContainer
    } else {
        KptTheme.colorScheme.primaryContainer
    }
    val onContainer = if (pendingSend) {
        KptTheme.colorScheme.onTertiaryContainer
    } else {
        KptTheme.colorScheme.onPrimaryContainer
    }
    Row(
        modifier = Modifier
            .clip(DesignToken.shapes.full)
            .background(container)
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        Icon(
            imageVector = if (pendingSend) AppIcons.Sync else AppIcons.CheckCircle,
            contentDescription = null,
            tint = onContainer,
            modifier = Modifier.size(18.dp),
        )
        Text(text = text, style = AppTypography.labelLarge, color = onContainer)
    }
}
