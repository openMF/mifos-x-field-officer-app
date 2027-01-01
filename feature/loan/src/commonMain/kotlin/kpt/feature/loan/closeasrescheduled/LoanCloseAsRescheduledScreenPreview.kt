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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanAccountSummary
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanStatus
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.account.loan.loanWithAssociations.SavingAccountCurrency

/** 2025-10-09 — fixed so a golden never changes because the clock moved. */
private const val PREVIEW_DATE_MILLIS = 1_760_000_000_000L

// i18n:skip
private val previewLoan = LoanWithAssociations(
    id = 7,
    accountNo = "000000042",
    clientName = "Priya Sharma",
    status = LoanStatus(active = true),
    currency = SavingAccountCurrency(code = "INR", decimalPlaces = 2),
    summary = LoanAccountSummary(
        totalOutstanding = 12_500.0,
        totalOverdue = 2_400.0,
    ),
)

@Preview
@Composable
internal fun LoanCloseAsRescheduledContentPreview() {
    KptTheme {
        LoanCloseAsRescheduledContent(
            state = LoanCloseAsRescheduledState(
                loanId = 7,
                transactionDate = PREVIEW_DATE_MILLIS,
                note = "Restructured under new terms",
            ),
            loan = ScreenState.Content(previewLoan),
            onAction = {},
        )
    }
}

@Preview
@Composable
internal fun LoanCloseAsRescheduledConfirmDialogPreview() {
    KptTheme {
        LoanCloseAsRescheduledContent(
            state = LoanCloseAsRescheduledState(
                loanId = 7,
                transactionDate = PREVIEW_DATE_MILLIS,
                showConfirmDialog = true,
            ),
            loan = ScreenState.Content(previewLoan),
            onAction = {},
        )
    }
}
