/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock.di

import kpt.feature.applock.ui.AppLockViewModel
import kpt.feature.applock.ui.LockMode
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin bindings for the app lock. The mode is a parameter: one view model class, three uses. */
val AppLockModule = module {
    viewModel { (mode: LockMode) ->
        AppLockViewModel(
            mode = mode,
            repository = get(),
            gate = get(),
            biometric = get(),
            auth = get(),
            signOutNotice = get(),
            session = get(),
            serverConfig = get(),
            dashboard = get(),
        )
    }
}
