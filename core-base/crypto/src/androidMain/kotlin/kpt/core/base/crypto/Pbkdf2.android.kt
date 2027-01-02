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

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** JVM — PBKDF2 over the platform's HMAC-SHA256 (`javax.crypto.Mac`), keyed once with the password. */
actual fun pbkdf2HmacSha256(password: ByteArray, salt: ByteArray, iterations: Int, keyLengthBytes: Int): ByteArray {
    require(password.isNotEmpty()) { "password must not be empty" }
    val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(password, "HmacSHA256")) }
    return pbkdf2({ mac.doFinal(it) }, salt, iterations, keyLengthBytes)
}

/** OWASP's PBKDF2-HMAC-SHA256 recommendation. */
actual val pbkdf2DefaultIterations: Int = 600_000
