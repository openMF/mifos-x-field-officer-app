/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.applock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import kpt.core.base.common.security.WipeTarget
import kpt.core.base.security.BiometricAuthenticator
import kpt.core.base.security.BiometricKeyBinding
import kpt.core.base.security.BiometricOpenResult
import kpt.core.base.security.BiometricSealResult
import kpt.core.base.security.FailedAttemptTracker
import kpt.core.base.security.InMemoryAttemptLedger
import kpt.core.base.security.SecureAuthManager
import kpt.core.base.security.SecureVault
import kpt.core.base.security.SecureWiper
import kpt.core.base.security.SecurityPolicy
import kpt.core.base.security.SensitiveString
import kpt.core.base.security.SessionManager
import kpt.core.base.security.VaultState
import kpt.core.base.security.VaultStore
import kpt.core.datastore.applock.AppLockStore
import kpt.core.model.applock.AutoLockTimer
import kpt.core.model.applock.BiometricMethod
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The lockout ladder and the wipe threshold, driven through the real `core-base/security` primitives
 * ([SecureVault] + [FailedAttemptTracker] + [SecureAuthManager] + [SecureWiper]) over in-memory stores and a fake
 * clock. The policy is shortened (3 attempts → lockout, 5 → wipe, 10 s / 20 s delays) so the ladder is visible
 * without 15-minute waits; the shapes are the production ones.
 */
class AppLockControllerTest {

    private val policy = SecurityPolicy(
        lockAfterFailedAttempts = 3,
        lockoutDelaysSeconds = listOf(10, 20),
        wipeAfterFailedAttempts = 5,
    )

    private class Fixture(policy: SecurityPolicy) {
        var now = 1_000_000L
        val store = InMemoryVaultStore()
        val session = SessionManager(policy, clock = { now })
        val wiper = SecureWiper(listOf(WipeTarget("vault-store") { store.clear() }))
        val tracker = FailedAttemptTracker(policy, wiper, ledger = InMemoryAttemptLedger(), clock = { now })
        val vault = SecureVault(
            store = store,
            tracker = tracker,
            biometric = NoBiometric,
            secureWiper = wiper,
            randomBytes = { n -> ByteArray(n) { it.toByte() } },
            iterations = 1,
        )
        val prefs = InMemoryAppLockStore()
        val controller = AppLockController(
            vault = vault,
            tracker = tracker,
            auth = SecureAuthManager(tracker, session, BiometricAuthenticator()),
            wiper = wiper,
            store = prefs,
            policy = policy,
            biometric = BiometricHooks(BiometricMethod.FINGERPRINT, { false }, { false }, {}),
        )
    }

    private fun passcode(value: String) = SensitiveString.fromString(value)

    @Test
    fun theWrongPasscodeCountsDownToTheFirstLockoutThenLocksOut() = runTest {
        val f = Fixture(policy)
        f.controller.setPasscode(passcode("1234"))
        f.vault.lock()

        assertEquals(PasscodeCheck.Wrong(attemptsLeft = 2), f.controller.check(passcode("0000")))
        assertEquals(PasscodeCheck.Wrong(attemptsLeft = 1), f.controller.check(passcode("0000")))

        val locked = f.controller.check(passcode("0000"))
        assertIs<PasscodeCheck.LockedOut>(locked)
        assertEquals(f.now + 10_000L, locked.lockedUntilMillis)
        assertEquals(2, locked.attemptsBeforeWipe)
        assertEquals(10_000L, f.controller.remainingLockoutMillis())
    }

    @Test
    fun aPasscodeDuringTheDelayIsRefusedNotCountedAndTheDelayEndsWithTheClock() = runTest {
        val f = Fixture(policy)
        f.controller.setPasscode(passcode("1234"))
        f.vault.lock()
        repeat(3) { f.controller.check(passcode("0000")) }

        // Even the RIGHT passcode is refused while the delay runs — and does not count as another failure.
        val refused = f.controller.check(passcode("1234"))
        assertIs<PasscodeCheck.LockedOut>(refused)
        assertEquals(2, refused.attemptsBeforeWipe)

        f.now += 10_000L
        assertEquals(0L, f.controller.remainingLockoutMillis())
        assertEquals(PasscodeCheck.Correct, f.controller.check(passcode("1234")))
        assertTrue(f.session.isSessionActive.value, "SecureAuthManager.onAuthSuccess starts the session")
        assertEquals(0, f.tracker.currentFailedCount)
    }

    @Test
    fun theWipeThresholdErasesTheVaultAndHandsTheSetupScreenItsNotice() = runTest {
        val f = Fixture(policy)
        f.controller.setPasscode(passcode("1234"))
        f.vault.lock()
        repeat(3) { f.controller.check(passcode("0000")) }
        f.now += 10_000L
        assertIs<PasscodeCheck.LockedOut>(f.controller.check(passcode("0000"))) // 4th: the 20 s rung
        f.now += 20_000L

        assertEquals(PasscodeCheck.Wiped, f.controller.check(passcode("0000"))) // 5th: wipe
        assertEquals(VaultState.NoCredential, f.vault.state.value)
        assertTrue(f.store.isEmpty, "SecureWiper ran over the registered target")
        assertTrue(f.controller.consumeWipeNotice())
        assertFalse(f.controller.consumeWipeNotice(), "the notice is handed over once")
    }

    @Test
    fun aPasscodeIsClosedAfterTheCheckSoNothingAboveKeepsIt() = runTest {
        val f = Fixture(policy)
        val entry = passcode("1234")
        f.controller.setPasscode(entry)
        assertTrue(entry.isClosed)
        f.vault.lock()
        val attempt = passcode("1234")
        assertEquals(PasscodeCheck.Correct, f.controller.check(attempt))
        assertTrue(attempt.isClosed)
        assertEquals(4, f.prefs.passcodeLength.value)
    }
}

/** A vault store in a map; `clear()` is its wipe. */
private class InMemoryVaultStore : VaultStore {
    private val values = mutableMapOf<String, String>()
    val isEmpty: Boolean get() = values.isEmpty()
    override fun get(key: String): String? = values[key]
    override fun put(key: String, value: String) {
        values[key] = value
    }
    override fun remove(key: String) {
        values.remove(key)
    }
    fun clear() = values.clear()
}

/** No biometric on the test device. */
private object NoBiometric : BiometricKeyBinding {
    override fun canBindKey(): Boolean = false
    override suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult = BiometricSealResult.Unavailable
    override suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult = BiometricOpenResult.Unavailable
    override fun forget() = Unit
}

private class InMemoryAppLockStore : AppLockStore {
    private val timer = MutableStateFlow(AutoLockTimer.M5)
    private val length = MutableStateFlow(4)
    override val autoLock: StateFlow<AutoLockTimer> = timer.asStateFlow()
    override val passcodeLength: StateFlow<Int> = length.asStateFlow()
    override fun setAutoLock(timer: AutoLockTimer) {
        this.timer.value = timer
    }
    override fun setPasscodeLength(length: Int) {
        this.length.value = length
    }
}
