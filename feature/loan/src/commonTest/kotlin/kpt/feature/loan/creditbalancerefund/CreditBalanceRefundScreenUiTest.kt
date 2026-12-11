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

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.datetime.LocalDate
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class CreditBalanceRefundScreenUiTest {
    private val details = ScreenState.Content(RefundDetails(null, "0007", LocalDate(2026, 1, 1), 100.0, "USD", 2))

    @Test
    fun aMissingClientNameDoesNotHideTheForm() = runComposeUiTest {
        setContent { KptTheme { CreditBalanceRefundContent(CreditBalanceRefundState(), details) {} } }
        onNodeWithText("Client Name").assertIsDisplayed()
        onNodeWithTag(CreditBalanceRefundTestTags.AMOUNT).assertIsDisplayed()
        onNodeWithTag(CreditBalanceRefundTestTags.SUBMIT).performScrollTo().assertIsEnabled()
    }

    @Test
    fun submitIsDisabledWhileTheRefundIsInFlight() = runComposeUiTest {
        setContent {
            KptTheme { CreditBalanceRefundContent(CreditBalanceRefundState(isSubmitting = true), details) {} }
        }
        onNodeWithTag(CreditBalanceRefundTestTags.SUBMIT).assertIsNotEnabled()
    }

    @Test
    fun cachedDetailsAreVisibleOfflineAndSubmitIsDisabled() = runComposeUiTest {
        setContent {
            KptTheme { CreditBalanceRefundContent(CreditBalanceRefundState(), details, isOnline = false) {} }
        }
        onNodeWithText("Reconnect to submit a refund.").assertIsDisplayed()
        onNodeWithTag(CreditBalanceRefundTestTags.SUBMIT).assertIsNotEnabled()
    }
}
