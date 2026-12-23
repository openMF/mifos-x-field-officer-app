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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

// Desktop and web onboarding previews (the mobile ones and the shared frames are in OnboardingScreenPreview.kt).

// ── desktop ──

@Preview
@Composable
internal fun OnboardingDesktopGlancePreview() = Wide(desktop(OnboardingPage.DeskGlance))

@Preview
@Composable
internal fun OnboardingDesktopApprovePreview() = Wide(desktop(OnboardingPage.DeskApprove))

@Preview
@Composable
internal fun OnboardingDesktopOfflinePreview() = Wide(desktop(OnboardingPage.DeskOffline))

@Preview
@Composable
internal fun OnboardingDesktopOfflineAllowedPreview() = Wide(
    desktop(OnboardingPage.DeskOffline) {
        copy(permissions = mapOf(OnboardingPermission.Notifications to OnboardingPermissionStatus.Granted))
    },
)

@Preview
@Composable
internal fun OnboardingDesktopOfflineDeclinedPreview() = Wide(
    desktop(OnboardingPage.DeskOffline) {
        copy(permissions = mapOf(OnboardingPermission.Notifications to OnboardingPermissionStatus.Denied))
    },
)

@Preview
@Composable
internal fun OnboardingDesktopPrivacyPreview() = Wide(desktop(OnboardingPage.Privacy))

// ── web ──

@Preview
@Composable
internal fun OnboardingWebBrowserPreview() = Wide(web(OnboardingPage.WebBrowser))

@Preview
@Composable
internal fun OnboardingWebRolePreview() = Wide(web(OnboardingPage.WebRole))

/** Store badges (Play only — no App Store link yet) and the install QR code. */
@Preview
@Composable
internal fun OnboardingWebAppPreview() = Wide(web(OnboardingPage.WebApp))

@Preview
@Composable
internal fun OnboardingWebPrivacyPreview() = Wide(web(OnboardingPage.Privacy))
