/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import co.touchlab.kermit.Logger

/**
 * Tracks failed authentication attempts, imposes an increasing delay once the lockout threshold is
 * reached, and wipes local data at the wipe threshold.
 *
 * The count and the end of the current delay live in [ledger]. In the app that is
 * [VaultAttemptLedger], kept in the encrypted, integrity-protected secure store, so killing the app
 * neither resets the count nor ends a delay early. Before KMPPT-106 the count lived in memory and a
 * restart gave unlimited guesses.
 *
 * @param policy Security policy with attempt thresholds and the delay schedule.
 * @param secureWiper Used to wipe data when wipe threshold is reached. If the wipe cannot destroy
 *   everything, its [WipeIncompleteException] propagates instead of [FailureAction.DATA_WIPED].
 * @param onLockout Callback invoked when a lockout delay starts.
 * @param ledger Where the count and the delay are kept. The in-memory default is for tests only.
 * @param clock Wall-clock milliseconds; tests pass a fake.
 */
class FailedAttemptTracker(
    private val policy: SecurityPolicy,
    private val secureWiper: SecureWiper,
    private val onLockout: () -> Unit = {},
    private val ledger: AttemptLedger = InMemoryAttemptLedger(),
    private val clock: () -> Long = ::currentTimeMillis,
) {
    /** Consecutive failed attempts, including those made before the app last restarted. */
    val currentFailedCount: Int get() = ledger.failedCount

    /** When the current lockout delay ends, in epoch milliseconds; 0 when there is none. */
    val lockedUntilMillis: Long get() = ledger.lockedUntilMillis

    /** Failed attempts left before the wipe threshold destroys local data. */
    val attemptsBeforeWipe: Int get() = (policy.wipeAfterFailedAttempts - ledger.failedCount).coerceAtLeast(0)

    /** Whether a lockout delay is running now. Recoverable — distinct from the wipe threshold. */
    val isLockedOut: Boolean get() = remainingLockoutMillis() > 0

    /** Milliseconds left in the current lockout delay; 0 when the user may try again. */
    fun remainingLockoutMillis(): Long = (ledger.lockedUntilMillis - clock()).coerceAtLeast(0)

    /**
     * Records a failed attempt and returns what happened. The caller must not check a credential while
     * [isLockedOut]: an attempt during a delay is refused, not counted.
     */
    fun recordFailure(): FailureAction {
        val count = ledger.failedCount + 1
        Logger.d(tag = "FailedAttemptTracker") { "Failed attempt $count/${policy.wipeAfterFailedAttempts}" }
        return when {
            count >= policy.wipeAfterFailedAttempts -> {
                Logger.w(tag = "FailedAttemptTracker") { "Wipe threshold reached — wiping secure storage" }
                // Record the attempt first: if the wipe fails part-way, the next launch is still at the threshold.
                ledger.save(count, 0)
                secureWiper.wipeSecureStorage()
                ledger.save(0, 0)
                FailureAction.DATA_WIPED
            }
            count >= policy.lockAfterFailedAttempts -> {
                ledger.save(count, clock() + delayAfter(count) * MILLIS_PER_SECOND)
                onLockout()
                FailureAction.LOCKED_OUT
            }
            else -> {
                ledger.save(count, 0)
                FailureAction.ATTEMPT_RECORDED
            }
        }
    }

    /** Reset the counter after a successful authentication. */
    fun reset() {
        ledger.save(0, 0)
    }

    private fun delayAfter(count: Int): Long {
        val delays = policy.lockoutDelaysSeconds
        if (delays.isEmpty()) return 0
        return delays[(count - policy.lockAfterFailedAttempts).coerceIn(0, delays.lastIndex)].toLong()
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}

/**
 * Where [FailedAttemptTracker] keeps its state. A real ledger must survive an app restart and resist
 * editing, or the attempt limit can be reset from outside the app.
 */
interface AttemptLedger {
    /** Consecutive failed attempts. */
    val failedCount: Int

    /** End of the current lockout delay in epoch milliseconds, or 0. */
    val lockedUntilMillis: Long

    /** Replaces both values in one write. */
    fun save(failedCount: Int, lockedUntilMillis: Long)
}

/** A ledger that forgets everything when the process ends. For tests; the app uses [VaultAttemptLedger]. */
class InMemoryAttemptLedger : AttemptLedger {
    override var failedCount: Int = 0
        private set
    override var lockedUntilMillis: Long = 0
        private set

    override fun save(failedCount: Int, lockedUntilMillis: Long) {
        this.failedCount = failedCount
        this.lockedUntilMillis = lockedUntilMillis
    }
}

/**
 * What the tracker did in response to a failed attempt — the caller's cue for what to show next.
 *
 * Escalates in order: the attempt was counted, a lockout delay started, or the local data was wiped
 * after the final permitted attempt. [DATA_WIPED] is terminal and irreversible, so a caller must treat
 * it as a state change rather than an error message.
 */
enum class FailureAction {
    /** The attempt was counted; the user may try again. */
    ATTEMPT_RECORDED,

    /** A lockout delay started. Recoverable: the user may try again when it ends. */
    LOCKED_OUT,

    /** The wipe threshold was reached and local data has been destroyed. Terminal and irreversible. */
    DATA_WIPED,
}
