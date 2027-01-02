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

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** KMPPT-102: the passcode is stored only as a salted one-way hash and can only be checked, never read. */
class PasscodeHasherTest {

    // Few iterations keep the test fast; the format records them, so verification is the same code path.
    private val hasher = PasscodeHasher(randomBytes = { Random.nextBytes(it) }, iterations = 1_000)

    @Test
    fun theHashNeverContainsThePasscode() {
        val stored = hasher.hash("9182")
        assertFalse("9182" in stored)
        assertTrue(PasscodeHasher.isHash(stored))
    }

    @Test
    fun theRightPasscodeVerifiesAndAWrongOneDoesNot() {
        val stored = hasher.hash("9182")
        assertTrue(hasher.verify("9182", stored))
        assertFalse(hasher.verify("9183", stored))
        assertFalse(hasher.verify("", stored))
    }

    @Test
    fun theSamePasscodeHashesDifferentlyEachTime() {
        // A fresh salt per hash: two users with the same passcode have unrelated hashes.
        assertNotEquals(hasher.hash("1111"), hasher.hash("1111"))
    }

    @Test
    fun aHashMadeWithOtherIterationsStillVerifies() {
        val older = PasscodeHasher(randomBytes = { Random.nextBytes(it) }, iterations = 500).hash("4711")
        assertTrue(hasher.verify("4711", older))
    }

    @Test
    fun aPasscodeStoredAsTypedOrMalformedNeverVerifies() {
        assertFalse(hasher.verify("1234", "1234"))
        assertFalse(PasscodeHasher.isHash("1234"))
        assertFalse(hasher.verify("1234", "pbkdf2-sha256\$x\$\$"))
    }
}
