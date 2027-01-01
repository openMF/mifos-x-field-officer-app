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

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kpt.core.base.security.SensitiveString
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.applock.AppLockController
import kpt.core.data.applock.AppLockGate
import kpt.core.data.applock.BiometricOutcome
import kpt.core.data.applock.PasscodeCheck
import kpt.core.model.applock.AppLockPolicy

/**
 * An optional account identity for the lock screen. A fork with sign-in provides one so the lock greets the user;
 * the template demo has none (no login), so the account chrome is hidden (no-account fallback).
 */
fun interface AppLockAccount {
    /** The signed-in identity, or `null` while none is known. */
    fun identity(): Flow<Officer?>
}

/**
 * The app lock (feature appLock, flow.yaml#transitions): set a passcode, unlock, and Settings › Security.
 *
 * Device-only and offline: everything goes through [AppLockController] (the seam over the template-managed
 * core-base/security vault, FailedAttemptTracker, SecureAuthManager and SecureWiper). The digits typed live in a
 * [CharArray] buffer in this class only — never in the state, never in a `String` — and leave it as a
 * [SensitiveString] the controller closes once the vault has seen it.
 *
 * Wrong passcodes climb the policy's ladder: a few are just counted, then each one starts a lockout delay that the pad
 * counts down (30 s, 60 s, 5 min, 15 min — persisted, so a restart does not shorten it), and the last permitted one
 * erases every local trace, after which setup starts over with a notice.
 */
