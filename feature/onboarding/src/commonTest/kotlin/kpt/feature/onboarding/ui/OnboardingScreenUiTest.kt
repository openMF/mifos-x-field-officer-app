/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.onboarding.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kpt.core.designsystem.theme.KptTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Renders [OnboardingScreenContent] over state the test drives, so each assertion is about what the officer sees
 * and which intent a tap sends — the persistence itself is pinned by [OnboardingViewModelTest]. Heroes render their
 * still key frame (reduceMotion) so nothing animates under test.
 */
@OptIn(ExperimentalTestApi::class)
class OnboardingScreenUiTest {

    private fun at(platform: OnboardingPlatform, page: OnboardingPage) =
        OnboardingState(platform = platform).let { it.copy(pageIndex = it.pages.indexOf(page)) }

    @Test
    fun theMobileIntroShowsHeroSkipDotsAndNext() = runComposeUiTest {
        val sent = mutableListOf<OnboardingAction>()
        setContent { Phone(at(OnboardingPlatform.Mobile, OnboardingPage.Offline), sent::add) }

        onNodeWithTag(OnboardingTestTags.HERO).assertIsDisplayed()
        // Title + body are merged into one announcement for screen readers, so the tag lives in the unmerged tree.
        onNodeWithTag(OnboardingTestTags.TITLE, useUnmergedTree = true).assertIsDisplayed()
        onNodeWithTag(OnboardingTestTags.PAGE_INDICATOR).assertIsDisplayed()
        onNodeWithTag(OnboardingTestTags.NEXT).assertTextEquals("Next").performClick()
        onNodeWithTag(OnboardingTestTags.SKIP).performClick()

        assertEquals(listOf(OnboardingAction.Next, OnboardingAction.Skip), sent)
    }

    @Test
    fun theLastMobileIntroReadsGetStarted() = runComposeUiTest {
        setContent { Phone(at(OnboardingPlatform.Mobile, OnboardingPage.Role)) {} }
        onNodeWithTag(OnboardingTestTags.NEXT).assertTextEquals("Get started")
    }

    @Test
    fun beforeYouStartAsksPerRowAndNeverBlocks() = runComposeUiTest {
        val sent = mutableListOf<OnboardingAction>()
        val asked = mutableListOf<OnboardingPermission>()
        setContent {
            Phone(
                state = at(OnboardingPlatform.Mobile, OnboardingPage.Permissions),
                onAction = sent::add,
                onRequestPermission = asked::add,
            )
        }

        onNodeWithTag(OnboardingTestTags.PERMISSIONS_TITLE).assertIsDisplayed()
        onNodeWithTag(OnboardingTestTags.SKIP).assertDoesNotExist()
        onNodeWithTag(OnboardingTestTags.PERMISSION_CAMERA).performScrollTo()
        onNodeWithTag(OnboardingTestTags.PERMISSIONS_CONTINUE).performClick()
        onNodeWithTag(OnboardingTestTags.PERMISSIONS_NOT_NOW).performClick()

        assertEquals(listOf<OnboardingAction>(OnboardingAction.PermissionsDone, OnboardingAction.PermissionsDone), sent)
        assertEquals(emptyList<OnboardingPermission>(), asked)
    }

