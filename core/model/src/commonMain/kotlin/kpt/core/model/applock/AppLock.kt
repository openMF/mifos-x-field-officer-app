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

/**
 * How long the app may sit unused before it locks (Settings › Security, FR-LOCK-05).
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
 * The institution's app-lock policy (FR-LOCK-05/06). A stricter policy wins over the officer's choice.
 *
 * Read from app-profile until the server has a field for it (appLock docs.yaml#open_questions); this fork sets no
 * limit stricter than the longest timer.
 */
object AppLockPolicy {
    /** The longest auto-lock timer an officer may choose. */
    val MAX_AUTO_LOCK: AutoLockTimer = AutoLockTimer.M5

    /** Wrong passcodes that sign the officer out (SecurityPolicy.lockAfterFailedAttempts). */
    const val MAX_ATTEMPTS: Int = 5

    /** The passcode lengths an officer may choose from when creating one. */
    val PASSCODE_LENGTHS: List<Int> = listOf(4, 6, 8)

    /** The length offered first, and assumed when none is stored. */
    const val DEFAULT_PASSCODE_LENGTH: Int = 4

    /** Time in the background after which the app locks on return, whatever the timer says. */
    const val BACKGROUND_LOCK_MILLIS: Long = 5_000L
}

/**
 * The app lock's stored settings. The passcode itself is never here — only whether one is set.
 *
 * @property hasPasscode a passcode hash is stored on this device
 * @property biometricEnabled fingerprint / face unlock is on
 * @property autoLock the officer's auto-lock timer
 * @property failedAttempts consecutive wrong passcodes since the last unlock
 * @property passcodeLength digits in the stored passcode — the officer's choice when they created it
 */
data class AppLockSettings(
    val hasPasscode: Boolean = false,
    val biometricEnabled: Boolean = false,
    val autoLock: AutoLockTimer = AutoLockTimer.M5,
    val failedAttempts: Int = 0,
    val passcodeLength: Int = AppLockPolicy.DEFAULT_PASSCODE_LENGTH,
)

/**
 * A stored passcode: a salted, stretched hash (MIFOSAC-718). The digits are never stored.
 *
 * @property hash hex of the derived key
 * @property salt hex of the random salt
 */
data class PasscodeRecord(val hash: String, val salt: String)
