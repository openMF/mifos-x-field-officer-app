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
 * Encrypts individual fields BEFORE they are stored in Settings (the Room DB is encrypted whole by
 * SQLCipher — KMPPT-107), with the key held by [SecureKeyProvider].
 *
 * **v2 envelope.** [encrypt] writes authenticated AES-256-GCM as `[ENVELOPE_V2][iv:12][ct||tag]`,
 * Base64 for the `String` overloads. iOS moved here from the old unauthenticated AES-CBC. An optional
 * [aad] binds the ciphertext to its context (the store passes the settings KEY): the same bytes under
 * a different key fail to decrypt, so a value moved to another slot is rejected, not silently read.
 *
 * **Fails closed.** Where [isSupported] is true, [encrypt] either returns ciphertext or throws — it
 * never returns its input. [decrypt] throws a typed [FieldDecryptException]; a caller must let that
 * fail the read rather than store/return plaintext — the defect this contract exists to prevent.
 */
expect class FieldEncryptor {
    /**
     * Whether this platform encrypts. False on web, where WebCrypto is async-only and cannot back
     * this synchronous API; there [encrypt] and [decrypt] throw, and callers store values unencrypted
     * without marking them as encrypted.
     */
    val isSupported: Boolean

    /** Encrypts [plaintext] to a Base64 v2 envelope, binding [aad] (UTF-8) as associated data. */
    fun encrypt(plaintext: String, aad: String = ""): String

    /** Decrypts a Base64 v2 envelope from [encrypt]. Throws [FieldDecryptException] on failure. */
    fun decrypt(ciphertext: String, aad: String = ""): String

    /** Encrypts raw [data] to a `[ENVELOPE_V2][iv:12][ct||tag]` envelope, binding [aad]. */
    fun encrypt(data: ByteArray, aad: ByteArray = EMPTY_AAD): ByteArray

    /** Decrypts bytes from [encrypt]. Throws [FieldDecryptException] on failure. */
    fun decrypt(data: ByteArray, aad: ByteArray = EMPTY_AAD): ByteArray

    /**
     * Reads a PRE-version `v1` Base64 value for one-time migration: AES-GCM (no version byte, no AAD)
     * on Android/desktop, the old AES-CBC on iOS. Routed here by the store's `kpt.enc.v1:` prefix; the
     * value is re-written as a v2 envelope on the next save. Throws [FieldDecryptException] on failure.
     */
    fun decryptLegacyV1(ciphertext: String): String
}
