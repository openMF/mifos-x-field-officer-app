/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kpt.core.base.common.security.WipeTarget
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The vault's contract (KMPPT-106): a wrong credential never yields the data key, the attempt count and
 * the lockout survive a restart, the last permitted attempt wipes, and a biometric enrollment change
 * turns biometric unlock off.
 *
 * "Restart" is a new [SecureVault] over the same [store] — exactly what a cold start sees.
 */
@OptIn(ExperimentalEncodingApi::class)
class SecureVaultTest {
    private val policy = SecurityPolicy(
        lockAfterFailedAttempts = 3,
        wipeAfterFailedAttempts = 6,
        lockoutDelaysSeconds = listOf(30, 60),
    )
    private val store = MapVaultStore()
    private val biometric = FakeBiometric()
    private var now = 1_000_000L
    private var wipedTargets = 0

    private fun vault(): SecureVault {
        lateinit var vault: SecureVault
        val wiper = SecureWiper(
            listOf(
                WipeTarget("vault") { vault.shred() },
                WipeTarget("secure settings") {
                    store.clear()
                    wipedTargets++
                },
            ),
        )
        val tracker = FailedAttemptTracker(policy, wiper, ledger = VaultAttemptLedger(store), clock = { now })
        vault = SecureVault(
            store = store,
            tracker = tracker,
            biometric = biometric,
            secureWiper = wiper,
            randomBytes = Random(7)::nextBytes,
            iterations = 10,
            kdfDispatcher = Dispatchers.Unconfined,
        )
        return vault
    }

    @Test
    fun aFreshInstallHasNoCredentialAndAnOpenDataKey() = runTest {
        val vault = vault()
        assertEquals(VaultState.NoCredential, vault.state.value)
        val key = vault.withDataKey { it.copyOf() }
        assertEquals(32, key.size)
        assertContentEquals(key, vault.withDataKey { it.copyOf() }, "the device-held key is stable")
    }

    @Test
    fun databaseKeyIsTheSame32ByteKeyAsWithDataKeyInDeviceMode() = runTest {
        // F1 (KMPPT-107): the DB driver keys off exactly the data key the rest of the vault uses.
        val vault = vault()
        val viaBlock = vault.withDataKey { it.copyOf() }
        val viaSeam = vault.databaseKey()
        assertEquals(32, viaSeam.size)
        assertContentEquals(viaBlock, viaSeam, "databaseKey() hands out the install's data key")
        assertContentEquals(viaSeam, vault.databaseKey(), "and it is stable across opens")
    }

    @Test
    fun databaseKeyThrowsWhileLockedAndReturnsTheKeyOnceUnlocked() = runTest {
        // While a credential vault is locked the key is unavailable — the DB layer's signal to send
        // the user to the unlock screen before opening the database — and it returns after unlock.
        val vault = vault()
        vault.setCredential("2580")
        val key = vault.databaseKey()
        vault.lock()
        assertFailsWith<VaultLockedException> { vault.databaseKey() }
        assertEquals(UnlockResult.Unlocked, vault.unlock("2580"))
        assertContentEquals(key, vault.databaseKey(), "the same key is available again after unlock")
    }

    @Test
    fun theRightCredentialUnlocksAndAWrongOneNeverYieldsTheKey() = runTest {
        val vault = vault()
        vault.setCredential("2580")
        val key = vault.withDataKey { it.copyOf() }
        vault.lock()
        assertIs<VaultState.Locked>(vault.state.value)
        assertFailsWith<VaultLockedException> { vault.withDataKey { it } }

        assertIs<UnlockResult.WrongCredential>(vault.unlock("1234"))
        assertFailsWith<VaultLockedException> { vault.withDataKey { it } }

        assertEquals(UnlockResult.Unlocked, vault.unlock("2580"))
        assertContentEquals(key, vault.withDataKey { it.copyOf() })
    }

    @Test
    fun theStoreHoldsNeitherTheCredentialNorTheDataKey() = runTest {
        val vault = vault()
        vault.setCredential("2580")
        val key = vault.withDataKey { it.copyOf() }
        val everything = store.values.joinToString()
        assertFalse(everything.contains("2580"))
        assertFalse(everything.contains(Base64.encode(key)))
    }

    @Test
    fun theAttemptCountSurvivesARestart() = runTest {
        vault().setCredential("2580")
        vault().unlock("0000")
        vault().unlock("0001")

        val afterRestart = vault()
        assertEquals(2, assertIs<VaultState.Locked>(afterRestart.state.value).failedAttempts)
    }

    @Test
    fun aLockoutSurvivesARestartAndRefusesEvenTheRightCredential() = runTest {
        vault().setCredential("2580")
        repeat(3) { vault().unlock("0000") }

        val result = vault().unlock("2580")
        assertEquals(UnlockResult.LockedOut(now + 30_000), result)

        now += 30_000
        assertEquals(UnlockResult.Unlocked, vault().unlock("2580"))
    }

