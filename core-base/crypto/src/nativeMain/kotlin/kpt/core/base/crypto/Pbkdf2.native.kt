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

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CCKeyDerivationPBKDF
import platform.CoreCrypto.kCCPBKDF2
import platform.CoreCrypto.kCCPRFHmacAlgSHA256
import platform.CoreCrypto.kCCSuccess

/** Apple — CommonCrypto's `CCKeyDerivationPBKDF`. */
@OptIn(ExperimentalForeignApi::class)
actual fun pbkdf2HmacSha256(password: ByteArray, salt: ByteArray, iterations: Int, keyLengthBytes: Int): ByteArray {
    require(password.isNotEmpty()) { "password must not be empty" }
    require(salt.isNotEmpty()) { "salt must not be empty" }
    val out = UByteArray(keyLengthBytes)
    val saltBytes = salt.asUByteArray()
    val status = saltBytes.usePinned { s ->
        out.usePinned { o ->
            CCKeyDerivationPBKDF(
                kCCPBKDF2,
                password.decodeToString(),
                password.size.toULong(),
                s.addressOf(0),
                saltBytes.size.toULong(),
                kCCPRFHmacAlgSHA256,
                iterations.toUInt(),
                o.addressOf(0),
                keyLengthBytes.toULong(),
            )
        }
    }
    check(status == kCCSuccess) { "CCKeyDerivationPBKDF failed: $status" }
    return out.asByteArray()
}

/** OWASP's PBKDF2-HMAC-SHA256 recommendation. */
actual val pbkdf2DefaultIterations: Int = 600_000