    @Test
    fun aRefusedForGoodPermissionOffersSettings() = runComposeUiTest {
        val opened = mutableListOf<OnboardingPermission>()
        val state = at(OnboardingPlatform.Mobile, OnboardingPage.Permissions).copy(
            permissions = mapOf(OnboardingPermission.Camera to OnboardingPermissionStatus.DeniedPermanently),
        )
        setContent { Phone(state = state, onOpenAppSettings = opened::add) }

        onNodeWithTag(OnboardingTestTags.PERMISSION_DENIED, useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        onNodeWithTag(OnboardingTestTags.OPEN_SETTINGS, useUnmergedTree = true).performClick()
        assertEquals(listOf(OnboardingPermission.Camera), opened)
    }

    @Test
    fun theWideLayoutShowsStepperBackAndPoweredBy() = runComposeUiTest {
        val sent = mutableListOf<OnboardingAction>()
        setContent { Wide(at(OnboardingPlatform.Desktop, OnboardingPage.DeskApprove), sent::add) }

        onNodeWithTag(OnboardingTestTags.STEPPER).assertIsDisplayed()
        onNodeWithTag(OnboardingTestTags.POWERED_BY).assertIsDisplayed()
        onNodeWithTag(OnboardingTestTags.PAGE_INDICATOR).assertDoesNotExist()
        onNodeWithTag(OnboardingTestTags.BACK).performClick()

        assertEquals(listOf<OnboardingAction>(OnboardingAction.Previous), sent)
    }

    @Test
    fun theDesktopLastStepOffersNotifications() = runComposeUiTest {
        setContent { Wide(at(OnboardingPlatform.Desktop, OnboardingPage.DeskOffline)) {} }
        onNodeWithTag(OnboardingTestTags.DESKTOP_NOTIFICATIONS).assertIsDisplayed()
        onNodeWithTag(OnboardingTestTags.NEXT).assertTextEquals("Get started")
    }

    @Test
    fun theWebLastStepShowsTheInstallQrCode() = runComposeUiTest {
        setContent { Wide(at(OnboardingPlatform.Web, OnboardingPage.WebApp)) {} }
        onNodeWithTag(OnboardingTestTags.STORE_BADGES).assertIsDisplayed()
        onNodeWithTag(OnboardingTestTags.INSTALL_QR).assertIsDisplayed()
    }

    @Test
    fun thePrivacyPageStartsWithBothSwitchesOffAndNoSkip() = runComposeUiTest {
        setContent { Phone(at(OnboardingPlatform.Mobile, OnboardingPage.Privacy)) {} }

        onNodeWithTag(OnboardingTestTags.ANALYTICS_SWITCH).performScrollTo().assertIsOff()
        onNodeWithTag(OnboardingTestTags.CRASH_REPORTS_SWITCH).performScrollTo().assertIsOff()
        onNodeWithTag(OnboardingTestTags.SKIP).assertDoesNotExist()
        onNodeWithTag(OnboardingTestTags.AGREEMENT).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun bothFinishingButtonsAreOfferedAndSendDistinctIntents() = runComposeUiTest {
        val sent = mutableListOf<OnboardingAction>()
        setContent { Phone(at(OnboardingPlatform.Mobile, OnboardingPage.Privacy), sent::add) }

        // Pinned to the bottom bar: both are on screen without scrolling, so neither can be scrolled out of sight.
        onNodeWithTag(OnboardingTestTags.ALLOW_GET_STARTED).assertIsDisplayed().performClick()
        onNodeWithTag(OnboardingTestTags.CONTINUE_CHOICES).assertIsDisplayed().performClick()

        assertEquals(listOf(OnboardingAction.AllowAll, OnboardingAction.ContinueWithChoices), sent)
    }

    @Test
    fun theSecondaryButtonNamesWhatItWillDo() = runComposeUiTest {
        var state by mutableStateOf(at(OnboardingPlatform.Mobile, OnboardingPage.Privacy))
        setContent {
            Phone(
                state = state,
                onAction = { action ->
                    if (action is OnboardingAction.SetCrashReports) state = state.copy(crashReports = action.granted)
                },
            )
        }
        val secondary = onNodeWithTag(OnboardingTestTags.CONTINUE_CHOICES)

        secondary.assertTextEquals("Continue without sharing")
        onNodeWithTag(OnboardingTestTags.CRASH_REPORTS_SWITCH).performScrollTo().performClick()
        onNodeWithTag(OnboardingTestTags.CRASH_REPORTS_SWITCH).assertIsOn()
        secondary.assertTextEquals("Continue with my choices")
    }

    @Test
    fun connectToYourInstanceOpensServerConfig() = runComposeUiTest {
        var opened = 0
        setContent {
            Phone(state = at(OnboardingPlatform.Mobile, OnboardingPage.Privacy), onOpenServerConfig = { opened++ })
        }
        onNodeWithTag(OnboardingTestTags.CONNECT_INSTANCE).performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun aFailedSaveIsShown() = runComposeUiTest {
        setContent { Phone(at(OnboardingPlatform.Mobile, OnboardingPage.Privacy).copy(saveFailed = true)) {} }
        // Shown in the bottom bar, right above the buttons that retry.
        onNodeWithTag(OnboardingTestTags.SAVE_FAILED).assertIsDisplayed()
    }

    @Composable
    private fun Phone(
        state: OnboardingState,
        onAction: (OnboardingAction) -> Unit = {},
        onRequestPermission: (OnboardingPermission) -> Unit = {},
        onOpenAppSettings: (OnboardingPermission) -> Unit = {},
        onOpenServerConfig: () -> Unit = {},
    ) = KptTheme {
        Box(Modifier.size(width = 412.dp, height = 915.dp)) {
            OnboardingScreenContent(
                state = state,
                callbacks = OnboardingCallbacks(
                    onAction = onAction,
                    onRequestPermission = onRequestPermission,
                    onOpenAppSettings = onOpenAppSettings,
                    onOpenServerConfig = onOpenServerConfig,
                ),
                reduceMotion = true,
            )
        }
    }

    @Composable
    private fun Wide(state: OnboardingState, onAction: (OnboardingAction) -> Unit) = KptTheme {
        Box(Modifier.size(width = 1024.dp, height = 768.dp)) {
            OnboardingScreenContent(
                state = state,
                callbacks = OnboardingCallbacks(onAction = onAction),
                reduceMotion = true,
            )
        }
    }
}
