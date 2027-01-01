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

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanAccountSummary
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanStatus
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.model.objects.account.loan.loanWithAssociations.SavingAccountCurrency
import kpt.core.ui.components.ResultStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class LoanCloseAsRescheduledScreenUiTest {

    private val activeLoan = ScreenState.Content(
        LoanWithAssociations(
            id = 7,
            accountNo = "000000042",
            clientName = "Priya Sharma",
            status = LoanStatus(active = true),
            currency = SavingAccountCurrency(code = "INR", decimalPlaces = 2),
            summary = LoanAccountSummary(
                totalOutstanding = 12_500.0,
                totalOverdue = 2_400.0,
            ),
        ),
    )

    @Test
    fun activeLoanDisplaysFormAndDispatchesNoteAndSubmit() = runComposeUiTest {
        val actions = mutableListOf<LoanCloseAsRescheduledAction>()
        setContent {
            KptTheme {
                LoanCloseAsRescheduledContent(
                    state = LoanCloseAsRescheduledState(loanId = 7, transactionDate = TEST_MILLIS),
                    loan = activeLoan,
                    onAction = { actions += it },
                )
            }
        }

        onNodeWithTag(LoanCloseAsRescheduledTestTags.SUMMARY_CARD).assertIsDisplayed()
        onNodeWithTag(LoanCloseAsRescheduledTestTags.WARNING_CARD).assertIsDisplayed()
        onNodeWithTag(LoanCloseAsRescheduledTestTags.DATE_FIELD).assertIsDisplayed()
        onNodeWithTag(LoanCloseAsRescheduledTestTags.NOTE_FIELD).assertIsDisplayed()
        onNodeWithText("Priya Sharma").assertIsDisplayed()
        onNodeWithText("Loan ID: #000000042").assertIsDisplayed()

        onNodeWithTag(LoanCloseAsRescheduledTestTags.NOTE_FIELD).performTextInput("Rescheduled")
        onNodeWithTag(LoanCloseAsRescheduledTestTags.SUBMIT_BUTTON).assertIsEnabled().performClick()

        assertTrue(actions.any { it is LoanCloseAsRescheduledAction.UpdateNote && it.value == "Rescheduled" })
        assertTrue(LoanCloseAsRescheduledAction.RequestClose in actions)
    }

    @Test
    fun inactiveOrChargedOffLoanDisablesSubmitButton() = runComposeUiTest {
        val chargedOffLoan = ScreenState.Content(
            LoanWithAssociations(
                id = 7,
                accountNo = "000000042",
                clientName = "Priya Sharma",
                status = LoanStatus(active = true),
                chargedOff = true,
            ),
        )
        setContent {
            KptTheme {
                LoanCloseAsRescheduledContent(
                    state = LoanCloseAsRescheduledState(loanId = 7, transactionDate = TEST_MILLIS),
                    loan = chargedOffLoan,
                    onAction = {},
                )
            }
        }

        onNodeWithTag(LoanCloseAsRescheduledTestTags.SUBMIT_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun confirmDialogRendersAndDispatchesConfirmAndCancel() = runComposeUiTest {
        val actions = mutableListOf<LoanCloseAsRescheduledAction>()
        setContent {
            KptTheme {
                LoanCloseAsRescheduledContent(
                    state = LoanCloseAsRescheduledState(
                        loanId = 7,
                        transactionDate = TEST_MILLIS,
                        showConfirmDialog = true,
                    ),
                    loan = activeLoan,
                    onAction = { actions += it },
                )
            }
        }

        onNodeWithTag(LoanCloseAsRescheduledTestTags.CONFIRM_DIALOG).assertIsDisplayed()
        onNodeWithTag(LoanCloseAsRescheduledTestTags.CONFIRM_BUTTON).performClick()
        onNodeWithTag(LoanCloseAsRescheduledTestTags.CANCEL_BUTTON).performClick()

        assertEquals(
            listOf(
                LoanCloseAsRescheduledAction.ConfirmClose,
                LoanCloseAsRescheduledAction.DismissConfirm,
            ),
            actions,
        )
    }

    @Test
    fun statusDialogDispatchesNavigateBackOnSuccessAndCloseOnFailure() = runComposeUiTest {
        val successActions = mutableListOf<LoanCloseAsRescheduledAction>()
        setContent {
            KptTheme {
                LoanCloseAsRescheduledContent(
                    state = LoanCloseAsRescheduledState(
                        loanId = 7,
                        transactionDate = TEST_MILLIS,
                        dialogState = LoanCloseAsRescheduledState.DialogState.ShowStatusDialog(
                            status = ResultStatus.SUCCESS,
                        ),
                    ),
                    loan = activeLoan,
                    onAction = { successActions += it },
                )
            }
        }

        onNodeWithTag(LoanCloseAsRescheduledTestTags.STATUS_DIALOG).assertIsDisplayed()
        onNodeWithText("Loan Closed as Rescheduled").assertIsDisplayed()
        onNodeWithText("Continue").performClick()
        assertEquals(listOf<LoanCloseAsRescheduledAction>(LoanCloseAsRescheduledAction.NavigateBack), successActions)
    }

    @Test
    fun failureDialogShowsReasonAndContinueDismisses() = runComposeUiTest {
        val actions = mutableListOf<LoanCloseAsRescheduledAction>()
        setContent {
            KptTheme {
                LoanCloseAsRescheduledContent(
                    state = LoanCloseAsRescheduledState(
                        loanId = 7,
                        transactionDate = TEST_MILLIS,
                        dialogState = LoanCloseAsRescheduledState.DialogState.ShowStatusDialog(
                            status = ResultStatus.FAILURE,
                            msg = "Loan closure date cannot be before disbursement date",
                        ),
                    ),
                    loan = activeLoan,
                    onAction = { actions += it },
                )
            }
        }

        onNodeWithText("Closure Failed").assertIsDisplayed()
        onNodeWithText("Loan closure date cannot be before disbursement date").assertIsDisplayed()
        onNodeWithText("Continue").performClick()
        assertEquals(listOf<LoanCloseAsRescheduledAction>(LoanCloseAsRescheduledAction.CloseDialog), actions)
    }

    private companion object {
        const val TEST_MILLIS = 1_760_000_000_000L
    }
}
