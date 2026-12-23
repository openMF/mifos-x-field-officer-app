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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.applock.AppLockGate
import kpt.core.data.applock.AppLockRepository
import kpt.core.data.applock.BiometricOutcome
import kpt.core.data.applock.BiometricUnlock
import kpt.core.data.applock.PasscodeCheck
import kpt.core.data.applock.SignOutNotice
import kpt.core.data.auth.AuthCommandRepository
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.serverconfig.ServerConfigRepository
import kpt.core.data.session.SessionRepository
import kpt.core.model.applock.AppLockPolicy
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.objects.users.User
import kpt.core.model.utils.ServerConfig

/**
 * The app lock (feature appLock, flow.yaml#transitions): set a passcode, unlock, and Settings › Security.
 *
 * Device-only and offline (FR-LOCK-03): the passcode is checked against the hash in [AppLockRepository], the biometric
 * is the system prompt behind [BiometricUnlock], and the lock opens through [AppLockGate]. The digits typed live in
 * this class only, never in the state.
 */
class AppLockViewModel(
    mode: LockMode,
    private val repository: AppLockRepository,
    private val gate: AppLockGate,
    private val biometric: BiometricUnlock,
    private val auth: AuthCommandRepository,
    private val signOutNotice: SignOutNotice,
    session: SessionRepository,
    serverConfig: ServerConfigRepository,
    dashboard: DashboardRepository,
) : BaseViewModel<AppLockState, AppLockEvent, AppLockAction>(
    initialState(mode, repository, biometric),
) {
    private var digits = ""
    private var firstEntry = ""

    init {
        // The name Home greets the officer by — the cached user record (firstname / lastname), so it shows offline.
        viewModelScope.launch {
            session.sessionStream(viewModelScope).state.filterIsInstance<ScreenState.Content<User>>().collectLatest {
                val user = it.data
                mutableStateFlow.value = state.copy(officer = officerOf(null, user.username.orEmpty(), state.officer))
                dashboard.userStream(user.userId, viewModelScope).state
                    .filterIsInstance<ScreenState.Content<DashboardUser>>()
                    .collect { me ->
                        mutableStateFlow.value =
                            state.copy(officer = officerOf(me.data, user.username.orEmpty(), state.officer))
                    }
            }
        }
        viewModelScope.launch {
            serverConfig.serverConfigStream(viewModelScope).state
                .filterIsInstance<ScreenState.Content<ServerConfig>>()
                .collect { mutableStateFlow.value = state.copy(officer = state.officer.copy(tenant = it.data.tenant)) }
        }
    }

    override fun handleAction(action: AppLockAction) {
        when (action) {
            is AppLockAction.Key -> key(action.digit)
            AppLockAction.Backspace -> setDigits(digits.dropLast(1))
            is AppLockAction.UnlockBiometric -> unlockWithBiometric(action.reason)
            AppLockAction.UsePasscode -> mutableStateFlow.value = state.copy(step = LockStep.Passcode)
            AppLockAction.Forgot, AppLockAction.SwitchAccount -> signOut(tooManyAttempts = false)
            is AppLockAction.TurnOnBiometric -> turnOnBiometric(action.reason)
            AppLockAction.NotNow -> gate.setupDone()
            is AppLockAction.SetAutoLock -> {
                repository.setAutoLock(action.timer, maxAllowed = state.maxAutoLock)
                mutableStateFlow.value = state.copy(autoLock = repository.settings.value.autoLock)
            }
            is AppLockAction.SetBiometric -> setBiometric(action.on, action.reason)
            AppLockAction.ChangePasscode -> startPad(LockStep.Current)
            AppLockAction.Back -> back()
            is AppLockAction.SetLength -> setLength(action.length)
        }
    }

    // ─────────────────────────────────────────────── the pad ───────────────────────────────────────────────

    private fun key(digit: Int) {
        if (!state.showsPad || state.signingOut || digits.length >= state.length) return
        // s_retry: the mismatch line stays until the first digit of the new attempt.
        if (state.message == PadMessage.Mismatch) mutableStateFlow.value = state.copy(message = null)
        setDigits(digits + digit)
        if (digits.length == state.length) complete(digits)
    }

    /** A new passcode's length is the officer's choice — only on Create, before its first digit. */
    private fun setLength(length: Int) {
        if (state.step != LockStep.Create || digits.isNotEmpty() || length !in AppLockPolicy.PASSCODE_LENGTHS) return
        mutableStateFlow.value = state.copy(length = length, message = null)
    }

    private fun setDigits(value: String) {
        digits = value
        mutableStateFlow.value = state.copy(entered = value.length)
    }

    private fun complete(entry: String) {
        when (state.step) {
            LockStep.Create -> {
                firstEntry = entry
                startPad(LockStep.Confirm)
            }
            LockStep.Confirm -> confirm(entry)
            LockStep.Passcode -> check(entry, onCorrect = ::unlocked)
            LockStep.Current -> check(entry, onCorrect = { startPad(LockStep.Create) })
            else -> Unit
        }
    }

    private fun confirm(entry: String) {
        if (entry != firstEntry) {
            firstEntry = ""
            startPad(LockStep.Create, message = PadMessage.Mismatch, shake = true)
            return
        }
        repository.setPasscode(entry)
        firstEntry = ""
        when {
            state.mode == LockMode.Security -> startPad(LockStep.Security)
            biometric.isAvailable() -> mutableStateFlow.value = state.copy(step = LockStep.BiometricOffer, entered = 0)
            else -> gate.setupDone()
        }
    }

    private fun check(entry: String, onCorrect: () -> Unit) {
        when (val result = repository.check(entry)) {
            PasscodeCheck.Correct -> {
                setDigits("")
                mutableStateFlow.value = state.copy(message = null)
                onCorrect()
            }
            is PasscodeCheck.Wrong ->
                startPad(state.step, message = PadMessage.Wrong(result.attemptsLeft), shake = true)
            PasscodeCheck.LockedOut -> signOut(tooManyAttempts = true)
        }
    }

    private fun startPad(step: LockStep, message: PadMessage? = null, shake: Boolean = false) {
        digits = ""
        mutableStateFlow.value = state.copy(
            step = step,
            entered = 0,
            message = message,
            shake = if (shake) state.shake + 1 else state.shake,
        )
    }

    // ───────────────────────────────────────────── biometric ─────────────────────────────────────────────

    private fun unlockWithBiometric(reason: String) = viewModelScope.launch {
        when (biometric.authenticate(reason)) {
            BiometricOutcome.Success -> unlocked()
            // u_bio_fail: a refused biometric is an attempt, and the pad takes over.
            BiometricOutcome.Rejected -> mutableStateFlow.value = state.copy(step = LockStep.Passcode)
            // u_bio_cancel: dismissed or unavailable is not an attempt (FR-LOCK-07).
            BiometricOutcome.Cancelled, BiometricOutcome.Unavailable -> Unit
        }
    }

    private fun turnOnBiometric(reason: String) = viewModelScope.launch {
        if (biometric.authenticate(reason) == BiometricOutcome.Success) {
            enableBiometric()
            gate.setupDone()
        }
    }

    private fun setBiometric(on: Boolean, reason: String) {
        if (!on) {
            repository.setBiometricEnabled(false)
            mutableStateFlow.value = state.copy(biometricEnabled = false)
            return
        }
        viewModelScope.launch {
            if (biometric.authenticate(reason) == BiometricOutcome.Success) enableBiometric()
        }
    }

    private fun enableBiometric() {
        repository.setBiometricEnabled(true)
        biometric.rememberEnrollment()
        mutableStateFlow.value = state.copy(biometricEnabled = true, biometricChanged = false)
    }

    // ──────────────────────────────────────────── leaving ────────────────────────────────────────────

    private fun unlocked() {
        // u_pass_ok from biometric_changed: the new enrollment is accepted once the passcode proves the officer.
        if (state.biometricChanged) biometric.rememberEnrollment()
        gate.unlocked()
    }

    private fun signOut(tooManyAttempts: Boolean) {
        if (state.signingOut) return
        if (tooManyAttempts) signOutNotice.tooManyAttempts()
        mutableStateFlow.value = state.copy(signingOut = true, entered = 0)
        digits = ""
        // Session only: downloaded data and unsynced work stay for the next sign-in (FR-LOCK-04). The gate opens on
        // its own once the session is gone, and the root navigation shows sign-in.
        viewModelScope.launch { auth.signOut(clearLocalData = false) }
    }

    private fun back() {
        when {
            state.mode != LockMode.Security -> Unit
            state.step == LockStep.Security -> sendEvent(AppLockEvent.Close)
            // sec_change_back: nothing changes until the new passcode is confirmed.
            else -> {
                firstEntry = ""
                startPad(LockStep.Security)
            }
        }
    }

    private companion object {
        fun initialState(mode: LockMode, repository: AppLockRepository, biometric: BiometricUnlock): AppLockState {
            val settings = repository.settings.value
            val available = biometric.isAvailable()
            val biometricOn = settings.biometricEnabled && available
            val changed = biometricOn && mode == LockMode.Unlock && biometric.enrollmentChanged()
            val step = when (mode) {
                LockMode.Setup -> LockStep.Create
                LockMode.Security -> LockStep.Security
                LockMode.Unlock -> if (biometricOn && !changed) LockStep.Locked else LockStep.Passcode
            }
            return AppLockState(
                mode = mode,
                step = step,
                method = biometric.method,
                biometricAvailable = available,
                biometricEnabled = settings.biometricEnabled,
                biometricChanged = changed,
                autoLock = settings.autoLock,
                length = settings.passcodeLength,
                message = settings.failedAttempts.takeIf { it > 0 && mode == LockMode.Unlock }
                    ?.let { PadMessage.Wrong(AppLockPolicy.MAX_ATTEMPTS - it) },
            )
        }

        /** Fineract often stores names upper-case ("IRVING"); the greeting reads them as Home does ("Irving"). */
        private fun String.toNameCase(): String = if (this == uppercase()) {
            lowercase().split(' ').joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }
        } else {
            this
        }

        fun officerOf(me: DashboardUser?, username: String, current: Officer): Officer {
            val first = me?.firstname?.trim().orEmpty().ifEmpty { username }.toNameCase()
            val last = me?.lastname?.trim().orEmpty()
            val initials = (first.take(1) + last.take(1)).uppercase()
            return current.copy(firstName = first, initials = initials, username = username)
        }
    }
}