    @Test
    fun theDelaysGrowWithEachFailure() = runTest {
        val vault = vault()
        vault.setCredential("2580")
        vault.lock()
        repeat(2) { vault.unlock("0000") }
        assertEquals(now + 30_000, assertIs<UnlockResult.WrongCredential>(vault.unlock("0000")).lockedUntilMillis)
        now += 30_000
        assertEquals(now + 60_000, assertIs<UnlockResult.WrongCredential>(vault.unlock("0000")).lockedUntilMillis)
    }

    @Test
    fun theLastPermittedAttemptWipesEverything() = runTest {
        val vault = vault()
        vault.setCredential("2580")
        vault.lock()
        repeat(5) {
            vault.unlock("0000")
            now += 3_600_000
        }
        assertEquals(UnlockResult.Wiped, vault.unlock("0000"))
        assertEquals(VaultState.NoCredential, vault.state.value)
        assertEquals(1, wipedTargets)
        assertTrue(store.values.isEmpty(), "record and ledger are gone: ${store.values}")
        assertEquals(UnlockResult.NotSetUp, vault.unlock("2580"))
    }

    @Test
    fun aLockedVaultRefusesANewCredential() = runTest {
        val vault = vault()
        vault.setCredential("2580")
        vault.lock()
        assertFailsWith<VaultLockedException> { vault.setCredential("9999") }
        assertEquals(UnlockResult.Unlocked, vault.unlock("2580"))
    }

    @Test
    fun changingOrRemovingTheCredentialKeepsTheDataKey() = runTest {
        val vault = vault()
        val key = vault.withDataKey { it.copyOf() }
        vault.setCredential("2580")
        vault.setCredential("1470")
        vault.lock()
        assertIs<UnlockResult.WrongCredential>(vault.unlock("2580"))
        assertEquals(UnlockResult.Unlocked, vault.unlock("1470"))
        assertContentEquals(key, vault.withDataKey { it.copyOf() })

        vault.removeCredential()
        assertEquals(VaultState.NoCredential, vault.state.value)
        assertContentEquals(key, vault().withDataKey { it.copyOf() })
    }

    @Test
    fun biometricUnlockOpensTheSameKeyAndAnEnrollmentChangeTurnsItOff() = runTest {
        val vault = vault()
        vault.setCredential("2580")
        val key = vault.withDataKey { it.copyOf() }
        assertIs<BiometricSealResult.Sealed>(vault.enableBiometric("Turn on"))
        assertEquals(VaultState.Unlocked(biometricEnabled = true), vault.state.value)

        vault.lock()
        assertEquals(BiometricUnlockResult.Unlocked, vault.unlockWithBiometric("Unlock"))
        assertContentEquals(key, vault.withDataKey { it.copyOf() })

        vault.lock()
        biometric.enrollmentChanged = true
        assertEquals(BiometricUnlockResult.Invalidated, vault.unlockWithBiometric("Unlock"))
        assertEquals(false, assertIs<VaultState.Locked>(vault.state.value).biometricEnabled)
        assertEquals(BiometricUnlockResult.NotEnabled, vault.unlockWithBiometric("Unlock"))
        assertEquals(UnlockResult.Unlocked, vault.unlock("2580"))
    }

    @Test
    fun aCancelledBiometricPromptIsNotAnAttempt() = runTest {
        val vault = vault()
        vault.setCredential("2580")
        vault.enableBiometric("Turn on")
        vault.lock()
        biometric.cancel = true
        assertEquals(BiometricUnlockResult.Cancelled, vault.unlockWithBiometric("Unlock"))
        assertEquals(0, assertIs<VaultState.Locked>(vault.state.value).failedAttempts)
    }

    @Test
    fun resetForAForgottenCredentialWipesAndStartsOver() = runTest {
        val vault = vault()
        vault.setCredential("2580")
        vault.lock()
        vault.reset()
        assertEquals(VaultState.NoCredential, vault.state.value)
        assertEquals(1, wipedTargets)
        assertTrue(biometric.forgotten)
    }

    private class MapVaultStore : VaultStore {
        private val map = mutableMapOf<String, String>()
        val values: Collection<String> get() = map.values

        override fun get(key: String): String? = map[key]
        override fun put(key: String, value: String) {
            map[key] = value
        }

        override fun remove(key: String) {
            map.remove(key)
        }

        fun clear() = map.clear()
    }

    /** Seals by holding the secret; "enrollment changed" destroys it, as the OS does. */
    private class FakeBiometric : BiometricKeyBinding {
        private var held: ByteArray? = null
        var enrollmentChanged = false
        var cancel = false
        var forgotten = false

        override fun canBindKey() = true

        override suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult {
            held = secret.copyOf()
            secret.fill(0)
            return BiometricSealResult.Sealed(byteArrayOf(1))
        }

        override suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult {
            val secret = held
            return when {
                cancel -> BiometricOpenResult.Cancelled
                enrollmentChanged || secret == null -> BiometricOpenResult.Invalidated
                else -> BiometricOpenResult.Opened(secret.copyOf())
            }
        }

        override fun forget() {
            held = null
            forgotten = true
        }
    }
}
