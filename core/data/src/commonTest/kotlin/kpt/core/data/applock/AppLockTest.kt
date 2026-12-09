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

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kpt.core.datastore.applock.SettingsAppLockStore
import kpt.core.model.applock.AutoLockTimer
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * The app lock's rules (appLock flow.yaml + docs.yaml#decisions), against the REAL settings store on in-memory
 * settings — a restart is a new [SettingsAppLockStore] over the same maps.
 */
class AppLockTest {

    private val plain = MapSettings()
    private val secure = MapSettings()
    private val signedIn = MutableStateFlow(true)
    private var now = 1_000_000L

    private fun store() = SettingsAppLockStore(plain, secure)
    private fun repository() =
        AppLockRepository(store(), PasscodeHasher(randomBytes = Random.Default::nextBytes, iterations = 10))
    private fun TestScope.gate(repository: AppLockRepository = repository()) =
        AppLockGate(repository, signedIn, backgroundScope, clock = { now })

    // ─────────────────────────────────────────────── passcode ───────────────────────────────────────────────

    @Test
    fun onlyASaltedHashIsStoredAndItChecksTheDigits() {
        val repository = repository()
        repository.setPasscode("2580")

        val stored = store().passcode()!!
        assertFalse(stored.hash.contains("2580"))
        assertTrue(repository.matches("2580"))
        assertFalse(repository.matches("2581"))
    }

    @Test
    fun theSamePasscodeTwiceGetsADifferentSalt() {
        repository().setPasscode("2580")
        val first = store().passcode()!!
        repository().setPasscode("2580")
        assertNotEquals(first.salt, store().passcode()!!.salt)
    }

    @Test
    fun wrongPasscodesCountDownAndTheFifthSignsOutAndResetsTheCount() {
        val repository = repository()
        repository.setPasscode("2580")

        assertEquals(PasscodeCheck.Wrong(attemptsLeft = 4), repository.check("1111"))
        assertEquals(PasscodeCheck.Wrong(attemptsLeft = 3), repository.check("1111"))
        // The count is on disk: closing the app is not a way to get more guesses.
        val restarted = repository()
        assertEquals(PasscodeCheck.Wrong(attemptsLeft = 2), restarted.check("1111"))
        assertEquals(PasscodeCheck.Wrong(attemptsLeft = 1), restarted.check("1111"))
        assertEquals(PasscodeCheck.LockedOut, restarted.check("1111"))
        assertEquals(0, store().settings.value.failedAttempts)
    }

    @Test
    fun theRightPasscodeResetsTheCount() {
        val repository = repository()
        repository.setPasscode("2580")
        repository.check("1111")
        assertEquals(PasscodeCheck.Correct, repository.check("2580"))
        assertEquals(0, store().settings.value.failedAttempts)
    }

    @Test
    fun aTimerLooserThanThePolicyIsNotSaved() {
        val repository = repository()
        repository.setAutoLock(AutoLockTimer.S30, maxAllowed = AutoLockTimer.M1)
        repository.setAutoLock(AutoLockTimer.M5, maxAllowed = AutoLockTimer.M1)
        assertEquals(AutoLockTimer.S30, store().settings.value.autoLock)
    }

    // ───────────────────────────────────────────────── gate ─────────────────────────────────────────────────

    @Test
    fun aColdStartWithAPasscodeOpensLocked() = runTest(UnconfinedTestDispatcher()) {
        repository().setPasscode("2580")
        assertEquals(LockGate.Locked, gate().state.value)
    }

    @Test
    fun aColdStartSignedInWithoutAPasscodeAsksForOne() = runTest(UnconfinedTestDispatcher()) {
        assertEquals(LockGate.Setup, gate().state.value)
    }

    @Test
    fun signedOutThereIsNoLock() = runTest(UnconfinedTestDispatcher()) {
        signedIn.value = false
        assertEquals(LockGate.Open, gate().state.value)
    }

    @Test
    fun aFirstSignInGoesThroughGetReadyThenSetupThenOpens() = runTest(UnconfinedTestDispatcher()) {
        signedIn.value = false
        val gate = gate()
        // Sign-in only writes the session; the gate sees the officer arrive.
        signedIn.value = true
        assertEquals(LockGate.GetReady, gate.state.value)
        gate.getReadyDone()
        assertEquals(LockGate.Setup, gate.state.value)
        gate.repository.setPasscode("2580")
        gate.setupDone()
        assertEquals(LockGate.Open, gate.state.value)
    }

    @Test
    fun moreThanFiveSecondsInTheBackgroundLocks() = runTest(UnconfinedTestDispatcher()) {
        val gate = unlocked()
        gate.background()
        now += 5_000
        gate.foreground()
        assertEquals(LockGate.Open, gate.state.value, "exactly 5 s is not more than 5 s")

        gate.background()
        now += 5_001
        gate.foreground()
        assertEquals(LockGate.Locked, gate.state.value)
    }

    @Test
    fun immediatelyLocksOnAnyReturn() = runTest(UnconfinedTestDispatcher()) {
        val gate = unlocked()
        gate.repository.setAutoLock(AutoLockTimer.IMMEDIATELY)
        gate.background()
        gate.foreground()
        assertEquals(LockGate.Locked, gate.state.value)
    }

    @Test
    fun idlePastTheTimerLocksAndATouchRestartsIt() = runTest(UnconfinedTestDispatcher()) {
        val gate = unlocked()
        gate.repository.setAutoLock(AutoLockTimer.M1)
        now += 59_000
        gate.touch()
        now += 59_000
        gate.checkIdle()
        assertEquals(LockGate.Open, gate.state.value)
        now += 1_000
        gate.checkIdle()
        assertEquals(LockGate.Locked, gate.state.value)
    }

    @Test
    fun signingOutForgetsTheOfficersPasscodeAndBiometric() = runTest(UnconfinedTestDispatcher()) {
        val gate = unlocked()
        gate.repository.setBiometricEnabled(true)
        signedIn.value = false
        assertEquals(LockGate.Open, gate.state.value)
        assertFalse(store().settings.value.hasPasscode)
        assertFalse(store().settings.value.biometricEnabled)
    }

    private fun TestScope.unlocked(): AppLockGate {
        val repository = repository()
        repository.setPasscode("2580")
        return gate(repository).also { it.unlocked() }
    }

    @Test
    fun aSixDigitPasscodeIsStoredWithItsLength() {
        val repository = repository()
        repository.setPasscode("123456")
        assertEquals(6, repository.settings.value.passcodeLength)
        assertEquals(PasscodeCheck.Correct, repository.check("123456"))
    }
}
