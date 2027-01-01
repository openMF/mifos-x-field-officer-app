/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.applock

import kpt.core.base.security.BiometricAuthenticator
import kpt.core.data.applock.AppLockController
import kpt.core.data.applock.AppLockGate
import kpt.core.data.applock.BiometricHooks
import kpt.core.datastore.applock.AppLockStore
import kpt.core.datastore.applock.SettingsAppLockStore
import kpt.feature.applock.di.AppLockModule
import kpt.feature.applock.platformBiometricMethod
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Wires the fork-owned `feature/applock` to the template-managed `core-base/security` vault. The app shell is the one
 * place allowed to see both: it binds the `core/data/applock` seam (`AppLockController`), the non-secret prefs store,
 * the gate, and the biometric method, then includes the feature's own view-model module. The feature is hand-added,
 * so it is registered here explicitly rather than through the generated feature registry.
 */
val AppLockWiringModule = module {
    single<AppLockStore> { SettingsAppLockStore(get(named("plain"))) }

    single {
        val biometric = get<BiometricAuthenticator>()
        AppLockController(
            vault = get(),
            tracker = get(),
            auth = get(),
            wiper = get(),
            store = get(),
            policy = get(),
            biometric = BiometricHooks(
                method = platformBiometricMethod(),
                isAvailable = biometric::isAvailable,
                enrollmentChanged = biometric::enrollmentChanged,
                rememberEnrollment = biometric::rememberEnrollment,
            ),
        )
    }

    single<AppLockGate> { AppLockGateImpl(get()) }

    includes(AppLockModule)
}
