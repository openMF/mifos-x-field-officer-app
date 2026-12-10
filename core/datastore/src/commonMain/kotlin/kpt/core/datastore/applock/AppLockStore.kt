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

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kpt.core.model.applock.AppLockSettings
import kpt.core.model.applock.AutoLockTimer
import kpt.core.model.applock.PasscodeRecord

/**
 * The app lock's device storage (feature appLock, ui.yaml#persistence).
 *
 * Its own store rather than new `UserData` fields: `UserData` is the template's, and its plain `passcode` field is
 * exactly what this replaces (MIFOSAC-433 / MIFOSAC-718) — the fork never writes it. The passcode hash, its salt and
 * the wrong-attempt count go in the encrypted store; the timer and the biometric flags are not secrets.
 */
// datastore-scope: per-officer for the passcode, biometric and attempts (cleared on sign-out — the next officer on
// this device sets their own); per-device for the timer.
interface AppLockStore {
    /** The current settings. */
    val settings: StateFlow<AppLockSettings>

    /** The stored passcode, or null when none is set. */
    fun passcode(): PasscodeRecord?

    /** Store [record] and the passcode's [length] (digits), so unlock knows it before a digit is typed. */
    fun setPasscode(record: PasscodeRecord, length: Int)

    /** Turns biometric unlock on or off. */
    fun setBiometricEnabled(enabled: Boolean)

    /** Stores the auto-lock timer. */
    fun setAutoLock(timer: AutoLockTimer)

    /** Stores the wrong-passcode count, so closing the app does not reset it. */
    fun setFailedAttempts(count: Int)

    /** Forgets everything that belongs to the signed-in officer. The timer stays. */
    fun clear()
}

internal const val PASSCODE_HASH_KEY = "fork.app_lock.passcode_hash"
internal const val PASSCODE_SALT_KEY = "fork.app_lock.passcode_salt"
internal const val ATTEMPTS_KEY = "fork.app_lock.failed_attempts"
internal const val BIOMETRIC_KEY = "fork.app_lock.biometric"
internal const val AUTO_LOCK_KEY = "fork.app_lock.auto_lock"
internal const val PASSCODE_LENGTH_KEY = "fork.app_lock.passcode_length"

/** [Settings]-backed: the same plain and encrypted stores as the other preferences. */
class SettingsAppLockStore(
    private val plainSettings: Settings,
    private val secureSettings: Settings,
) : AppLockStore {

    private val state = MutableStateFlow(read())
    override val settings: StateFlow<AppLockSettings> = state.asStateFlow()

    override fun passcode(): PasscodeRecord? {
        val hash = secureSettings.getStringOrNull(PASSCODE_HASH_KEY)
        val salt = secureSettings.getStringOrNull(PASSCODE_SALT_KEY)
        return if (hash != null && salt != null) PasscodeRecord(hash = hash, salt = salt) else null
    }

    override fun setPasscode(record: PasscodeRecord, length: Int) {
        secureSettings.putString(PASSCODE_HASH_KEY, record.hash)
        secureSettings.putString(PASSCODE_SALT_KEY, record.salt)
        secureSettings.putInt(PASSCODE_LENGTH_KEY, length)
        state.value = read()
    }

    override fun setBiometricEnabled(enabled: Boolean) {
        plainSettings.putBoolean(BIOMETRIC_KEY, enabled)
        state.value = read()
    }

    override fun setAutoLock(timer: AutoLockTimer) {
        plainSettings.putString(AUTO_LOCK_KEY, timer.name)
        state.value = read()
    }

    override fun setFailedAttempts(count: Int) {
        secureSettings.putInt(ATTEMPTS_KEY, count)
        state.value = read()
    }

    override fun clear() {
        secureSettings.remove(PASSCODE_HASH_KEY)
        secureSettings.remove(PASSCODE_SALT_KEY)
        secureSettings.remove(PASSCODE_LENGTH_KEY)
        secureSettings.remove(ATTEMPTS_KEY)
        plainSettings.remove(BIOMETRIC_KEY)
        state.value = read()
    }

    private fun read(): AppLockSettings {
        val default = AppLockSettings()
        val storedTimer = plainSettings.getStringOrNull(AUTO_LOCK_KEY)
        return AppLockSettings(
            hasPasscode = secureSettings.getStringOrNull(PASSCODE_HASH_KEY) != null,
            biometricEnabled = plainSettings.getBoolean(BIOMETRIC_KEY, default.biometricEnabled),
            autoLock = AutoLockTimer.entries.firstOrNull { it.name == storedTimer } ?: default.autoLock,
            failedAttempts = secureSettings.getInt(ATTEMPTS_KEY, 0),
            passcodeLength = secureSettings.getInt(PASSCODE_LENGTH_KEY, default.passcodeLength),
        )
    }
}
