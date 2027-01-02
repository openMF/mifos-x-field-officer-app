/*
 * Copyright 2024 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.di

import cmp.navigation.AppViewModel
import cmp.navigation.applock.AppLockWiringModule
import cmp.navigation.authenticatednavbar.AuthenticatedNavbarNavigationViewModel
import cmp.navigation.privacy.PrivacyConsentApplier
import cmp.navigation.registry.ForkFeatureRegistry
import cmp.navigation.rootnav.RootNavViewModel
import kpt.core.base.common.di.CommonModule
import kpt.core.base.firebase.di.FIREBASE_CRASH_REPORTER
import kpt.core.base.firebase.di.firebaseModule
import kpt.core.base.platform.di.platformModule
import kpt.core.base.security.DeepLinkValidator
import kpt.core.base.security.SecurityPolicy
import kpt.core.base.security.di.SecurityModule
import kpt.core.base.sync.di.SyncModule
import kpt.core.data.di.DataModule
import kpt.core.database.di.DatabaseModule
import kpt.core.datastore.di.DatastoreModule
import kpt.core.model.config.AppSecurityConfig
import kpt.core.store.di.appStoreModule
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Every Koin module the app installs, in one place — what the platform entry points hand to `startKoin`. */
object KoinModules {
    private val dataModule = module {
        includes(DataModule, appStoreModule)
    }

    private val dispatcherModule = module {
        includes(CommonModule)
    }

    private val AppModule = module {
        includes(platformModule)

        viewModelOf(::AppViewModel)
        viewModelOf(::AuthenticatedNavbarNavigationViewModel)
        viewModelOf(::RootNavViewModel)

        // Applies the stored analytics consent to the SDK; started once by initKoin.
        // The Firebase CrashReporter is resolved by its qualifier (named(FIREBASE_CRASH_REPORTER)) —
        // it shares a simple name with the app's kpt.CrashReporter, which collides on Kotlin/Wasm's
        // Koin key unless the Firebase one is qualified. See core-base/firebase/di/FirebaseModule.kt.
        single { PrivacyConsentApplier(get(), get(), get(named(FIREBASE_CRASH_REPORTER))) }

        // The deep links this app routes, from app-profile/app.yaml#security.deep_links. Replaces
        // core-base's deny-all default (last binding wins); RootNavScreen drops anything it refuses.
        single { DeepLinkValidator(AppSecurityConfig.DEEP_LINK_SCHEMES, AppSecurityConfig.DEEP_LINK_HOSTS) }

        // The one SecurityPolicy, built from app-profile/app.yaml#security.policy (generated into
        // AppSecurityConfig — KMPPT-107). Overrides core-base SecurityModule's default() so a fork's
        // risk thresholds win (same last-binding-wins pattern as DeepLinkValidator above).
        single {
            SecurityPolicy(
                requireBiometricForSensitiveOps = AppSecurityConfig.REQUIRE_BIOMETRIC_FOR_SENSITIVE_OPS,
                lockAfterFailedAttempts = AppSecurityConfig.LOCK_AFTER_FAILED_ATTEMPTS,
                wipeAfterFailedAttempts = AppSecurityConfig.WIPE_AFTER_FAILED_ATTEMPTS,
                lockoutDelaysSeconds = AppSecurityConfig.LOCKOUT_DELAYS_SECONDS,
                sessionTimeoutMinutes = AppSecurityConfig.SESSION_TIMEOUT_MINUTES,
                clipboardWipeSeconds = AppSecurityConfig.CLIPBOARD_WIPE_SECONDS,
            )
        }
    }

    private val featureModule = module {
        // No feature module is listed here any more. Every one — including the backbone's
        // HomeModule and SettingsModule — is picked up by GeneratedFeatureKoinBindings and reaches
        // Koin through ForkFeatureRegistry.featureKoinModules.
        includes(ForkFeatureRegistry.featureKoinModules)
    }

    /** The full module list. Order is irrelevant to Koin but kept layer-by-layer so a missing module is visible. */
    val allModules = listOf(
        SecurityModule,
        dataModule,
        DatabaseModule,
        dispatcherModule,
        firebaseModule,
        DatastoreModule,
        featureModule,
        AppModule,
        AppLockWiringModule,
        SyncModule,
    )
}
