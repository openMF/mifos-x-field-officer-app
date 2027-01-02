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

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** KMPPT-105 (M4): the secret is only ever read in scope, compared in constant time, and wiped. */
class SensitiveStringTest {

    @Test
    fun readGivesTheCharactersInScope() {
        SensitiveString.fromString("secret123").use { secret ->
            assertEquals("secret123", secret.read { it.concatToString() })
        }
    }

    @Test
    fun utf8BytesAreAFreshCopy() {
        val secret = SensitiveString.fromString("pässwörd")
        val bytes = secret.toUtf8Bytes()
        assertContentEquals("pässwörd".encodeToByteArray(), bytes)
        bytes.fill(0)
        assertEquals("pässwörd", secret.read { it.concatToString() }, "wiping the copy leaves the secret intact")
    }

    @Test
    fun closeZerosTheBufferAndBlocksReads() {
        val buffer = "secret123".toCharArray()
        val secret = SensitiveString(buffer)
        secret.close()
        assertTrue(buffer.all { it == '\u0000' }, "the backing array is overwritten")
        assertTrue(secret.isClosed)
        assertFailsWith<IllegalStateException> { secret.read { it } }
        assertFailsWith<IllegalStateException> { secret.toUtf8Bytes() }
        secret.close() // a second close is harmless
    }

    @Test
    fun fromCharsZeroesTheCallersArray() {
        val field = "hunter2".toCharArray()
        val secret = SensitiveString.fromChars(field)
        assertTrue(field.all { it == '\u0000' }, "the caller's buffer no longer holds the secret")
        assertEquals("hunter2", secret.read { it.concatToString() })
    }

    @Test
    fun toStringIsRedacted() {
        assertEquals("SensitiveString[REDACTED]", SensitiveString.fromString("secret123").toString())
    }

    @Test
    fun matchingComparesContent() {
        val a = SensitiveString.fromString("test")
        assertTrue(a.matches(SensitiveString.fromString("test")))
        assertFalse(a.matches(SensitiveString.fromString("tesT")))
        assertFalse(a.matches(SensitiveString.fromString("test2")))
        assertEquals(a, SensitiveString.fromString("test"))
    }

    @Test
    fun aClosedSecretEqualsNothing() {
        val a = SensitiveString.fromString("test")
        val b = SensitiveString.fromString("test")
        a.close()
        assertNotEquals(a, b)
        assertNotEquals(b, a)
    }

    @Test
    fun hashCodeRevealsOnlyTheLength() {
        assertEquals(
            SensitiveString.fromString("aaaa").hashCode(),
            SensitiveString.fromString("zzzz").hashCode(),
        )
    }
}
