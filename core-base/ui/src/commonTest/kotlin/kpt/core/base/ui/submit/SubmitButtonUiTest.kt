/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.ui.submit

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kpt.core.base.store.submit.SubmitState
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Locks the [SubmitButton] contract: enabled + progress are derived from [SubmitState], the
 * caller's own gate is ANDed in, and a click only fires when the button is enabled.
 */
@OptIn(ExperimentalTestApi::class)
class SubmitButtonUiTest {

    @Test
    fun idleAndValidIsEnabledAndClicks() = runComposeUiTest {
        var clicks = 0
        setContent {
            SubmitButton(
                state = SubmitState.Idle,
                onClick = { clicks++ },
                modifier = Modifier.testTag(BUTTON),
            ) { Text("Save") }
        }
        onNodeWithTag(BUTTON).assertIsEnabled().performClick()
        assertEquals(1, clicks)
        onNodeWithTag(SubmitButtonTestTags.PROGRESS).assertDoesNotExist()
    }

    @Test
    fun submittingDisablesAndShowsProgress() = runComposeUiTest {
        var clicks = 0
        setContent {
            SubmitButton(
                state = SubmitState.Submitting(),
                onClick = { clicks++ },
                modifier = Modifier.testTag(BUTTON),
            ) { Text("Save") }
        }
        onNodeWithTag(BUTTON).assertIsNotEnabled()
        onNodeWithTag(SubmitButtonTestTags.PROGRESS, useUnmergedTree = true).assertExists()
        assertEquals(0, clicks)
    }

    @Test
    fun theCallersGateIsAndedIn() = runComposeUiTest {
        setContent {
            SubmitButton(
                state = SubmitState.Idle,
                onClick = {},
                enabled = false,
                modifier = Modifier.testTag(BUTTON),
            ) { Text("Save") }
        }
        onNodeWithTag(BUTTON).assertIsNotEnabled()
    }

    private companion object {
        const val BUTTON = "submit"
    }
}
