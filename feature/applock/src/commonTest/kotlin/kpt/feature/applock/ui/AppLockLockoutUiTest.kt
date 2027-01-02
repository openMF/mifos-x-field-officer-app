/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import kpt.core.designsystem.theme.KptTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The two states Phase 4 added to the lock screen (ui.yaml#locked_out, #data_wiped), rendered from state so the
 * test needs neither Koin nor a vault: the pad is disabled and the message counts the FailedAttemptTracker delay
 * down while locked out; setup after a wipe shows the notice.
 */
@OptIn(ExperimentalTestApi::class)
class AppLockLockoutUiTest {

    @Test
    fun lockedOutDisablesThePadAndShowsTheCountdown() = runComposeUiTest {
        val state = AppLockState(
            mode = LockMode.Unlock,
            step = LockStep.Passcode,
            message = PadMessage.LockedOut(remainingSeconds = 29, attemptsBeforeWipe = 5),
            lockedOut = true,
        )
        setContent { KptTheme { AppLockContent(state = state, onAction = {}) } }

        onNodeWithTag(AppLockTestTags.PASSCODE_MESSAGE).assertIsDisplayed().assertTextContains("0:29", substring = true)
        onNodeWithTag(AppLockTestTags.key(1)).assertIsNotEnabled()
    }

    @Test
    fun aWrongPasscodeKeepsThePadEnabled() = runComposeUiTest {
        val state = AppLockState(
            mode = LockMode.Unlock,
            step = LockStep.Passcode,
            message = PadMessage.Wrong(attemptsLeft = 2),
        )
        setContent { KptTheme { AppLockContent(state = state, onAction = {}) } }

        onNodeWithTag(AppLockTestTags.key(1)).assertIsEnabled()
    }

    @Test
    fun setupAfterAWipeShowsTheNotice() = runComposeUiTest {
        val state = AppLockState(mode = LockMode.Setup, step = LockStep.Create, wipedNotice = true)
        setContent { KptTheme { AppLockContent(state = state, onAction = {}) } }

        onNodeWithTag(AppLockTestTags.DATA_WIPED).assertIsDisplayed()
    }

    @Test
    fun theCountdownFormatsAsMinutesAndSeconds() {
        assertEquals("0:29", formatCountdown(29))
        assertEquals("1:00", formatCountdown(60))
        assertEquals("5:00", formatCountdown(300))
        assertEquals("15:00", formatCountdown(900))
    }
}