class AppLockViewModel(
    mode: LockMode,
    private val controller: AppLockController,
    private val gate: AppLockGate,
    account: AppLockAccount? = null,
) : BaseViewModel<AppLockState, AppLockEvent, AppLockAction>(
    initialState(mode, controller),
) {
    private val buffer = CharArray(MAX_PASSCODE_LENGTH)
    private var typed = 0
    private var firstEntry: SensitiveString? = null
    private var lockoutJob: Job? = null

    init {
        account?.let { provider ->
            viewModelScope.launch {
                provider.identity().collect { officer ->
                    mutableStateFlow.value = state.copy(officer = officer ?: Officer())
                }
            }
        }
        if (state.lockedOut) countDownLockout()
    }

    override fun handleAction(action: AppLockAction) {
        when (action) {
            is AppLockAction.Key -> key(action.digit)
            AppLockAction.Backspace -> backspace()
            is AppLockAction.UnlockBiometric -> unlockWithBiometric(action.reason)
            AppLockAction.UsePasscode -> mutableStateFlow.value = state.copy(step = LockStep.Passcode)
            AppLockAction.Forgot, AppLockAction.SwitchAccount -> signOut()
            is AppLockAction.TurnOnBiometric -> turnOnBiometric(action.reason)
            AppLockAction.NotNow -> gate.setupDone()
            is AppLockAction.SetAutoLock -> {
                controller.setAutoLock(action.timer, maxAllowed = state.maxAutoLock)
                mutableStateFlow.value = state.copy(autoLock = controller.settings().autoLock)
            }
            is AppLockAction.SetBiometric -> setBiometric(action.on, action.reason)
            AppLockAction.ChangePasscode -> startPad(LockStep.Current)
            AppLockAction.Back -> back()
            is AppLockAction.SetLength -> setLength(action.length)
        }
    }

    // ─────────────────────────────────────────────── the pad ───────────────────────────────────────────────

    private fun key(digit: Int) {
        if (!state.padEnabled || typed >= state.length) return
        // s_retry: the mismatch line stays until the first digit of the new attempt.
        if (state.message == PadMessage.Mismatch) mutableStateFlow.value = state.copy(message = null)
        buffer[typed++] = DIGIT_ZERO + digit
        mutableStateFlow.value = state.copy(entered = typed)
        if (typed == state.length) complete()
    }

    private fun backspace() {
        if (!state.padEnabled || typed == 0) return
        buffer[--typed] = NUL
        mutableStateFlow.value = state.copy(entered = typed)
    }

    /** A new passcode's length is the user's choice — only on Create, before its first digit. */
    private fun setLength(length: Int) {
        if (state.step != LockStep.Create || typed != 0 || length !in AppLockPolicy.PASSCODE_LENGTHS) return
        mutableStateFlow.value = state.copy(length = length, message = null)
    }

    /** Moves the typed digits out of the buffer into a [SensitiveString] and zeroes the buffer. */
    private fun takeEntry(): SensitiveString {
        val entry = SensitiveString.fromChars(buffer.copyOf(typed))
        clearBuffer()
        return entry
    }

    private fun clearBuffer() {
        buffer.fill(NUL)
        typed = 0
    }

    private fun complete() {
        when (state.step) {
            LockStep.Create -> {
                firstEntry = takeEntry()
                startPad(LockStep.Confirm)
            }
            LockStep.Confirm -> confirm(takeEntry())
            LockStep.Passcode -> check(takeEntry(), onCorrect = ::unlocked)
            LockStep.Current -> check(takeEntry(), onCorrect = { startPad(LockStep.Create) })
            else -> Unit
        }
    }

    private fun confirm(entry: SensitiveString) {
        val first = firstEntry
        firstEntry = null
        val matches = first != null && first.matches(entry)
        first?.close()
        if (!matches) {
            entry.close()
            startPad(LockStep.Create, message = PadMessage.Mismatch, shake = true)
            return
        }
        viewModelScope.launch {
            controller.setPasscode(entry)
            when {
                state.mode == LockMode.Security -> startPad(LockStep.Security)
                controller.isBiometricAvailable() ->
                    mutableStateFlow.value = state.copy(step = LockStep.BiometricOffer, entered = 0)
                else -> gate.setupDone()
            }
        }
    }

    private fun check(entry: SensitiveString, onCorrect: () -> Unit) {
        viewModelScope.launch {
            when (val result = controller.check(entry)) {
                PasscodeCheck.Correct -> {
                    mutableStateFlow.value = state.copy(entered = 0, message = null)
                    onCorrect()
                }
                is PasscodeCheck.Wrong ->
                    startPad(state.step, message = PadMessage.Wrong(result.attemptsLeft), shake = true)
                is PasscodeCheck.LockedOut -> lockedOut(result.attemptsBeforeWipe)
                // The last permitted attempt erased local data: setup starts over, with the notice (data_wiped).
                PasscodeCheck.Wiped, PasscodeCheck.NotSetUp -> gate.restartSetup()
            }
        }
    }

    /** locked_out: the pad is disabled and the message counts the delay down; the digits shake and clear. */
    private fun lockedOut(attemptsBeforeWipe: Int) {
        startPad(state.step, message = lockoutMessage(attemptsBeforeWipe), shake = true)
        mutableStateFlow.value = state.copy(lockedOut = true)
        countDownLockout()
    }

    private fun lockoutMessage(attemptsBeforeWipe: Int): PadMessage.LockedOut = PadMessage.LockedOut(
        remainingSeconds = ((controller.remainingLockoutMillis() + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt(),
        attemptsBeforeWipe = attemptsBeforeWipe,
    )

    private fun countDownLockout() {
        lockoutJob?.cancel()
        lockoutJob = viewModelScope.launch {
            while (true) {
                val remaining = controller.remainingLockoutMillis()
                if (remaining <= 0) break
                val message = state.message as? PadMessage.LockedOut
                mutableStateFlow.value = state.copy(
                    message = lockoutMessage(message?.attemptsBeforeWipe ?: controller.attemptsBeforeWipe),
                )
                delay(minOf(remaining, MILLIS_PER_SECOND))
            }
            mutableStateFlow.value = state.copy(lockedOut = false, message = null)
        }
    }

    private fun startPad(step: LockStep, message: PadMessage? = null, shake: Boolean = false) {
        clearBuffer()
        mutableStateFlow.value = state.copy(
            step = step,
            entered = 0,
            message = message,
            shake = if (shake) state.shake + 1 else state.shake,
        )
    }

    // ───────────────────────────────────────────── biometric ─────────────────────────────────────────────

    private fun unlockWithBiometric(reason: String) = viewModelScope.launch {
        when (controller.unlockBiometric(reason)) {
            BiometricOutcome.Success -> unlocked()
            // u_bio_fail: a refused biometric is an attempt, and the pad takes over.
            BiometricOutcome.Rejected -> mutableStateFlow.value = state.copy(step = LockStep.Passcode)
            // The enrollment changed: the passcode first, then biometric is re-offered on the next unlock.
            BiometricOutcome.EnrollmentChanged ->
                mutableStateFlow.value = state.copy(step = LockStep.Passcode, biometricChanged = true)
            // u_bio_cancel: dismissed or unavailable is not an attempt.
            BiometricOutcome.Cancelled, BiometricOutcome.Unavailable -> Unit
        }
    }

    private fun turnOnBiometric(reason: String) = viewModelScope.launch {
        if (controller.enableBiometric(reason)) gate.setupDone()
    }

    private fun setBiometric(on: Boolean, reason: String) {
        viewModelScope.launch {
            if (!on) {
                controller.disableBiometric()
                mutableStateFlow.value = state.copy(biometricEnabled = false)
            } else if (controller.enableBiometric(reason)) {
                mutableStateFlow.value = state.copy(biometricEnabled = true, biometricChanged = false)
            }
        }
    }

    // ──────────────────────────────────────────── leaving ────────────────────────────────────────────

    private fun unlocked() = gate.unlocked()

    private fun signOut() {
        if (state.signingOut) return
        mutableStateFlow.value = state.copy(signingOut = true, entered = 0)
        clearBuffer()
        // No account (template): crypto-shred the vault and start a new passcode. A fork with an account overrides
        // the gate to sign out to its sign-in instead, keeping encrypted offline data and pending drafts.
        viewModelScope.launch {
            controller.reset()
            gate.restartSetup()
        }
    }

    private fun back() {
        when {
            state.mode != LockMode.Security -> Unit
            state.step == LockStep.Security -> sendEvent(AppLockEvent.Close)
            // sec_change_back: nothing changes until the new passcode is confirmed.
            else -> {
                firstEntry?.close()
                firstEntry = null
                startPad(LockStep.Security)
            }
        }
    }

    override fun onCleared() {
        clearBuffer()
        firstEntry?.close()
        super.onCleared()
    }

    private companion object {
        const val MAX_PASSCODE_LENGTH = 8
        const val MILLIS_PER_SECOND = 1_000L
        const val DIGIT_ZERO = '0'
        const val NUL = '\u0000'

        fun initialState(mode: LockMode, controller: AppLockController): AppLockState {
            val settings = controller.settings()
            val available = controller.isBiometricAvailable()
            val biometricOn = settings.biometricEnabled && available
            val changed = biometricOn && mode == LockMode.Unlock && controller.hasEnrollmentChanged()
            val step = when (mode) {
                LockMode.Setup -> LockStep.Create
                LockMode.Security -> LockStep.Security
                LockMode.Unlock -> if (biometricOn && !changed) LockStep.Locked else LockStep.Passcode
            }
            val remaining = if (mode == LockMode.Unlock) controller.remainingLockoutMillis() else 0L
            return AppLockState(
                mode = mode,
                step = step,
                method = controller.method,
                biometricAvailable = available,
                biometricEnabled = settings.biometricEnabled,
                biometricChanged = changed,
                autoLock = settings.autoLock,
                length = settings.passcodeLength,
                message = initialMessage(mode, controller, remaining, settings.failedAttempts),
                lockedOut = remaining > 0,
                wipedNotice = mode == LockMode.Setup && controller.consumeWipeNotice(),
            )
        }

        /** A lockout delay persisted across the restart opens the pad disabled and counting down. */
        fun initialMessage(mode: LockMode, controller: AppLockController, remaining: Long, failed: Int): PadMessage? =
            when {
                mode != LockMode.Unlock -> null
                remaining > 0 -> PadMessage.LockedOut(
                    remainingSeconds = ((remaining + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt(),
                    attemptsBeforeWipe = controller.attemptsBeforeWipe,
                )
                failed > 0 -> PadMessage.Wrong(controller.attemptsBeforeLockout)
                else -> null
            }
    }
}
