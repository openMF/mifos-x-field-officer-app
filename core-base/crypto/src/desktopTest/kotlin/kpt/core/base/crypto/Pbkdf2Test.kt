/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.crypto

import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/**
 * PBKDF2-HMAC-SHA256 checked three ways: a published vector, the JDK's own implementation, and the
 * pure-Kotlin version web uses agreeing with the native one byte for byte.
 */
class Pbkdf2Test {

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

    @Test
    fun kotlinSha256MatchesTheFipsVector() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            hex(KotlinSha256.digest("abc".encodeToByteArray())),
        )
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hex(KotlinSha256.digest(ByteArray(0))),
        )
    }

    @Test
    fun matchesTheRfc7914Vector() {
        // RFC 7914 §11: PBKDF2-HMAC-SHA256, P = "passwd", S = "salt", c = 1, dkLen = 64.
        assertEquals(
            "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc" +
                "49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783",
            hex(pbkdf2HmacSha256("passwd".encodeToByteArray(), "salt".encodeToByteArray(), 1, 64)),
        )
    }

    @Test
    fun matchesTheJdkImplementation() {
        val salt = ByteArray(16) { it.toByte() }
        val jdk = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec("4711".toCharArray(), salt, 10_000, 256)).encoded

        assertContentEquals(jdk, pbkdf2HmacSha256("4711".encodeToByteArray(), salt, 10_000, 32))
    }

    @Test
    fun thePureKotlinWebVersionMatchesTheNativeOne() {
        val salt = "per-user-salt".encodeToByteArray()
        val native = pbkdf2HmacSha256("passcode-9182".encodeToByteArray(), salt, 2_000, 32)
        val kotlin = pbkdf2(KotlinSha256.hmac("passcode-9182".encodeToByteArray()), salt, 2_000, 32)
        assertContentEquals(native, kotlin)
    }

    @Test
    fun aLongKeyIsHashedFirstAsHmacRequires() {
        val longKey = ByteArray(100) { 0x61 }
        val salt = "s".encodeToByteArray()
        assertContentEquals(
            pbkdf2HmacSha256(longKey, salt, 3, 32),
            pbkdf2(KotlinSha256.hmac(longKey), salt, 3, 32),
        )
    }
}
