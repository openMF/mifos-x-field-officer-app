/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock.ui

import kpt.core.model.applock.AppLockPolicy
import kpt.core.model.applock.AutoLockTimer
import kpt.core.model.applock.BiometricMethod

/** The three uses of the one lock route (ui.yaml#modes). */
enum class LockMode {
    /** First run: create a passcode, then the biometric offer. */
    Setup,

    /** Returning to the app. */
    Unlock,

    /** Settings › Security. */
    Security,
}

/** What the screen is showing (ui.yaml#states, with mismatch / wrong as [PadMessage]s on a pad step). */
enum class LockStep {
    /** set_passcode — the first entry of a new passcode. */
    Create,

    /** confirm_passcode. */
    Confirm,

    /** biometric_offer. */
    BiometricOffer,

    /** locked — the platform unlock button. */
    Locked,

    /** passcode_entry (and passcode_wrong / biometric_changed). */
    Passcode,

    /** security_settings. */
    Security,

    /** Change passcode, step 1: the current passcode. */
    Current,
}

/** The line under the dots. */
sealed interface PadMessage {
    /** confirm_mismatch: "Passcodes don't match. Try again." */
    data object Mismatch : PadMessage

    /**
     * passcode_wrong: "Wrong passcode. {n} attempts left."
     *
     * @property attemptsLeft wrong passcodes still allowed before the first lockout delay
     */
    data class Wrong(val attemptsLeft: Int) : PadMessage

    /**
     * locked_out: "Too many attempts. Try again in m:ss." — the FailedAttemptTracker's delay, counted down live; the
     * pad is disabled until it ends.
     *
     * @property remainingSeconds seconds left in the delay
     * @property attemptsBeforeWipe wrong passcodes left before local data is erased
     */
    data class LockedOut(val remainingSeconds: Int, val attemptsBeforeWipe: Int) : PadMessage
}

/**
 * Who the lock greets — never more than this; nothing about clients or accounts (NFR-LOCK-01).
 *
 * @property firstName "Irving" in "Welcome back, Irving"
 * @property initials the avatar's letters
 * @property username the account line's first half
 * @property tenant the account line's second half
 */
data class Officer(
    val firstName: String = "",
    val initials: String = "",
    val username: String = "",
    val tenant: String = "",
)

/**
 * The app lock screen's state. The digits typed are not here — only how many — so nothing that renders or logs state
 * can show them.
 *
 * @property mode setup, unlock or security
 * @property step the state on screen
 * @property entered digits typed so far (0 to [length])
 * @property length digits in the passcode — the stored one, or the officer's choice while creating one
 * @property message the line under the dots, if any
 * @property shake bumped each time the dots shake and clear
 * @property officer who is signed in
 * @property method the platform's biometric
 * @property biometricAvailable a biometric is enrolled on the device
 * @property biometricEnabled biometric unlock is on
 * @property biometricChanged the device's biometrics changed: the passcode first (biometric_changed)
 * @property autoLock the officer's timer
 * @property maxAutoLock the institution's limit
 * @property signingOut the sign-out overlay is showing (signing_out)
 * @property lockedOut a lockout delay is running: the pad is disabled and [message] counts it down (locked_out)
 * @property wipedNotice setup follows a wipe: the Create step explains why (data_wiped)
 */
data class AppLockState(
    val mode: LockMode,
    val step: LockStep,
    val entered: Int = 0,
    val length: Int = AppLockPolicy.DEFAULT_PASSCODE_LENGTH,
    val message: PadMessage? = null,
    val shake: Int = 0,
    val officer: Officer = Officer(),
    val method: BiometricMethod = BiometricMethod.FINGERPRINT,
    val biometricAvailable: Boolean = false,
    val biometricEnabled: Boolean = false,
    val biometricChanged: Boolean = false,
    val autoLock: AutoLockTimer = AutoLockTimer.M5,
    val maxAutoLock: AutoLockTimer = AppLockPolicy.MAX_AUTO_LOCK,
    val signingOut: Boolean = false,
    val lockedOut: Boolean = false,
    val wipedNotice: Boolean = false,
) {
    /** A pad (dots + number pad) is on screen. */
    val showsPad: Boolean get() = step in PAD_STEPS

    /** The pad takes input: on screen, not signing out, and no lockout delay running. */
    val padEnabled: Boolean get() = showsPad && !signingOut && !lockedOut

    private companion object {
        val PAD_STEPS = setOf(LockStep.Create, LockStep.Confirm, LockStep.Passcode, LockStep.Current)
    }
}

/** What the screen can ask for (ui.yaml#components on_click / on_select / on_toggle). */
sealed interface AppLockAction {
    /**
     * A digit on the pad or the keyboard.
     *
     * @property digit 0–9
     */
    data class Key(val digit: Int) : AppLockAction

    /** The pad's backspace. */
    data object Backspace : AppLockAction

    /**
     * unlock_button.
     *
     * @property reason the system prompt's title
     */
    data class UnlockBiometric(val reason: String) : AppLockAction

    /** use_passcode_button. */
    data object UsePasscode : AppLockAction

    /**
     * passcode_length chips on Create: how many digits the new passcode has.
     *
     * @property length one of [AppLockPolicy.PASSCODE_LENGTHS]
     */
    data class SetLength(val length: Int) : AppLockAction

    /** forgot_passcode_link. */
    data object Forgot : AppLockAction

    /** switch_account_link. */
    data object SwitchAccount : AppLockAction

    /**
     * turn_on_biometric_button.
     *
     * @property reason the system prompt's title
     */
    data class TurnOnBiometric(val reason: String) : AppLockAction

    /** not_now_button. */
    data object NotNow : AppLockAction

    /**
     * autolock_list.
     *
     * @property timer the chosen timer
     */
    data class SetAutoLock(val timer: AutoLockTimer) : AppLockAction

    /**
     * biometric_switch.
     *
     * @property on the switch's new position
     * @property reason the system prompt's title when turning on
     */
    data class SetBiometric(val on: Boolean, val reason: String) : AppLockAction

    /** change_passcode_row. */
    data object ChangePasscode : AppLockAction

    /** System back or the top bar's back. */
    data object Back : AppLockAction
}

/** One-shot outcomes the route acts on. */
sealed interface AppLockEvent {
    /** Settings › Security closed. */
    data object Close : AppLockEvent
}
