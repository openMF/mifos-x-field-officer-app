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
import kpt.core.model.applock.AppLockPolicy
import kpt.core.model.applock.AutoLockTimer

/**
 * The app lock's NON-SECRET device prefs: the auto-lock timer and the passcode length.
 *
 * The passcode, its wrapped data key, the wrong-attempt count and the biometric flag are NOT here — the
 * template-managed [kpt.core.base.security.SecureVault] owns all of those. This store holds only the two
 * things the vault does not: how long until the app auto-locks, and how many digits the lock screen should ask
 * for (so the dots are right before a single digit is typed).
 */
interface AppLockStore {
    /** The auto-lock timer. */
    val autoLock: StateFlow<AutoLockTimer>

    /** The chosen passcode length (digits); the default until a passcode is created. */
    val passcodeLength: StateFlow<Int>

    /** Stores the auto-lock timer. */
    fun setAutoLock(timer: AutoLockTimer)

    /** Stores the passcode length when a passcode is created. */
    fun setPasscodeLength(length: Int)
}

internal const val AUTO_LOCK_KEY = "app_lock.auto_lock"
internal const val PASSCODE_LENGTH_KEY = "app_lock.passcode_length"

/** [Settings]-backed, like the other non-secret preferences. */
class SettingsAppLockStore(private val settings: Settings) : AppLockStore {

    private val timerState = MutableStateFlow(readTimer())
    private val lengthState = MutableStateFlow(readLength())

    override val autoLock: StateFlow<AutoLockTimer> = timerState.asStateFlow()
    override val passcodeLength: StateFlow<Int> = lengthState.asStateFlow()

    override fun setAutoLock(timer: AutoLockTimer) {
        settings.putString(AUTO_LOCK_KEY, timer.name)
        timerState.value = timer
    }

    override fun setPasscodeLength(length: Int) {
        settings.putInt(PASSCODE_LENGTH_KEY, length)
        lengthState.value = length
    }

    private fun readTimer(): AutoLockTimer {
        val stored = settings.getStringOrNull(AUTO_LOCK_KEY)
        return AutoLockTimer.entries.firstOrNull { it.name == stored } ?: AutoLockTimer.M5
    }

    private fun readLength(): Int = settings.getInt(PASSCODE_LENGTH_KEY, AppLockPolicy.DEFAULT_PASSCODE_LENGTH)
}
