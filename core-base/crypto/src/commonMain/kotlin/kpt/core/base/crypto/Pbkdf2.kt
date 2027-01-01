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

/**
 * PBKDF2-HMAC-SHA256 (RFC 8018), for deriving a slow, salted hash from a short secret such as a
 * passcode. Platform-native where the OS has it (JVM `Mac`, Apple CommonCrypto); pure Kotlin on web.
 */
expect fun pbkdf2HmacSha256(password: ByteArray, salt: ByteArray, iterations: Int, keyLengthBytes: Int): ByteArray

/**
 * Iterations a NEW hash uses on this platform: OWASP's 600,000 for PBKDF2-HMAC-SHA256 where the
 * implementation is native, fewer on web where it runs in pure Kotlin. Every hash records its own
 * count, so a hash made on one platform verifies on any other.
 */
expect val pbkdf2DefaultIterations: Int

/** RFC 8018 §5.2 over [prf], an HMAC-SHA256 already keyed with the password. */
internal fun pbkdf2(prf: (ByteArray) -> ByteArray, salt: ByteArray, iterations: Int, keyLengthBytes: Int): ByteArray {
    require(iterations >= 1) { "iterations must be at least 1" }
    require(keyLengthBytes >= 1) { "keyLengthBytes must be at least 1" }
    val blocks = (keyLengthBytes + SHA256_BYTES - 1) / SHA256_BYTES
    val out = ByteArray(blocks * SHA256_BYTES)
    for (block in 1..blocks) {
        var u = prf(salt + block.toBigEndianBytes())
        val t = u.copyOf()
        repeat(iterations - 1) {
            u = prf(u)
            for (j in t.indices) t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
        }
        t.copyInto(out, (block - 1) * SHA256_BYTES)
    }
    return out.copyOf(keyLengthBytes)
}

internal const val SHA256_BYTES = 32

private fun Int.toBigEndianBytes(): ByteArray =
    byteArrayOf((this ushr 24).toByte(), (this ushr 16).toByte(), (this ushr 8).toByte(), toByte())
