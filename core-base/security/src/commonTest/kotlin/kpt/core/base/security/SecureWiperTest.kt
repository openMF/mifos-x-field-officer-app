/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import kpt.core.base.common.security.WipeTarget
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * KMPPT-102 (C4): a wipe destroys what it says it destroys, or says it did not.
 *
 * The Android wiper used to log and return, and the attempt tracker then reported `DATA_WIPED`.
 * These tests pin the opposite: every registered target runs, and any failure — including nothing
 * being registered at all — is an exception the caller cannot mistake for success.
 */
class SecureWiperTest {

    @Test
    fun everyTargetIsWiped() {
        val store = mutableMapOf("token" to "abc", "passcode" to "4711")
        var keyDeleted = false
        val wiper = SecureWiper(
            listOf(
                WipeTarget("secure settings") { store.clear() },
                WipeTarget("field encryption key") { keyDeleted = true },
            ),
        )

        wiper.wipeSecureStorage()

        assertTrue(store.isEmpty())
        assertTrue(keyDeleted)
    }

    @Test
    fun aFailingTargetFailsTheWipeButTheOthersStillRun() {
        var databaseDeleted = false
        val wiper = SecureWiper(
            listOf(
                WipeTarget("field encryption key") { error("Keystore busy") },
                WipeTarget("database") { databaseDeleted = true },
            ),
        )

        val failure = assertFailsWith<WipeIncompleteException> { wiper.wipeSecureStorage() }

        assertEquals(listOf("field encryption key"), failure.failedTargets)
        assertTrue(databaseDeleted, "one failing target must not leave the rest unwiped")
    }

    @Test
    fun aWipeWithNothingRegisteredIsAFailure() {
        // The old behaviour: nothing deleted, success reported.
        assertFailsWith<WipeIncompleteException> { SecureWiper(emptyList()).wipeSecureStorage() }
    }

    @Test
    fun theTrackerOnlyReportsDataWipedAfterTheTargetsRan() {
        var wiped = false
        val tracker = FailedAttemptTracker(
            SecurityPolicy(lockAfterFailedAttempts = 1, wipeAfterFailedAttempts = 2),
            SecureWiper(listOf(WipeTarget("database") { wiped = true })),
        )

        tracker.recordFailure()
        assertEquals(FailureAction.DATA_WIPED, tracker.recordFailure())
        assertTrue(wiped)
    }

    @Test
    fun scrubMemoryZeroesTheBuffer() {
        val secret = byteArrayOf(1, 2, 3)
        SecureWiper(emptyList()).scrubMemory(secret)
        assertContentEquals(byteArrayOf(0, 0, 0), secret)
    }
}
