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

/**
 * Stable handles for the onboarding screen — the Preview, the Compose UI test and the Maestro flow
 * (idea-layer/screens/onboarding/maestro) all read these, never a hand-typed string. Names match
 * ui.yaml#components[].testTag.
 */
object OnboardingTestTags {
    /** The screen root. */
    const val SCREEN = "onboarding_pager"

    /** The hero illustration (key frame + Lottie overlay). */
    const val HERO = "onboarding_hero"

    /** The small hero on Before you start and the privacy page. */
    const val HERO_SMALL = "onboarding_hero_small"

    /** The institution logo + name, top start. */

    /** Skip, on the intro and step pages. */
    const val SKIP = "onboarding_skip"

    /** The 1 · 2 · 3 · 4 stepper (wide layouts). */
    const val STEPPER = "onboarding_stepper"

    /** The page's title. */
    const val TITLE = "onboarding_title"

    /** The page's body. */
    const val BODY = "onboarding_body"

    /** The page dots (compact layouts). */
    const val PAGE_INDICATOR = "onboarding_page_indicator"

    /** Back (wide layouts, from the second step). */
    const val BACK = "onboarding_back"

    /** Next / Get started. */
    const val NEXT = "onboarding_next"

    /** "Before you start". */
    const val PERMISSIONS_TITLE = "onboarding_permissions_title"

    /** The Location row. */
    const val PERMISSION_LOCATION = "onboarding_permission_location"

    /** The Camera row. */
    const val PERMISSION_CAMERA = "onboarding_permission_camera"

    /** The Notifications row. */
    const val PERMISSION_NOTIFICATIONS = "onboarding_permission_notifications"

    /** A refused row's help text. */
    const val PERMISSION_DENIED = "onboarding_permission_denied"

    /** A refused row's Settings button. */
    const val OPEN_SETTINGS = "onboarding_open_settings"

    /** Continue on Before you start. */
    const val PERMISSIONS_CONTINUE = "onboarding_permissions_continue"

    /** Not now on Before you start. */
    const val PERMISSIONS_NOT_NOW = "onboarding_permissions_not_now"

    /** The desktop step 3 notifications row. */
    const val DESKTOP_NOTIFICATIONS = "onboarding_desktop_notifications"

    /** The store badges on the web step 3. */
    const val STORE_BADGES = "onboarding_store_badges"

    /** The install QR code on the web step 3. */
    const val INSTALL_QR = "onboarding_install_qr"

    /** "Powered by Mifos" (wide layouts). */
    const val POWERED_BY = "onboarding_powered_by"

    /** The privacy page's title. */
    const val PRIVACY_TITLE = "onboarding_privacy_title"

    /** The "Share usage analytics" switch row. */
    const val ANALYTICS_SWITCH = "onboarding_analytics_switch"

    /** The "Send crash reports" switch row. */
    const val CRASH_REPORTS_SWITCH = "onboarding_crash_reports_switch"

    /**
     * "By using our service you accept our Terms & Conditions and Privacy Policy." — one localized sentence
     * whose two links are inline `LinkAnnotation`s (so each locale keeps its own word order). Spans cannot carry
     * their own tag, so tests find the sentence by this tag and tap a link by its text.
     */
    const val AGREEMENT = "onboarding_agreement"

    /** "Connect to your Mifos instance". */
    const val CONNECT_INSTANCE = "onboarding_connect_instance"

    /** "Allow and get started" — the primary, one-tap consent. */
    const val ALLOW_GET_STARTED = "onboarding_allow_get_started"

    /** "Continue without sharing" / "Continue with my choices". */
    const val CONTINUE_CHOICES = "onboarding_continue_choices"

    /** The save-failed message. */
    const val SAVE_FAILED = "onboarding_save_failed"
}
