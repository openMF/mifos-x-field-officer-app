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

import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.security.Security
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val AES_GCM = "AES/GCM/NoPadding"
private const val AES = "AES"
private const val GCM_TAG_LENGTH = 128
private const val BC = BouncyCastleProvider.PROVIDER_NAME

/** Desktop (JVM) — AES-256-GCM via `javax.crypto` with BouncyCastle, keyed from the local key file. */
actual class FieldEncryptor(private val keyProvider: SecureKeyProvider) {

    init {
        if (Security.getProvider(BC) == null) Security.addProvider(BouncyCastleProvider())
    }

    /** Desktop always encrypts. */
    actual val isSupported: Boolean = true

    /** Encrypts [plaintext] to a Base64 v2 envelope, binding [aad] (UTF-8) as associated data. */
    actual fun encrypt(plaintext: String, aad: String): String =
        Base64.getEncoder().encodeToString(encrypt(plaintext.encodeToByteArray(), aad.encodeToByteArray()))

    /** Decrypts a Base64 v2 envelope from [encrypt]. */
    actual fun decrypt(ciphertext: String, aad: String): String =
        decrypt(decodeBase64(ciphertext), aad.encodeToByteArray()).decodeToString()

    /** Encrypts [data] to `[ENVELOPE_V2][iv:12][ct||tag]`, binding [aad]. BC chooses the 12-byte IV. */
    actual fun encrypt(data: ByteArray, aad: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM, BC)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyProvider.getOrCreateKeyBytes(), AES))
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return byteArrayOf(ENVELOPE_V2) + cipher.iv + cipher.doFinal(data)
    }

    /** Decrypts a v2 envelope; the GCM tag check also rejects a wrong [aad]. */
    actual fun decrypt(data: ByteArray, aad: ByteArray): ByteArray {
        if (data.isEmpty() || data[0] != ENVELOPE_V2 || data.size <= 1 + GCM_IV_LENGTH) {
            throw FieldDecryptException(DecryptFailure.BAD_FORMAT)
        }
        val key = keyProvider.existingKeyBytes() ?: throw FieldDecryptException(DecryptFailure.KEY_MISSING)
        return gcmDecrypt(key, data, ivOffset = 1, aad = aad)
    }

    /** Reads a pre-version v1 value — AES-GCM, no version byte, no AAD, IV at offset 0. */
    actual fun decryptLegacyV1(ciphertext: String): String {
        val data = decodeBase64(ciphertext)
        if (data.size <= GCM_IV_LENGTH) throw FieldDecryptException(DecryptFailure.BAD_FORMAT)
        val key = keyProvider.existingKeyBytes() ?: throw FieldDecryptException(DecryptFailure.KEY_MISSING)
        return gcmDecrypt(key, data, ivOffset = 0, aad = EMPTY_AAD).decodeToString()
    }

    /** One GCM decrypt from [ivOffset]; a tag mismatch (tamper or wrong AAD) is the only thrown reason. */
    private fun gcmDecrypt(key: ByteArray, data: ByteArray, ivOffset: Int, aad: ByteArray): ByteArray =
        try {
            val iv = data.copyOfRange(ivOffset, ivOffset + GCM_IV_LENGTH)
            val cipher = Cipher.getInstance(AES_GCM, BC)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, AES), GCMParameterSpec(GCM_TAG_LENGTH, iv))
            if (aad.isNotEmpty()) cipher.updateAAD(aad)
            cipher.doFinal(data, ivOffset + GCM_IV_LENGTH, data.size - ivOffset - GCM_IV_LENGTH)
        } catch (e: AEADBadTagException) {
            throw FieldDecryptException(DecryptFailure.TAMPERED_OR_WRONG_CONTEXT, e)
        }

    private fun decodeBase64(s: String): ByteArray =
        try {
            Base64.getDecoder().decode(s)
        } catch (e: IllegalArgumentException) {
            throw FieldDecryptException(DecryptFailure.BAD_FORMAT, e)
        }
}
