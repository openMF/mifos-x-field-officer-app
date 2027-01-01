/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.crypto

/**
 * Web — **not supported.** WebCrypto is async-only and cannot back this synchronous API.
 *
 * This used to return its input unchanged from `encrypt`, so callers prefixed plain values with an
 * "encrypted" marker and believed them protected (KMPPT-102). Now [isSupported] is false and both
 * directions throw: a caller that checks [isSupported] stores the value openly and honestly, and one
 * that does not fails loudly instead of writing fake ciphertext.
 *
 * Real web encryption is [WebSecureCrypto] (async AES-GCM, non-extractable key in IndexedDB).
 */
actual class FieldEncryptor {

    /** Web cannot encrypt synchronously. */
    actual val isSupported: Boolean = false

    /** Always throws on web. Check [isSupported] first. */
    actual fun encrypt(plaintext: String, aad: String): String = unsupported()

    /** Always throws on web. Check [isSupported] first. */
    actual fun decrypt(ciphertext: String, aad: String): String = unsupported()

    /** Always throws on web. Check [isSupported] first. */
    actual fun encrypt(data: ByteArray, aad: ByteArray): ByteArray = unsupported()

    /** Always throws on web. Check [isSupported] first. */
    actual fun decrypt(data: ByteArray, aad: ByteArray): ByteArray = unsupported()

    /** Always throws on web. Check [isSupported] first. */
    actual fun decryptLegacyV1(ciphertext: String): String = unsupported()

    private fun unsupported(): Nothing = throw UnsupportedOperationException(
        "FieldEncryptor is not available on web; use WebSecureCrypto, or store the value unencrypted " +
            "after checking isSupported",
    )
}
