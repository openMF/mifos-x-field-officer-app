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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.AppTheme
import kpt.core.model.objects.account.loan.Currency
import kpt.core.model.objects.account.loan.reage.LoanReAgeTemplate
import kpt.core.model.objects.account.loan.reage.ReAgeInterestHandlingOption
import kpt.core.model.objects.account.loan.reage.ReAgeReasonOption

@Preview
@Composable
private fun LoanReAgeScreenPreview() {
    val template = LoanReAgeTemplate(
        currency = Currency(code = "USD", decimalPlaces = 2, displaySymbol = "$"),
        periodFrequencyOptions = listOf("DAYS", "WEEKS", "MONTHS", "YEARS"),
        reAgeInterestHandlingOptions = listOf(
            ReAgeInterestHandlingOption(id = "DEFAULT", value = "Default"),
            ReAgeInterestHandlingOption(id = "WAIVE_INTEREST", value = "Waive Interest"),
        ),
        reAgeReasonOptions = listOf(
            ReAgeReasonOption(id = 1, name = "Hardship Restructuring"),
        ),
    )
    AppTheme {
        LoanReAgeContent(
            state = LoanReAgeState(
                loanId = 1,
                frequencyType = "MONTHS",
                interestHandling = template.reAgeInterestHandlingOptions.first(),
                currencyCode = "USD",
                decimalPlaces = 2,
            ),
            template = ScreenState.Content(template),
            onAction = {},
        )
    }
}
