/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.onboarding.di

import kpt.feature.onboarding.ui.OnboardingViewModel
import kpt.feature.onboarding.ui.currentOnboardingPlatform
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin bindings for the onboarding feature's view model; the platform picks the page set. */
val OnboardingModule = module {
    viewModel { OnboardingViewModel(userDataRepository = get(), platform = currentOnboardingPlatform) }
}
