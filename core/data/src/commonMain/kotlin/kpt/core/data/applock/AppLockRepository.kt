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

import kotlinx.coroutines.flow.StateFlow
import kpt.core.datastore.applock.AppLockStore
import kpt.core.model.applock.AppLockPolicy
import kpt.core.model.applock.AppLockSettings
import kpt.core.model.applock.AutoLockTimer

/** The outcome of a passcode entered on the lock screen or in Change passcode. */
sealed interface PasscodeCheck {
    /** It matched; the wrong-attempt count is back to 0. */
    data object Correct : PasscodeCheck

    /**
     * It did not match.
     *
     * @property attemptsLeft wrong passcodes still allowed before the officer is signed out
     */
    data class Wrong(val attemptsLeft: Int) : PasscodeCheck

    /** The last allowed attempt was wrong: sign the officer out (FR-LOCK-04). The count is already back to 0. */
    data object LockedOut : PasscodeCheck
}

/**
 * The app lock's passcode, attempts and settings (feature appLock, business_logic `crud`).
 *
 * Wrong attempts are counted HERE, on disk, not by core-base `FailedAttemptTracker`: that counter is in memory, so
 * closing the app would reset it and make the lock an unlimited guessing door, and it wipes secure storage at 10 —
 * this signs out at 5 instead and keeps the officer's unsynced work (docs.yaml#decisions.sign-out-before-wipe).
 */
class AppLockRepository(
    private val store: AppLockStore,
    private val hasher: PasscodeHasher,
) {
    /** The current settings. */
    val settings: StateFlow<AppLockSettings> = store.settings

    /** Stores [digits] as a new salted hash; the digits themselves are never stored (MIFOSAC-718). */
    fun setPasscode(digits: String) {
        store.setPasscode(hasher.hash(digits), length = digits.length)
        store.setFailedAttempts(0)
    }

    /** Whether [digits] is the stored passcode. Counts nothing — see [check]. */
    fun matches(digits: String): Boolean = store.passcode()?.let { hasher.matches(digits, it) } ?: false

    /** Checks [digits] and counts a wrong one toward the [AppLockPolicy.MAX_ATTEMPTS] limit. */
    fun check(digits: String): PasscodeCheck {
        if (matches(digits)) {
            store.setFailedAttempts(0)
            return PasscodeCheck.Correct
        }
        val failed = settings.value.failedAttempts + 1
        return if (failed >= AppLockPolicy.MAX_ATTEMPTS) {
            store.setFailedAttempts(0)
            PasscodeCheck.LockedOut
        } else {
            store.setFailedAttempts(failed)
            PasscodeCheck.Wrong(attemptsLeft = AppLockPolicy.MAX_ATTEMPTS - failed)
        }
    }

    /** Turns biometric unlock on (after one successful check) or off. */
    fun setBiometricEnabled(enabled: Boolean) = store.setBiometricEnabled(enabled)

    /** Saves [timer] unless it is looser than the institution's [maxAllowed] (FR-LOCK-05/06). */
    fun setAutoLock(timer: AutoLockTimer, maxAllowed: AutoLockTimer = AppLockPolicy.MAX_AUTO_LOCK) {
        if (timer <= maxAllowed) store.setAutoLock(timer)
    }

    /** Forgets the officer's passcode, biometric choice and attempts (sign-out). */
    fun clear() = store.clear()
}
