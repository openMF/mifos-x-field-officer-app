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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kpt.core.model.applock.AppLockPolicy
import kpt.core.model.applock.AutoLockTimer
import kotlin.time.Clock

/** What the app shell shows above everything else. */
enum class LockGate {
    /** Nothing: the app itself. */
    Open,

    /** The lock screen (appLock unlock mode). */
    Locked,

    /** Create a passcode (appLock setup mode) — required before the app opens. */
    Setup,

    /** "Get ready for offline" (offlineSync first run), right after a first sign-in. */
    GetReady,
}

/**
 * Decides when the app is covered by the lock (FR-LOCK-05): every cold start, more than 5 seconds in the background,
 * or idle past the officer's timer — and the first-run sequence after a first sign-in (Get ready → Create a passcode).
 *
 * The shell draws the lock OVER the navigation instead of navigating to it, so unlocking returns to the exact screen
 * the officer left (flow.yaml#flow_logic `pop` to the previous screen). In memory: a new process starts
 * [LockGate.Locked].
 *
 * @property repository the passcode and settings the gate reads
 */
class AppLockGate(
    val repository: AppLockRepository,
    signedIn: StateFlow<Boolean>,
    scope: CoroutineScope,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val gate = MutableStateFlow(
        when {
            !signedIn.value -> LockGate.Open
            repository.settings.value.hasPasscode -> LockGate.Locked
            else -> LockGate.Setup
        },
    )

    /** The current cover. */
    val state: StateFlow<LockGate> = gate.asStateFlow()

    private var backgroundAt: Long? = null
    private var lastTouch: Long = clock()

    init {
        scope.launch {
            var wasSignedIn = signedIn.value
            signedIn.collect { isSignedIn ->
                when {
                    // Signed out — by the lock, Settings or a rejected session — the next officer sets their own
                    // passcode.
                    !isSignedIn -> {
                        repository.clear()
                        gate.value = LockGate.Open
                    }
                    // A sign-in: Get ready, then Create a passcode, before the app opens (flow: signin → offlineSync
                    // first_run → appLock setup).
                    !wasSignedIn && !repository.settings.value.hasPasscode -> gate.value = LockGate.GetReady
                }
                wasSignedIn = isSignedIn
            }
        }
    }

    /** Get ready finished (downloaded or Later). */
    fun getReadyDone() {
        if (gate.value == LockGate.GetReady) gate.value = LockGate.Setup
    }

    /** The passcode is set (and the biometric offer answered). */
    fun setupDone() = open()

    /** The officer unlocked. */
    fun unlocked() = open()

    /** The app left the screen. */
    fun background() {
        if (gate.value == LockGate.Open) backgroundAt = clock()
    }

    /** The app came back: locks after more than 5 seconds away, or on any return with [AutoLockTimer.IMMEDIATELY]. */
    fun foreground() {
        val left = backgroundAt ?: return
        backgroundAt = null
        val timer = repository.settings.value.autoLock
        val away = clock() - left
        val threshold = minOf(AppLockPolicy.BACKGROUND_LOCK_MILLIS, timer.millis)
        if (timer == AutoLockTimer.IMMEDIATELY || away > threshold) lock()
    }

    /** The officer touched the screen: the idle timer starts again. */
    fun touch() {
        lastTouch = clock()
    }

    /** Locks if the app has been idle past the timer. [AutoLockTimer.IMMEDIATELY] locks only on leaving. */
    fun checkIdle() {
        val timer = repository.settings.value.autoLock
        if (timer != AutoLockTimer.IMMEDIATELY && clock() - lastTouch >= timer.millis) lock()
    }

    private fun lock() {
        if (gate.value == LockGate.Open && repository.settings.value.hasPasscode) gate.value = LockGate.Locked
    }

    private fun open() {
        gate.value = LockGate.Open
        backgroundAt = null
        touch()
    }
}
