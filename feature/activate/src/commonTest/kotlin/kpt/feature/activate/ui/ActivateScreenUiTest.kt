/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.activate.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import kotlinx.datetime.LocalDate
import kpt.core.designsystem.theme.KptTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ActivateScreenUiTest {

    @Test
    fun theActivationDateIsTheServersBusinessDate() = runComposeUiTest {
        setContent {
            KptTheme {
                ActivateContent(
                    state = ActivateState(id = 7, businessDate = LocalDate(2026, 3, 5)),
                    onAction = {},
                    onBackPressed = {},
                )
            }
        }
        onNodeWithText("05-03-2026").assertExists()
    }
}
