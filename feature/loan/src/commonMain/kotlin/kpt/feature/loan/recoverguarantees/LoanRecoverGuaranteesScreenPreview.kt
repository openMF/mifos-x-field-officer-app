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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanAccountSummary
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanStatus
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.account.loan.loanWithAssociations.SavingAccountCurrency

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
internal fun LoanRecoverGuaranteesContentPreview() {
    KptTheme {
        LoanRecoverGuaranteesContent(
            state = LoanRecoverGuaranteesState(loanId = 7),
            loan = ScreenState.Content(previewLoan),
            onAction = {},
        )
    }
}

@Preview
@Composable
internal fun LoanRecoverGuaranteesConfirmDialogPreview() {
    KptTheme {
        LoanRecoverGuaranteesContent(
            state = LoanRecoverGuaranteesState(loanId = 7, showConfirmDialog = true),
            loan = ScreenState.Content(previewLoan),
            onAction = {},
        )
    }
}
