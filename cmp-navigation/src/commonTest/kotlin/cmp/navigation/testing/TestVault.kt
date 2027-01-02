/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.testing

import kotlinx.coroutines.Dispatchers
import kpt.core.base.common.security.WipeTarget
import kpt.core.base.security.BiometricKeyBinding
import kpt.core.base.security.BiometricOpenResult
import kpt.core.base.security.BiometricSealResult
import kpt.core.base.security.FailedAttemptTracker
import kpt.core.base.security.SecureVault
import kpt.core.base.security.SecureWiper
import kpt.core.base.security.SecurityPolicy
import kpt.core.base.security.VaultAttemptLedger
import kpt.core.base.security.VaultStore
import kotlin.random.Random

/**
 * The production [SecureVault] over an in-memory store, with few PBKDF2 rounds so the suite stays fast.
 * Navigation tests drive it the way the app does — set a credential, lock, unlock — rather than faking
 * its state.
 */
internal fun testVault(): SecureVault {
    val store = object : VaultStore {
        val map = mutableMapOf<String, String>()
        override fun get(key: String) = map[key]
        override fun put(key: String, value: String) {
            map[key] = value
        }
        override fun remove(key: String) {
            map.remove(key)
        }
    }
    val wiper = SecureWiper(listOf(WipeTarget("store") { store.map.clear() }))
    return SecureVault(
        store = store,
        tracker = FailedAttemptTracker(SecurityPolicy(), wiper, ledger = VaultAttemptLedger(store)),
        biometric = object : BiometricKeyBinding {
            override fun canBindKey() = false
            override suspend fun seal(secret: ByteArray, reason: String) = BiometricSealResult.Unavailable
            override suspend fun open(sealed: ByteArray, reason: String) = BiometricOpenResult.Unavailable
            override fun forget() = Unit
        },
        secureWiper = wiper,
        randomBytes = Random::nextBytes,
        iterations = 10,
        kdfDispatcher = Dispatchers.Unconfined,
    )
}
