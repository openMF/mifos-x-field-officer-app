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

import kpt.core.base.security.BiometricUnlockResult
import kpt.core.base.security.FailedAttemptTracker
import kpt.core.base.security.SecureAuthManager
import kpt.core.base.security.SecureVault
import kpt.core.base.security.SecureWiper
import kpt.core.base.security.SecurityPolicy
import kpt.core.base.security.SensitiveString
import kpt.core.base.security.UnlockResult
import kpt.core.base.security.VaultState
import kpt.core.datastore.applock.AppLockStore
import kpt.core.model.applock.AppLockSettings
import kpt.core.model.applock.AutoLockTimer
import kpt.core.model.applock.BiometricMethod

/** The outcome of a passcode entered on the lock screen or in Change passcode. */
sealed interface PasscodeCheck {
    /** It matched; the wrong-attempt count is back to 0 and the security session has started. */
    data object Correct : PasscodeCheck

    /**
     * It did not match and the user may try again at once.
     *
     * @property attemptsLeft wrong passcodes still allowed before the first lockout delay
     */
    data class Wrong(val attemptsLeft: Int) : PasscodeCheck

    /**
     * A lockout delay is running (the policy's ladder: 30 s, 60 s, 5 min, 15 min). The pad must wait it out;
     * a passcode typed meanwhile is refused without being checked, so it is not counted either.
     *
     * @property lockedUntilMillis when the delay ends (epoch ms)
     * @property attemptsBeforeWipe wrong passcodes left before local data is erased
     */
    data class LockedOut(val lockedUntilMillis: Long, val attemptsBeforeWipe: Int) : PasscodeCheck

    /** That was the last permitted attempt: every local trace was erased ([SecureWiper]). Terminal. */
    data object Wiped : PasscodeCheck

    /** There is no passcode to check (the vault was reset underneath the screen): set one up. */
    data object NotSetUp : PasscodeCheck
}

/** The outcome of a biometric unlock attempt. */
sealed interface BiometricOutcome {
    /** Opened the vault. */
    data object Success : BiometricOutcome

    /** A rejected biometric — the pad takes over (counts as a failed path, not a passcode attempt). */
    data object Rejected : BiometricOutcome

    /** The enrolled biometrics changed: the credential is needed, then biometric is re-offered. */
    data object EnrollmentChanged : BiometricOutcome

    /** Dismissed — not an attempt. */
    data object Cancelled : BiometricOutcome

    /** Biometric unlock is off or unavailable. */
    data object Unavailable : BiometricOutcome
}

/**
 * The platform's biometric facts the controller needs, resolved by the app shell (core/platform + the
 * `core-base/security` authenticator) so neither the controller nor the feature touches a platform API.
 *
 * @property method the platform's biometric, for the unlock label and icon
 * @property isAvailable whether a biometric is enrolled on the device
 * @property enrollmentChanged whether the enrolled biometrics changed since the last successful biometric unlock
 * @property rememberEnrollment records the current enrollment after a successful biometric operation
 */
class BiometricHooks(
    val method: BiometricMethod,
    val isAvailable: () -> Boolean,
    val enrollmentChanged: () -> Boolean,
    val rememberEnrollment: () -> Unit,
)

/**
 * The app lock's single seam over the TEMPLATE-MANAGED `core-base/security` primitives (feature appLock, business_logic
 * `crud`): the [SecureVault] holds the passcode-wrapped data key, the [FailedAttemptTracker] keeps the persisted
 * wrong-attempt ledger and runs the lockout ladder / wipe threshold, the [SecureAuthManager] is the one success entry
 * (it resets the ledger and starts the security session), and the [SecureWiper] scrubs every credential buffer once
 * the vault has seen it. This adapter translates their results into the UI's vocabulary and holds only the two
 * non-secret prefs ([AppLockStore]: auto-lock timer + passcode length).
 *
 * Passcodes arrive as [SensitiveString]s and are closed here: nothing above this class keeps a credential after the
 * check, and nothing in this class keeps one at all.
 *
 * `feature/applock` depends on THIS (a `core/` seam) for every vault operation; it reaches `core-base/security`
 * directly only for the [SensitiveString] buffer type.
 */
