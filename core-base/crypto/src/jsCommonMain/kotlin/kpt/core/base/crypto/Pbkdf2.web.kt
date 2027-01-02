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

/** Web — pure Kotlin, because WebCrypto's PBKDF2 is async and this API is synchronous. */
actual fun pbkdf2HmacSha256(password: ByteArray, salt: ByteArray, iterations: Int, keyLengthBytes: Int): ByteArray {
    require(password.isNotEmpty()) { "password must not be empty" }
    return pbkdf2(KotlinSha256.hmac(password), salt, iterations, keyLengthBytes)
}

/** Fewer than native: pure-Kotlin hashing is several times slower, and the user waits on it. */
actual val pbkdf2DefaultIterations: Int = 100_000
