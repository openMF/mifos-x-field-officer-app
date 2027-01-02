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

import android.util.Base64
import java.security.Key
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

private const val AES_GCM = "AES/GCM/NoPadding"
private const val GCM_TAG_LENGTH = 128

/**
 * Android — AES-256-GCM with the Keystore key handle. The cipher is initialised with the handle
 * itself; the key's bytes never enter app memory (they cannot: the key is non-exportable). The
 * Keystore chooses the 12-byte IV; the v2 envelope stores it after the version byte (KMPPT-107).
 */
actual class FieldEncryptor(private val keyProvider: SecureKeyProvider) {

    /** Android always encrypts. */
    actual val isSupported: Boolean = true

    /** Encrypts [plaintext] to a Base64 v2 envelope, binding [aad] (UTF-8) as associated data. */
    actual fun encrypt(plaintext: String, aad: String): String =
        Base64.encodeToString(encrypt(plaintext.encodeToByteArray(), aad.encodeToByteArray()), Base64.NO_WRAP)

    /** Decrypts a Base64 v2 envelope from [encrypt]. */
    actual fun decrypt(ciphertext: String, aad: String): String =
        decrypt(decodeBase64(ciphertext), aad.encodeToByteArray()).decodeToString()

    /** Encrypts [data] to `[ENVELOPE_V2][iv:12][ct||tag]` under the Keystore key, binding [aad]. */
    actual fun encrypt(data: ByteArray, aad: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider.getOrCreateKey())
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return byteArrayOf(ENVELOPE_V2) + cipher.iv + cipher.doFinal(data)
    }

    /** Decrypts a v2 envelope; the GCM tag check also rejects a wrong [aad]. */
    actual fun decrypt(data: ByteArray, aad: ByteArray): ByteArray {
        if (data.isEmpty() || data[0] != ENVELOPE_V2 || data.size <= 1 + GCM_IV_LENGTH) {
            throw FieldDecryptException(DecryptFailure.BAD_FORMAT)
        }
        val key = keyProvider.existingKey() ?: throw FieldDecryptException(DecryptFailure.KEY_MISSING)
        return gcmDecrypt(key, data, ivOffset = 1, aad = aad)
    }

    /** Reads a pre-version v1 value — AES-GCM, no version byte, no AAD, IV at offset 0. */
    actual fun decryptLegacyV1(ciphertext: String): String {
        val data = decodeBase64(ciphertext)
        if (data.size <= GCM_IV_LENGTH) throw FieldDecryptException(DecryptFailure.BAD_FORMAT)
        val key = keyProvider.existingKey() ?: throw FieldDecryptException(DecryptFailure.KEY_MISSING)
        return gcmDecrypt(key, data, ivOffset = 0, aad = EMPTY_AAD).decodeToString()
    }

    /** One GCM decrypt from [ivOffset]; a tag mismatch (tamper or wrong AAD) is the only thrown reason. */
    private fun gcmDecrypt(key: Key, data: ByteArray, ivOffset: Int, aad: ByteArray): ByteArray =
        try {
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, data, ivOffset, GCM_IV_LENGTH))
            if (aad.isNotEmpty()) cipher.updateAAD(aad)
            cipher.doFinal(data, ivOffset + GCM_IV_LENGTH, data.size - ivOffset - GCM_IV_LENGTH)
        } catch (e: AEADBadTagException) {
            throw FieldDecryptException(DecryptFailure.TAMPERED_OR_WRONG_CONTEXT, e)
        }

    private fun decodeBase64(s: String): ByteArray =
        try {
            Base64.decode(s, Base64.NO_WRAP)
        } catch (e: IllegalArgumentException) {
            throw FieldDecryptException(DecryptFailure.BAD_FORMAT, e)
        }
}
