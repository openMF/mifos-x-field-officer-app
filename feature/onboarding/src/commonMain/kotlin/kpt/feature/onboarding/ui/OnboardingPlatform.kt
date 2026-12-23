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
 * Which onboarding the running app shows (ui.yaml#platform_page_sets). The PLATFORM picks the page set; the window
 * width only picks the layout — a phone platform on a tablet keeps the mobile pages in the split layout.
 */
enum class OnboardingPlatform {
    /** Android and iOS — field work: four intro pages, Before you start, privacy. */
    Mobile,

    /** The installed desktop app — the branch office: three steps (notifications on the last), privacy. */
    Desktop,

    /** The browser — no install: three steps (the last points to the mobile app), privacy. */
    Web,
}

/** The platform this build runs on. */
expect val currentOnboardingPlatform: OnboardingPlatform
