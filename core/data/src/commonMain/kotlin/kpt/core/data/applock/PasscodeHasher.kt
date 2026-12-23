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

import kpt.core.model.applock.PasscodeRecord
import okio.ByteString
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString

/**
 * Turns a passcode into a [PasscodeRecord]: a random salt and [iterations] rounds of HMAC-SHA256 keyed by it
 * (MIFOSAC-718). A 4-digit passcode has only 10,000 values, so no hash makes it secret on its own — the record also
 * lives in the encrypted store and the lock signs out after 5 wrong tries. The salt and the rounds stop a copied
 * record being looked up in a precomputed table.
 *
 * @param randomBytes the platform's secure random (core-base/crypto `SecureRandom`, bound per platform in Koin)
 */
class PasscodeHasher(
    private val randomBytes: (Int) -> ByteArray,
    private val iterations: Int = DEFAULT_ITERATIONS,
) {

    /** A new record for [digits] with a fresh salt. */
    fun hash(digits: String): PasscodeRecord {
        val salt = randomBytes(SALT_BYTES).toByteString()
        return PasscodeRecord(hash = derive(digits, salt).hex(), salt = salt.hex())
    }

    /** Whether [digits] produce [record]'s hash. Compares every byte, so timing says nothing about the match. */
    fun matches(digits: String, record: PasscodeRecord): Boolean {
        val expected = record.hash.decodeHex()
        val actual = derive(digits, record.salt.decodeHex())
        var difference = expected.size xor actual.size
        for (i in 0 until minOf(expected.size, actual.size)) {
            difference = difference or (expected[i].toInt() xor actual[i].toInt())
        }
        return difference == 0
    }

    private fun derive(digits: String, salt: ByteString): ByteString {
        var block = digits.encodeUtf8().hmacSha256(salt)
        repeat(iterations - 1) { block = block.hmacSha256(salt) }
        return block
    }

    private companion object {
        const val SALT_BYTES = 16
        const val DEFAULT_ITERATIONS = 20_000
    }
}