class AppLockController(
    private val vault: SecureVault,
    private val tracker: FailedAttemptTracker,
    private val auth: SecureAuthManager,
    private val wiper: SecureWiper,
    private val store: AppLockStore,
    private val policy: SecurityPolicy,
    private val biometric: BiometricHooks,
) {
    private var wipeNoticePending = false

    /** The platform's biometric method, for the unlock label and icon. */
    val method: BiometricMethod get() = biometric.method

    /** A snapshot of the current settings from the vault state + the prefs store. */
    fun settings(): AppLockSettings {
        val state = vault.state.value
        return AppLockSettings(
            hasPasscode = state !is VaultState.NoCredential,
            biometricEnabled = when (state) {
                is VaultState.Locked -> state.biometricEnabled
                is VaultState.Unlocked -> state.biometricEnabled
                VaultState.NoCredential -> false
            },
            autoLock = store.autoLock.value,
            failedAttempts = (state as? VaultState.Locked)?.failedAttempts ?: 0,
            passcodeLength = store.passcodeLength.value,
        )
    }

    /** Wrong passcodes still allowed before the first lockout delay starts. */
    val attemptsBeforeLockout: Int
        get() = (policy.lockAfterFailedAttempts - tracker.currentFailedCount).coerceAtLeast(0)

    /** Wrong passcodes left before local data is erased. */
    val attemptsBeforeWipe: Int get() = tracker.attemptsBeforeWipe

    /** Milliseconds left in the current lockout delay; 0 when the pad may be used. Persisted across restarts. */
    fun remainingLockoutMillis(): Long = tracker.remainingLockoutMillis()

    /**
     * True once, right after a wipe: the setup screen that follows shows the user why they are setting a passcode
     * again. In-memory on purpose — the wipe happens in this process and setup follows in the same one.
     */
    fun consumeWipeNotice(): Boolean = wipeNoticePending.also { wipeNoticePending = false }

    /** Whether a biometric is enrolled on the device. */
    fun isBiometricAvailable(): Boolean = biometric.isAvailable()

    /** Whether the device's enrolled biometrics changed since the last successful biometric unlock. */
    fun hasEnrollmentChanged(): Boolean = biometric.enrollmentChanged()

    /** Stores [passcode] as the credential and closes it; the vault wraps the data key, the digits are never stored. */
    suspend fun setPasscode(passcode: SensitiveString) {
        val bytes = passcode.toUtf8Bytes()
        try {
            vault.setCredential(bytes)
            store.setPasscodeLength(bytes.size)
        } finally {
            wiper.scrubMemory(bytes)
            passcode.close()
        }
    }

    /**
     * Checks [passcode] and closes it. A wrong one is counted by the tracker; at the policy's
     * `lockAfterFailedAttempts` a lockout delay starts, at `wipeAfterFailedAttempts` local data is wiped.
     */
    suspend fun check(passcode: SensitiveString): PasscodeCheck {
        val bytes = passcode.toUtf8Bytes()
        val result = try {
            vault.unlock(bytes)
        } finally {
            wiper.scrubMemory(bytes)
            passcode.close()
        }
        return when (result) {
            UnlockResult.Unlocked -> {
                auth.onAuthSuccess()
                PasscodeCheck.Correct
            }
            UnlockResult.Wiped -> {
                wipeNoticePending = true
                PasscodeCheck.Wiped
            }
            UnlockResult.NotSetUp -> PasscodeCheck.NotSetUp
            is UnlockResult.LockedOut -> PasscodeCheck.LockedOut(result.lockedUntilMillis, tracker.attemptsBeforeWipe)
            is UnlockResult.WrongCredential -> if (tracker.isLockedOut) {
                PasscodeCheck.LockedOut(result.lockedUntilMillis, result.attemptsBeforeWipe)
            } else {
                PasscodeCheck.Wrong(attemptsLeft = attemptsBeforeLockout)
            }
        }
    }

    /** Opens the vault with biometric. [EnrollmentChanged][BiometricOutcome.EnrollmentChanged] when it was reset. */
    suspend fun unlockBiometric(reason: String): BiometricOutcome = when (vault.unlockWithBiometric(reason)) {
        BiometricUnlockResult.Unlocked -> {
            biometric.rememberEnrollment()
            auth.onAuthSuccess()
            BiometricOutcome.Success
        }
        BiometricUnlockResult.Invalidated -> BiometricOutcome.EnrollmentChanged
        BiometricUnlockResult.Cancelled -> BiometricOutcome.Cancelled
        BiometricUnlockResult.NotEnabled -> BiometricOutcome.Unavailable
        is BiometricUnlockResult.Failed -> BiometricOutcome.Rejected
    }

    /** Turns biometric unlock on after sealing the data key; returns whether it succeeded. */
    suspend fun enableBiometric(reason: String): Boolean {
        val sealed = vault.enableBiometric(reason) is kpt.core.base.security.BiometricSealResult.Sealed
        if (sealed) biometric.rememberEnrollment()
        return sealed
    }

    /** Turns biometric unlock off. */
    suspend fun disableBiometric() = vault.disableBiometric()

    /** Saves [timer] unless it is looser than the institution's [maxAllowed]. */
    fun setAutoLock(timer: AutoLockTimer, maxAllowed: AutoLockTimer) {
        if (timer <= maxAllowed) store.setAutoLock(timer)
    }

    /** Forgotten passcode / local reset: destroys the vault (every [SecureWiper] target) so setup starts over. */
    suspend fun reset() = vault.reset()
}
