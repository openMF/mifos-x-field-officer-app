/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data

import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import kpt.core.base.common.security.WipeTarget
import kpt.core.base.security.BiometricKeyBinding
import kpt.core.base.security.BiometricOpenResult
import kpt.core.base.security.BiometricSealResult
import kpt.core.base.security.FailedAttemptTracker
import kpt.core.base.security.SecureVault
import kpt.core.base.security.SecureWiper
import kpt.core.base.security.SecurityPolicy
import kpt.core.base.security.SettingsVaultStore
import kpt.core.base.security.VaultAttemptLedger
import kotlin.random.Random

/**
 * The production vault over [secure] — the same store the app uses — with few PBKDF2 rounds to keep
 * the suite fast. Mirrors `kpt.core.datastore.prefs.testVault`, which is module-internal and so not
 * visible here; these repository tests construct [UserPreferencesRepositoryImpl] directly and need
 * the same vault the datastore DI wires in production.
 */
internal fun testVault(secure: Settings): SecureVault {
    val store = SettingsVaultStore(secure)
    val wiper = SecureWiper(listOf(WipeTarget("secure settings") { secure.clear() }))
    return SecureVault(
        store = store,
        tracker = FailedAttemptTracker(SecurityPolicy(), wiper, ledger = VaultAttemptLedger(store)),
        biometric = NoBiometric,
        secureWiper = wiper,
        randomBytes = Random::nextBytes,
        iterations = 10,
        kdfDispatcher = Dispatchers.Unconfined,
    )
}

private object NoBiometric : BiometricKeyBinding {
    override fun canBindKey() = false

    override suspend fun seal(secret: ByteArray, reason: String) = BiometricSealResult.Unavailable

    override suspend fun open(sealed: ByteArray, reason: String) = BiometricOpenResult.Unavailable

    override fun forget() = Unit
}
