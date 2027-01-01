/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security.di

import com.russhwolf.settings.Settings
import kpt.core.base.common.security.WipeTarget
import kpt.core.base.crypto.SecureRandom
import kpt.core.base.security.BiometricAuthenticator
import kpt.core.base.security.DeepLinkValidator
import kpt.core.base.security.FailedAttemptTracker
import kpt.core.base.security.PasscodeHasher
import kpt.core.base.security.SecureAuthManager
import kpt.core.base.security.SecureNavHandler
import kpt.core.base.security.SecureVault
import kpt.core.base.security.SecureWiper
import kpt.core.base.security.SecurityPolicy
import kpt.core.base.security.SessionManager
import kpt.core.base.security.SettingsVaultStore
import kpt.core.base.security.TamperDetector
import kpt.core.base.security.VaultAttemptLedger
import kpt.core.base.security.VaultStore
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Zero-config security Koin module. Auto-detects build type via
 * platform-specific [kpt.core.base.security.isReleaseBuild] and
 * registers all security components with sensible defaults.
 *
 * Consumer apps do NOT need to call this — it is auto-included in
 * [cmp.navigation.di.KoinModules.allModules].
 */
val SecurityModule = module {
    includes(platformSecurityModule)

    single { SecurityPolicy.default() }
    single { TamperDetector() }
    // Every WipeTarget any module registered: the key, the secure settings, the database files.
    single { SecureWiper(getAll<WipeTarget>()) }
    single { BiometricAuthenticator() }
    // The vault record and the attempt ledger live in the encrypted, authenticated secure settings
    // (bound by core-base/datastore), so the attempt count survives a restart (KMPPT-106).
    single<VaultStore> { SettingsVaultStore(get<Settings>(named("secure"))) }
    single { FailedAttemptTracker(get(), get(), ledger = VaultAttemptLedger(get())) }
    single {
        SecureVault(
            store = get(),
            tracker = get(),
            biometric = get<BiometricAuthenticator>(),
            secureWiper = get(),
            randomBytes = get<SecureRandom>()::nextBytes,
        )
    }
    // A wipe for any reason destroys the data key. Resolved when the wipe runs: the vault itself
    // depends on the wiper, which collects every WipeTarget.
    single<WipeTarget>(named("wipe.vault")) {
        val koin = getKoin()
        WipeTarget("vault") { koin.get<SecureVault>().shred() }
    }
    single { SessionManager(get()) }
    single { DeepLinkValidator() }
    single { SecureNavHandler(get()) }
    single { SecureAuthManager(get(), get(), get()) }
    single { PasscodeHasher(randomBytes = get<SecureRandom>()::nextBytes) }
}

/**
 * Per-target security bindings supplied by each `actual` — the keystore/keychain backing and the
 * platform biometric prompt.
 *
 * Separate from the common module because these are the members that genuinely cannot be expressed
 * in common code; everything else in `core-base/security` is shared.
 */
expect val platformSecurityModule: Module
