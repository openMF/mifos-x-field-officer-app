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

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

@OptIn(ExperimentalTestApi::class)
class LoanRecoverGuaranteesScreenUiTest {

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
    fun activeLoanDisplaysSummaryWarningAndEnabledSubmitButton() = runComposeUiTest {
        val actions = mutableListOf<LoanRecoverGuaranteesAction>()
        setContent {
            KptTheme {
                LoanRecoverGuaranteesContent(
                    state = LoanRecoverGuaranteesState(loanId = 7),
                    loan = activeLoan,
                    onAction = { actions += it },
                )
            }
        }
        onNodeWithTag(LoanRecoverGuaranteesTestTags.SUMMARY_CARD).assertIsDisplayed()
        onNodeWithTag(LoanRecoverGuaranteesTestTags.WARNING_CARD).assertIsDisplayed()
        onNodeWithText("Priya Sharma").assertIsDisplayed()
        onNodeWithText("Loan ID: #000000042").assertIsDisplayed()
        onNodeWithTag(LoanRecoverGuaranteesTestTags.SUBMIT_BUTTON).assertIsEnabled().performClick()
        assertEquals(listOf<LoanRecoverGuaranteesAction>(LoanRecoverGuaranteesAction.RequestRecover), actions)
    }

    @Test
    fun inactiveLoanDisablesSubmitButton() = runComposeUiTest {
        val pendingLoan = ScreenState.Content(
            LoanWithAssociations(
                id = 7,
                accountNo = "000000042",
                clientName = "Priya Sharma",
                status = LoanStatus(pendingApproval = true),
            ),
        )
        setContent {
            KptTheme {
                LoanRecoverGuaranteesContent(
                    state = LoanRecoverGuaranteesState(loanId = 7),
                    loan = pendingLoan,
                    onAction = {},
                )
            }
        }
        onNodeWithTag(LoanRecoverGuaranteesTestTags.SUBMIT_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun confirmDialogRendersAndDispatchesConfirmAndCancel() = runComposeUiTest {
        val actions = mutableListOf<LoanRecoverGuaranteesAction>()
        setContent {
            KptTheme {
                LoanRecoverGuaranteesContent(
                    state = LoanRecoverGuaranteesState(loanId = 7, showConfirmDialog = true),
                    loan = activeLoan,
                    onAction = { actions += it },
                )
            }
        }
        onNodeWithTag(LoanRecoverGuaranteesTestTags.CONFIRM_DIALOG).assertIsDisplayed()
        onNodeWithTag(LoanRecoverGuaranteesTestTags.CONFIRM_BUTTON).performClick()
        onNodeWithTag(LoanRecoverGuaranteesTestTags.CANCEL_BUTTON).performClick()
        assertEquals(
            listOf(
                LoanRecoverGuaranteesAction.ConfirmRecover,
                LoanRecoverGuaranteesAction.DismissConfirm,
            ),
            actions,
        )
    }

    @Test
    fun statusDialogDispatchesNavigateBackOnSuccessAndCloseOnFailure() = runComposeUiTest {
        val successActions = mutableListOf<LoanRecoverGuaranteesAction>()
        setContent {
            KptTheme {
                LoanRecoverGuaranteesContent(
                    state = LoanRecoverGuaranteesState(
                        loanId = 7,
                        dialogState = LoanRecoverGuaranteesState.DialogState.ShowStatusDialog(
                            status = ResultStatus.SUCCESS,
                        ),
                    ),
                    loan = activeLoan,
                    onAction = { successActions += it },
                )
            }
        }
        onNodeWithTag(LoanRecoverGuaranteesTestTags.STATUS_DIALOG).assertIsDisplayed()
        onNodeWithText("Guarantees Recovered").assertIsDisplayed()
        onNodeWithText("Continue").performClick()
        assertEquals(listOf<LoanRecoverGuaranteesAction>(LoanRecoverGuaranteesAction.NavigateBack), successActions)
    }

    @Test
    fun failureDialogShowsReasonAndContinueDismisses() = runComposeUiTest {
        val actions = mutableListOf<LoanRecoverGuaranteesAction>()
        setContent {
            KptTheme {
                LoanRecoverGuaranteesContent(
                    state = LoanRecoverGuaranteesState(
                        loanId = 7,
                        dialogState = LoanRecoverGuaranteesState.DialogState.ShowStatusDialog(
                            status = ResultStatus.FAILURE,
                            msg = "Guarantor balance is insufficient",
                        ),
                    ),
                    loan = activeLoan,
                    onAction = { actions += it },
                )
            }
        }
        onNodeWithText("Recovery Failed").assertIsDisplayed()
        onNodeWithText("Guarantor balance is insufficient").assertIsDisplayed()
        onNodeWithText("Continue").performClick()
        assertEquals(listOf<LoanRecoverGuaranteesAction>(LoanRecoverGuaranteesAction.CloseDialog), actions)
    }
}
