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
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kpt.core.designsystem.theme.KptTheme

// One preview per page and per in-place state, at the size each platform actually uses — each is a Roborazzi
// golden (feature/onboarding/src/desktopTest/resources/screenshots/onboarding/<name>.png). `internal`, not private:
// AndroidComposablePreviewScanner only sees internal/public previews. Heroes render as their still key frame
// (reduceMotion = true), so goldens are deterministic.

/** A phone (Stitch mobile screens are 412 wide). */
@Composable
private fun Phone(state: OnboardingState) {
    KptTheme {
        Box(Modifier.size(width = 412.dp, height = 915.dp)) {
            OnboardingScreenContent(state = state, callbacks = OnboardingCallbacks(), reduceMotion = true)
        }
    }
}

/** The desktop / web window — 1024x768 is the render window, still the expanded layout (Stitch: 1440 wide). */
@Composable
internal fun Wide(state: OnboardingState) {
    KptTheme {
        Box(Modifier.size(width = 1024.dp, height = 768.dp)) {
            OnboardingScreenContent(state = state, callbacks = OnboardingCallbacks(), reduceMotion = true)
        }
    }
}

private fun mobile(page: OnboardingPage, block: OnboardingState.() -> OnboardingState = { this }) =
    OnboardingState(platform = OnboardingPlatform.Mobile)
        .let { it.copy(pageIndex = it.pages.indexOf(page)) }
        .block()

internal fun desktop(page: OnboardingPage, block: OnboardingState.() -> OnboardingState = { this }) =
    OnboardingState(platform = OnboardingPlatform.Desktop)
        .let { it.copy(pageIndex = it.pages.indexOf(page)) }
        .block()

internal fun web(page: OnboardingPage) =
    OnboardingState(platform = OnboardingPlatform.Web).let { it.copy(pageIndex = it.pages.indexOf(page)) }

// ── mobile ──

@Preview
@Composable
internal fun OnboardingMobileOfflinePreview() = Phone(mobile(OnboardingPage.Offline))

@Preview
@Composable
internal fun OnboardingMobilePlannedPreview() = Phone(mobile(OnboardingPage.Planned))

@Preview
@Composable
internal fun OnboardingMobileCapturePreview() = Phone(mobile(OnboardingPage.Capture))

/** The last intro page: its button reads "Get started". */
@Preview
@Composable
internal fun OnboardingMobileRolePreview() = Phone(mobile(OnboardingPage.Role))

/** Before you start, nothing asked yet. */
@Preview
@Composable
internal fun OnboardingMobilePermissionsPreview() = Phone(mobile(OnboardingPage.Permissions))

/** Before you start after answers: location allowed, camera refused, notifications refused for good. */
@Preview
@Composable
internal fun OnboardingMobilePermissionsAnsweredPreview() = Phone(
    mobile(OnboardingPage.Permissions) {
        copy(
            permissions = mapOf(
                OnboardingPermission.Location to OnboardingPermissionStatus.Granted,
                OnboardingPermission.Camera to OnboardingPermissionStatus.Denied,
                OnboardingPermission.Notifications to OnboardingPermissionStatus.DeniedPermanently,
            ),
        )
    },
)

/** The page a first run actually lands on: both switches OFF, "Continue without sharing". */
@Preview
@Composable
internal fun OnboardingMobilePrivacyPreview() = Phone(mobile(OnboardingPage.Privacy))

/** One switch on: the secondary button reads "Continue with my choices". */
@Preview
@Composable
internal fun OnboardingMobilePrivacyChoiceOnPreview() = Phone(mobile(OnboardingPage.Privacy) { copy(analytics = true) })

@Preview
@Composable
internal fun OnboardingMobilePrivacySaveFailedPreview() =
    Phone(mobile(OnboardingPage.Privacy) { copy(saveFailed = true) })

/** A phone platform on a tablet keeps the mobile pages in the split layout. */
@Preview
@Composable
internal fun OnboardingMobileTabletPreview() = Wide(mobile(OnboardingPage.Planned))
