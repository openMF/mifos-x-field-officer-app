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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.layout.AdaptivePreview
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.applock.AutoLockTimer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * RENDER-level cover for what `AppLockViewModelTest` cannot see: which parts of the D3 frames show in each state, and
 * that each control sends its action (ui.yaml#components on_click). The state machine is the view model test's.
 */
@OptIn(ExperimentalTestApi::class)
class AppLockScreenUiTest {

    private val irving = Officer("Irving", "IZ", "fieldofficer", "mifos-bank-1")
    private val locked = AppLockState(
        mode = LockMode.Unlock,
        step = LockStep.Locked,
        officer = irving,
        biometricAvailable = true,
        biometricEnabled = true,
    )
    private val security = AppLockState(mode = LockMode.Security, step = LockStep.Security, officer = irving)
    private val sent = mutableListOf<AppLockAction>()

    // 760dp tall: the test window is 768px, and a frame taller than it would put the bottom off-screen.
    private fun screen(state: AppLockState, width: Dp = 412.dp, height: Dp = 760.dp) = @Composable {
        AdaptivePreview(width = width, height = height) {
            KptTheme(darkTheme = false) { AppLockContent(state = state, onAction = { sent += it }) }
        }
    }

    @Test
    fun theLockOffersOnePlatformUnlockGreetsByNameAndShowsNoPad() = runComposeUiTest {
        setContent(screen(locked))
        onNodeWithTag(AppLockTestTags.WELCOME).assertTextEquals("Welcome back, Irving")
        onNodeWithTag(AppLockTestTags.ACCOUNT).assertTextEquals("fieldofficer · mifos-bank-1")
        onNodeWithTag(AppLockTestTags.UNLOCK_BIOMETRIC).assertIsDisplayed()
        onNodeWithTag(AppLockTestTags.NUMBER_PAD).assertDoesNotExist()

        onNodeWithTag(AppLockTestTags.UNLOCK_BIOMETRIC).performClick()
        onNodeWithTag(AppLockTestTags.USE_PASSCODE).performClick()
        assertEquals(AppLockAction.UsePasscode, sent.last())
        assertEquals(true, sent.first() is AppLockAction.UnlockBiometric)
    }

    @Test
    fun aTapOnTheLockNeverFallsThroughToTheScreenBehind() = runComposeUiTest {
        // The lock is drawn OVER the navigation, so the covered screen is still composed underneath. A
        // tap on the lock's non-interactive area (the heading) must be swallowed, never passed through
        // to that screen — otherwise the back-stack screen stays clickable behind the lock (the bug).
        var behindTaps = 0
        setContent {
            AdaptivePreview(width = 412.dp, height = 760.dp) {
                KptTheme(darkTheme = false) {
                    Box(Modifier.fillMaxSize()) {
                        // Stand-in for the screen behind the lock: every pixel is clickable.
                        Box(Modifier.fillMaxSize().testTag("behind_screen").clickable { behindTaps++ })
                        AppLockContent(state = locked, onAction = { sent += it })
                    }
                }
            }
        }

        // Tap the "Welcome back" heading — a plain Text, the exact element the bug was reported on.
        onNodeWithTag(AppLockTestTags.WELCOME).performClick()
        assertEquals(0, behindTaps, "a tap on the lock fell through to the screen behind")

        // The lock's OWN controls must still work (the swallow runs after the controls, so they win).
        onNodeWithTag(AppLockTestTags.UNLOCK_BIOMETRIC).performClick()
        assertTrue(sent.any { it is AppLockAction.UnlockBiometric }, "lock control stopped working")
        assertEquals(0, behindTaps, "the lock-control tap also fell through")
    }

    @Test
    fun theFixedCreditShowsOnTheLockAndInSetupButNotInSecurity() = runComposeUiTest {
        var state by mutableStateOf(locked)
        setContent {
            AdaptivePreview(width = 412.dp, height = 760.dp) {
                KptTheme(darkTheme = false) { AppLockContent(state = state, onAction = {}) }
            }
        }
        onNodeWithTag(AppLockTestTags.POWERED_BY).assertTextEquals("Powered by Mifos Initiative")
        state = AppLockState(mode = LockMode.Setup, step = LockStep.Create)
        waitForIdle()
        onNodeWithTag(AppLockTestTags.POWERED_BY).assertIsDisplayed()
        state = security
        waitForIdle()
        onNodeWithTag(AppLockTestTags.POWERED_BY).assertDoesNotExist()
    }

    @Test
    fun theKeysAndBackspaceSendTheirActions() = runComposeUiTest {
        setContent(screen(locked.copy(step = LockStep.Passcode)))
        onNodeWithTag(AppLockTestTags.key(2)).performClick()
        onNodeWithTag(AppLockTestTags.key(0)).performClick()
        onNodeWithTag(AppLockTestTags.BACKSPACE).performClick()
        assertEquals(listOf(AppLockAction.Key(2), AppLockAction.Key(0), AppLockAction.Backspace), sent)
    }

    @Test
    fun aWrongPasscodeSaysHowManyAttemptsAreLeft() = runComposeUiTest {
        setContent(screen(locked.copy(step = LockStep.Passcode, message = PadMessage.Wrong(attemptsLeft = 3))))
        onNodeWithTag(AppLockTestTags.PASSCODE_MESSAGE).assertTextEquals("Wrong passcode. 3 attempts left.")
    }

    @Test
    fun forgotAndNotYouBothLeadToSignIn() = runComposeUiTest {
        setContent(screen(locked.copy(step = LockStep.Passcode)))
        // Below the 760dp test window under a pad: scrolled to, as an officer would.
        onNodeWithTag(AppLockTestTags.FORGOT).performClick()
        onNodeWithTag(AppLockTestTags.SWITCH_ACCOUNT).performClick()
        assertEquals(listOf<AppLockAction>(AppLockAction.Forgot, AppLockAction.SwitchAccount), sent)
    }

    @Test
    fun aChangedBiometricIsExplainedAboveThePad() = runComposeUiTest {
        setContent(screen(locked.copy(step = LockStep.Passcode, biometricChanged = true)))
        onNodeWithTag(AppLockTestTags.BIOMETRIC_CHANGED).assertIsDisplayed()
        onNodeWithTag(AppLockTestTags.UNLOCK_BIOMETRIC).assertDoesNotExist()
    }

    @Test
    fun signingOutCoversTheScreenWithTheProgressOverlay() = runComposeUiTest {
        setContent(screen(locked.copy(step = LockStep.Passcode, signingOut = true)))
        onNodeWithTag(AppLockTestTags.PROGRESS).assertIsDisplayed()
        onNodeWithTag(AppLockTestTags.FORGOT).assertIsNotEnabled()
    }

    @Test
    fun setupConfirmsAndTheOfferNamesThePlatformMethod() = runComposeUiTest {
        setContent(screen(AppLockState(mode = LockMode.Setup, step = LockStep.BiometricOffer)))
        onNodeWithTag(AppLockTestTags.BIOMETRIC_TITLE).assertTextEquals("Unlock with fingerprint?")
        onNodeWithTag(AppLockTestTags.NOT_NOW).performClick()
        assertEquals(listOf<AppLockAction>(AppLockAction.NotNow), sent)
    }

    @Test
    fun aMismatchReplacesTheLineUnderTheTitle() = runComposeUiTest {
        setContent(screen(AppLockState(mode = LockMode.Setup, step = LockStep.Create, message = PadMessage.Mismatch)))
        onNodeWithTag(AppLockTestTags.PASSCODE_TITLE).assertTextEquals("Create a passcode")
        onNodeWithTag(AppLockTestTags.PASSCODE_MESSAGE).assertTextEquals("Passcodes don't match. Try again.")
    }

    @Test
    fun securityDisablesTimersLooserThanThePolicyAndSaysWhy() = runComposeUiTest {
        setContent(screen(security.copy(autoLock = AutoLockTimer.M1, maxAutoLock = AutoLockTimer.M1)))
        onNodeWithTag(AppLockTestTags.autolock(AutoLockTimer.M5.name)).assertIsNotEnabled()
        onNodeWithTag(AppLockTestTags.POLICY_NOTE).assertIsDisplayed()
        onNodeWithTag(AppLockTestTags.autolock(AutoLockTimer.S30.name)).performClick()
        assertEquals(listOf<AppLockAction>(AppLockAction.SetAutoLock(AutoLockTimer.S30)), sent)
    }

    @Test
    fun withoutABiometricSecurityHasNoSwitchButOffersChangePasscode() = runComposeUiTest {
        setContent(screen(security.copy(biometricAvailable = false)))
        onNodeWithTag(AppLockTestTags.BIOMETRIC_SWITCH).assertDoesNotExist()
        onNodeWithTag(AppLockTestTags.POLICY_NOTE).assertDoesNotExist()
        onNodeWithTag(AppLockTestTags.CHANGE_PASSCODE).performClick()
        assertEquals(listOf<AppLockAction>(AppLockAction.ChangePasscode), sent)
    }

    /** lg: the keys are 64dp and the band becomes the start pane. */
    @Test
    fun onAWideWindowTheBrandIsTheStartPane() = runComposeUiTest {
        setContent(screen(locked.copy(step = LockStep.Passcode), 1000.dp, 760.dp))
        onNodeWithTag(AppLockTestTags.BRAND_BAND).assertIsDisplayed()
        onNodeWithTag(AppLockTestTags.key(5)).assertIsDisplayed()
    }

    @Test
    fun theWholePadAndItsLinksFitOnAShortPhoneWithoutScrolling() = runComposeUiTest {
        // User, 2026-12-09: the passcode screen is one screen — nothing below the fold. 412×640 is a small phone.
        setContent(screen(locked.copy(step = LockStep.Passcode), 412.dp, 640.dp))
        listOf(AppLockTestTags.key(1), AppLockTestTags.key(0), AppLockTestTags.BACKSPACE, AppLockTestTags.FORGOT)
            .forEach { tag ->
                val bounds = onNodeWithTag(tag).getBoundsInRoot()
                // A clipped key reports zero size, so "ends above the fold" alone would pass it.
                val tall = bounds.bottom - bounds.top
                assertTrue(tall >= 44.dp, "$tag is $tall tall — clipped or below a tap target")
                assertTrue(bounds.bottom <= 640.dp, "$tag ends at ${bounds.bottom}, below the 640dp window")
            }
    }

    @Test
    fun creatingAPasscodeOffersItsLengthAndTheDotsFollowIt() = runComposeUiTest {
        setContent(screen(AppLockState(mode = LockMode.Setup, step = LockStep.Create, length = 6), 412.dp, 640.dp))
        onNodeWithTag(AppLockTestTags.length(8)).performClick()
        assertEquals(AppLockAction.SetLength(8), sent.last())
        onNodeWithTag(AppLockTestTags.PASSCODE_DOTS).assertContentDescriptionEquals("0 of 6 digits entered")
        val backspace = onNodeWithTag(AppLockTestTags.BACKSPACE).getBoundsInRoot()
        assertTrue((backspace.bottom - backspace.top) >= 44.dp && backspace.bottom <= 640.dp, "backspace at $backspace")
    }
}
