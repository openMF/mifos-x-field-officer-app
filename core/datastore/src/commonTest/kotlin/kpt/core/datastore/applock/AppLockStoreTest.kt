/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.datastore.applock

import com.russhwolf.settings.MapSettings
import kpt.core.model.applock.AppLockSettings
import kpt.core.model.applock.AutoLockTimer
import kpt.core.model.applock.PasscodeRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppLockStoreTest {

    private val plain = MapSettings()
    private val secure = MapSettings()

    private fun store() = SettingsAppLockStore(plainSettings = plain, secureSettings = secure)

    @Test
    fun aFreshDeviceHasNoPasscodeAndTheFiveMinuteTimer() {
        assertEquals(AppLockSettings(), store().settings.value)
        assertNull(store().passcode())
    }

    @Test
    fun thePasscodeRecordLivesOnlyInTheSecureStoreAndSurvivesARestart() {
        store().setPasscode(PasscodeRecord(hash = "ab", salt = "cd"), length = 4)

        assertEquals(PasscodeRecord("ab", "cd"), store().passcode())
        assertTrue(store().settings.value.hasPasscode)
        assertTrue(plain.keys.none { it.contains("passcode") }, "plain keys: ${plain.keys}")
    }

    @Test
    fun timerBiometricAndAttemptsAreReadBackByANewInstance() {
        store().apply {
            setAutoLock(AutoLockTimer.S30)
            setBiometricEnabled(true)
            setFailedAttempts(3)
        }

        val read = store().settings.value
        assertEquals(AutoLockTimer.S30, read.autoLock)
        assertTrue(read.biometricEnabled)
        assertEquals(3, read.failedAttempts)
    }

    @Test
    fun clearingForASignOutForgetsThePasscodeBiometricAndAttemptsButKeepsTheTimer() {
        store().apply {
            setPasscode(PasscodeRecord("ab", "cd"), length = 4)
            setBiometricEnabled(true)
            setFailedAttempts(4)
            setAutoLock(AutoLockTimer.M1)
        }

        store().clear()

        val read = store().settings.value
        assertNull(store().passcode())
        assertFalse(read.hasPasscode)
        assertFalse(read.biometricEnabled)
        assertEquals(0, read.failedAttempts)
        assertEquals(AutoLockTimer.M1, read.autoLock)
    }

    @Test
    fun anUnknownStoredTimerFallsBackToTheDefault() {
        plain.putString(AUTO_LOCK_KEY, "FOREVER")
        assertEquals(AutoLockTimer.M5, store().settings.value.autoLock)
    }

    @Test
    fun thePasscodeLengthIsKeptWithThePasscodeAndClearedWithIt() {
        // The officer chooses the length (4, 6, 8 …); unlock needs it before a digit is typed.
        assertEquals(4, store().settings.value.passcodeLength)
        store().setPasscode(PasscodeRecord(hash = "ab", salt = "cd"), length = 6)
        assertEquals(6, store().settings.value.passcodeLength)
        store().clear()
        assertEquals(4, store().settings.value.passcodeLength)
    }
}
