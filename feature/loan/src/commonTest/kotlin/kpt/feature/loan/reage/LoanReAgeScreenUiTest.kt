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

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.objects.account.loan.Currency
import kpt.core.model.objects.account.loan.Period
import kpt.core.model.objects.account.loan.RepaymentSchedule
import kpt.core.model.objects.account.loan.reage.LoanReAgeTemplate
import kpt.core.model.objects.account.loan.reage.ReAgeInterestHandlingOption
import kpt.core.model.objects.account.loan.reage.ReAgeReasonOption
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class LoanReAgeScreenUiTest {

    private val template = LoanReAgeTemplate(
        currency = Currency(code = "USD", decimalPlaces = 2),
        periodFrequencyOptions = listOf("DAYS", "WEEKS", "MONTHS", "YEARS"),
        reAgeInterestHandlingOptions = listOf(
            ReAgeInterestHandlingOption(id = "DEFAULT", value = "Default"),
        ),
        reAgeReasonOptions = listOf(
            ReAgeReasonOption(id = 1, name = "Hardship"),
        ),
    )

    @Test
    fun allFormFieldsAndButtonsRender() = runComposeUiTest {
        setContent {
            KptTheme {
                LoanReAgeContent(
                    state = LoanReAgeState(loanId = 7),
                    template = ScreenState.Content(template),
                    onAction = {},
                )
            }
        }

        onNodeWithTag(LoanReAgeTestTags.INSTALLMENTS).assertExists()
        onNodeWithTag(LoanReAgeTestTags.FREQUENCY_NUMBER).assertExists()
        onNodeWithTag(LoanReAgeTestTags.FREQUENCY_TYPE).assertExists()
        onNodeWithTag(LoanReAgeTestTags.START_DATE).assertExists()
        onNodeWithTag(LoanReAgeTestTags.INTEREST_HANDLING).assertExists()
        onNodeWithTag(LoanReAgeTestTags.REASON).assertExists()
        onNodeWithTag(LoanReAgeTestTags.EXTERNAL_ID).assertExists()
        onNodeWithTag(LoanReAgeTestTags.NOTE).assertExists()
        onNodeWithTag(LoanReAgeTestTags.TRANSACTION_AMOUNT_TOGGLE).assertExists()
        onNodeWithTag(LoanReAgeTestTags.PREVIEW).assertExists()
        onNodeWithTag(LoanReAgeTestTags.SUBMIT).assertExists()
        onNodeWithTag(LoanReAgeTestTags.CANCEL).assertExists()
    }

    @Test
    fun transactionAmountFieldAppearsOnlyWhenToggleIsEnabled() = runComposeUiTest {
        setContent {
            KptTheme {
                LoanReAgeContent(
                    state = LoanReAgeState(loanId = 7, addTransactionAmount = false),
                    template = ScreenState.Content(template),
                    onAction = {},
                )
            }
        }
        onNodeWithTag(LoanReAgeTestTags.TRANSACTION_AMOUNT).assertDoesNotExist()
    }

    @Test
    fun transactionAmountFieldRendersWhenToggleIsEnabled() = runComposeUiTest {
        setContent {
            KptTheme {
                LoanReAgeContent(
                    state = LoanReAgeState(loanId = 7, addTransactionAmount = true, currencyCode = "USD"),
                    template = ScreenState.Content(template),
                    onAction = {},
                )
            }
        }
        onNodeWithTag(LoanReAgeTestTags.TRANSACTION_AMOUNT).assertExists()
    }

    @Test
    fun submitAndPreviewStayDisabledUntilRequiredFieldsAreValid() = runComposeUiTest {
        setContent {
            KptTheme {
                LoanReAgeContent(
                    state = LoanReAgeState(loanId = 7, frequencyType = null),
                    template = ScreenState.Content(template),
                    onAction = {},
                )
            }
        }
        onNodeWithTag(LoanReAgeTestTags.PREVIEW).assertIsNotEnabled()
        onNodeWithTag(LoanReAgeTestTags.SUBMIT).assertIsNotEnabled()
    }

    @Test
    fun submitAndPreviewEnableOnceRequiredFieldsPassValidation() = runComposeUiTest {
        setContent {
            KptTheme {
                LoanReAgeContent(
                    state = LoanReAgeState(
                        loanId = 7,
                        numberOfInstallments = "6",
                        frequencyNumber = "1",
                        frequencyType = "MONTHS",
                    ),
                    template = ScreenState.Content(template),
                    onAction = {},
                )
            }
        }
        onNodeWithTag(LoanReAgeTestTags.PREVIEW).assertIsEnabled()
        onNodeWithTag(LoanReAgeTestTags.SUBMIT).assertIsEnabled()
    }

    @Test
    fun previewDialogRendersSchedulePreview() = runComposeUiTest {
        val schedule = RepaymentSchedule(
            currency = Currency(code = "USD", decimalPlaces = 2),
            periods = listOf(
                Period(period = null, dueDate = listOf(2026, 2, 16)),
                Period(period = 1, dueDate = listOf(2026, 3, 16), totalDueForPeriod = 120.0),
            ),
        )
        setContent {
            KptTheme {
                LoanReAgeContent(
                    state = LoanReAgeState(
                        loanId = 7,
                        frequencyType = "MONTHS",
                        previewSchedule = schedule,
                    ),
                    template = ScreenState.Content(template),
                    onAction = {},
                )
            }
        }
        onNodeWithTag(LoanReAgeTestTags.PREVIEW_DIALOG).assertIsDisplayed()
        onNodeWithText("Repayment Schedule Preview").assertIsDisplayed()
        onNodeWithTag(LoanReAgeTestTags.PREVIEW_BACK).assertIsDisplayed()
    }

    @Test
    fun statusDialogRendersWhenSubmitted() = runComposeUiTest {
        setContent {
            KptTheme {
                LoanReAgeContent(
                    state = LoanReAgeState(
                        loanId = 7,
                        frequencyType = "MONTHS",
                        dialogState = LoanReAgeState.DialogState.Submitted,
                    ),
                    template = ScreenState.Content(template),
                    onAction = {},
                )
            }
        }
        onNodeWithTag(LoanReAgeTestTags.STATUS_DIALOG).assertIsDisplayed()
        onNodeWithText("Loan Re-Aged").assertIsDisplayed()
    }

    @Test
    fun retryableSubmitFailureDialogShowsSecondaryContinueAction() = runComposeUiTest {
        setContent {
            KptTheme {
                LoanReAgeContent(
                    state = LoanReAgeState(
                        loanId = 7,
                        frequencyType = "MONTHS",
                        dialogState = LoanReAgeState.DialogState.SubmitFailed("Server error", retryable = true),
                    ),
                    template = ScreenState.Content(template),
                    onAction = {},
                )
            }
        }
        onNodeWithText("Retry").assertIsDisplayed()
        onNodeWithText("Continue").assertIsDisplayed()
    }

    @Test
    fun statusDialogShowsRefreshRetryWhenPostSubmitRefreshFails() = runComposeUiTest {
        setContent {
            KptTheme {
                LoanReAgeContent(
                    state = LoanReAgeState(
                        loanId = 7,
                        frequencyType = "MONTHS",
                        refreshFailedAfterSubmit = true,
                        dialogState = LoanReAgeState.DialogState.Submitted,
                    ),
                    template = ScreenState.Content(template),
                    onAction = {},
                )
            }
        }
        onNodeWithText("Loan Re-Aged").assertIsDisplayed()
        onNodeWithText("Continue").assertIsDisplayed()
        onNodeWithText("Retry Refresh").assertIsDisplayed()
    }
}
