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

import kpt.core.base.crypto.pbkdf2DefaultIterations
import kpt.core.base.crypto.pbkdf2HmacSha256
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private const val SCHEME = "pbkdf2-sha256"
private const val SALT_BYTES = 16
private const val HASH_BYTES = 32

/**
 * One-way hashing for the app-lock passcode. The passcode itself is never stored: only
 * `pbkdf2-sha256$<iterations>$<salt>$<hash>` (Base64), with a fresh random salt per passcode.
 *
 * Before KMPPT-102 the passcode was stored as typed and handed back by a getter, so anything able to
 * read the store — or a caller — had the passcode. Now it can only be checked with [verify].
 *
 * A 4–6 digit passcode has little entropy, so hashing alone does not stop an offline guess of every
 * value. What it does: the passcode never sits on disk, in memory dumps or in backups as itself, and a
 * hash lifted from one device says nothing about another. Attempt limits and the hardware-bound
 * encrypted store carry the rest.
 *
 * @param randomBytes the CSPRNG for salts; production passes `SecureRandom.nextBytes`.
 * @param iterations PBKDF2 iterations for NEW hashes; each hash records its own, so older ones still verify.
 */
@OptIn(ExperimentalEncodingApi::class)
class PasscodeHasher(
    private val randomBytes: (Int) -> ByteArray,
    private val iterations: Int = pbkdf2DefaultIterations,
) {
    /** A new salted hash of [passcode]. Slow on purpose; call off the main thread. */
    fun hash(passcode: String): String {
        require(passcode.isNotEmpty()) { "passcode must not be empty" }
        val salt = randomBytes(SALT_BYTES)
        val derived = pbkdf2HmacSha256(passcode.encodeToByteArray(), salt, iterations, HASH_BYTES)
        return listOf(SCHEME, iterations.toString(), Base64.encode(salt), Base64.encode(derived)).joinToString("$")
    }

    /** True when [candidate] is the passcode [stored] was made from. False for anything malformed. */
    fun verify(candidate: String, stored: String): Boolean {
        val parsed = parse(stored)
        if (candidate.isEmpty() || parsed == null) return false
        val actual = pbkdf2HmacSha256(candidate.encodeToByteArray(), parsed.salt, parsed.iterations, parsed.hash.size)
        return constantTimeEquals(actual, parsed.hash)
    }

    private class Parsed(val iterations: Int, val salt: ByteArray, val hash: ByteArray)

    private fun parse(stored: String): Parsed? {
        val parts = stored.split('$')
        val rounds = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }
        val salt = parts.getOrNull(2)?.let { runCatching { Base64.decode(it) }.getOrNull() }
        val hash = parts.getOrNull(3)?.let { runCatching { Base64.decode(it) }.getOrNull() }
        val wellFormed = parts.size == 4 && parts[0] == SCHEME &&
            salt?.isNotEmpty() == true && hash?.isNotEmpty() == true
        return if (wellFormed && rounds != null) Parsed(rounds, salt, hash) else null
    }

    /** Format checks for stored values. */
    companion object {
        /** True when [value] is a hash this class produced, false for a passcode stored as typed. */
        fun isHash(value: String): Boolean = value.startsWith("$SCHEME$")
    }
}

/** Compares without returning early, so the time taken does not reveal where the bytes differ. */
internal fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
    if (a.size != b.size) return false
    var diff = 0
    for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
    return diff == 0
}
