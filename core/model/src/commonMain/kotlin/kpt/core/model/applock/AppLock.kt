/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.applock

/** The platform's biometric method — drives the unlock label and icon. Resolved by `core/platform` at DI time. */
enum class BiometricMethod {
    /** Android fingerprint. */
    FINGERPRINT,

    /** iOS Face ID. */
    FACE_ID,

    /** macOS / iOS Touch ID. */
    TOUCH_ID,

    /** Windows Hello. */
    WINDOWS_HELLO,

    /** Web platform authenticator (passkey). */
    PASSKEY,
}

/**
 * How long the app may sit unused before it locks (Settings › Security).
 *
 * @property millis the idle time after which the app locks
 */
enum class AutoLockTimer(val millis: Long) {
    /** Locks the moment the app leaves the screen. */
    IMMEDIATELY(0L),

    /** After 5 seconds. */
    S5(5_000L),

    /** After 30 seconds. */
    S30(30_000L),

    /** After 1 minute. */
    M1(60_000L),

    /** After 5 minutes — the default. */
    M5(300_000L),
}

/**
 * The app-lock policy. A fork (or, later, a server field) may set a stricter limit; the stricter one wins over the
 * user's choice.
 *
 * [MAX_ATTEMPTS] mirrors the template-managed [kpt.core.base.security.SecurityPolicy] `lockAfterFailedAttempts`: the
 * vault locks at this count, and the app lock treats that as a sign-out / local reset so the vault's own data-wipe
 * threshold is never reached from the lock screen.
 */
object AppLockPolicy {
    /** The longest auto-lock timer a user may choose. */
    val MAX_AUTO_LOCK: AutoLockTimer = AutoLockTimer.M5

    /** Wrong passcodes before the app signs out / resets (== SecurityPolicy.lockAfterFailedAttempts). */
    const val MAX_ATTEMPTS: Int = 5

    /** The passcode lengths a user may choose from when creating one. */
    val PASSCODE_LENGTHS: List<Int> = listOf(4, 6, 8)

    /** The length offered first, and assumed when none is stored. */
    const val DEFAULT_PASSCODE_LENGTH: Int = 4

    /** Time in the background after which the app locks on return, whatever the timer says. */
    const val BACKGROUND_LOCK_MILLIS: Long = 5_000L
}

/**
 * The app lock's non-secret settings. The passcode itself is NEVER here (the template-managed
 * [kpt.core.base.security.SecureVault] holds the passcode-wrapped data key); this is only the prefs the UI reads.
 *
 * @property hasPasscode a passcode is set on this device (the vault has a credential)
 * @property biometricEnabled fingerprint / face unlock is on
 * @property autoLock the user's auto-lock timer
 * @property failedAttempts consecutive wrong passcodes since the last unlock (snapshot from the vault ledger)
 * @property passcodeLength digits in the stored passcode — the user's choice when they created it
 */
data class AppLockSettings(
    val hasPasscode: Boolean = false,
    val biometricEnabled: Boolean = false,
    val autoLock: AutoLockTimer = AutoLockTimer.M5,
    val failedAttempts: Int = 0,
    val passcodeLength: Int = AppLockPolicy.DEFAULT_PASSCODE_LENGTH,
)
