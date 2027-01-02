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

import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.algorithms.AES
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.runBlocking
import platform.CoreCrypto.CCCrypt
import platform.CoreCrypto.CCCryptorStatus
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCDecrypt
import platform.CoreCrypto.kCCOptionPKCS7Padding
import platform.CoreCrypto.kCCSuccess
import platform.Foundation.NSData
import platform.Foundation.base64EncodedStringWithOptions
import platform.Foundation.create
import platform.posix.memcpy
import platform.posix.size_tVar

/** The old AES-CBC IV length — used only by [FieldEncryptor.decryptLegacyV1]. */
private const val CBC_IV_LENGTH = 16

/** AES-GCM tag length, in bytes (CryptoKit uses the 128-bit tag). */
private const val GCM_TAG_LENGTH = 16

/**
 * Apple — AES-256-GCM via **CryptoKit** (cryptography-kotlin), keyed from the Keychain (KMPPT-107).
 * The default `platform.CoreCrypto` binding exposes no GCM symbols, so GCM runs through Apple's
 * vetted CryptoKit; [encrypt] writes `[ENVELOPE_V2]` + CryptoKit's own `[iv:12][ct][tag:16]` (the same
 * layout the android/desktop actuals produce), binding [aad], and the tag check rejects a tamper or a
 * wrong [aad]. [decryptLegacyV1] keeps the old CommonCrypto AES-CBC read for one-time migration.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual class FieldEncryptor(private val keyProvider: SecureKeyProvider) {

    /** Apple always encrypts. */
    actual val isSupported: Boolean = true

    /** Encrypts [plaintext] to a Base64 v2 envelope, binding [aad] (UTF-8) as associated data. */
    actual fun encrypt(plaintext: String, aad: String): String =
        base64(encrypt(plaintext.encodeToByteArray(), aad.encodeToByteArray()))

    /** Decrypts a Base64 v2 envelope from [encrypt]. */
    actual fun decrypt(ciphertext: String, aad: String): String =
        decrypt(decodeBase64(ciphertext), aad.encodeToByteArray()).decodeToString()

    /** Encrypts [data] to `[ENVELOPE_V2][iv:12][ct][tag:16]` via CryptoKit, binding [aad]. */
    actual fun encrypt(data: ByteArray, aad: ByteArray): ByteArray =
        byteArrayOf(ENVELOPE_V2) + runBlocking {
            cipher(keyProvider.getOrCreateKeyBytes()).encrypt(plaintext = data, associatedData = aad.ifEmptyToNull())
        }

    /** Decrypts a v2 envelope; CryptoKit's tag check rejects a tamper or a wrong [aad]. */
    actual fun decrypt(data: ByteArray, aad: ByteArray): ByteArray {
        val minSize = 1 + GCM_IV_LENGTH + GCM_TAG_LENGTH
        if (data.isEmpty() || data[0] != ENVELOPE_V2 || data.size < minSize) {
            throw FieldDecryptException(DecryptFailure.BAD_FORMAT)
        }
        val key = keyProvider.existingKeyBytes() ?: throw FieldDecryptException(DecryptFailure.KEY_MISSING)
        return gcmDecrypt(key, data.copyOfRange(1, data.size), aad)
    }

    /** Reads a pre-version v1 value — the old AES-CBC (16-byte IV, no version byte, no AAD). */
    actual fun decryptLegacyV1(ciphertext: String): String {
        val data = decodeBase64(ciphertext)
        if (data.size <= CBC_IV_LENGTH) throw FieldDecryptException(DecryptFailure.BAD_FORMAT)
        val key = keyProvider.existingKeyBytes() ?: throw FieldDecryptException(DecryptFailure.KEY_MISSING)
        val iv = data.copyOfRange(0, CBC_IV_LENGTH)
        val body = data.copyOfRange(CBC_IV_LENGTH, data.size)
        return ccCbcDecrypt(key, iv, body).decodeToString()
    }

    /** One CryptoKit GCM decrypt; any failure (tamper or wrong AAD) is the only thrown reason. */
    @Suppress("TooGenericExceptionCaught")
    private fun gcmDecrypt(keyBytes: ByteArray, body: ByteArray, aad: ByteArray): ByteArray =
        try {
            runBlocking { cipher(keyBytes).decrypt(ciphertext = body, associatedData = aad.ifEmptyToNull()) }
        } catch (e: Exception) {
            throw FieldDecryptException(DecryptFailure.TAMPERED_OR_WRONG_CONTEXT, e)
        }

    private fun cipher(keyBytes: ByteArray) =
        CryptographyProvider.Default.get(AES.GCM)
            .keyDecoder()
            .decodeFromByteArrayBlocking(AES.Key.Format.RAW, keyBytes)
            .cipher()

    private fun ByteArray.ifEmptyToNull(): ByteArray? = if (isEmpty()) null else this

    /** Legacy AES-CBC decrypt (PKCS7), kept only to read pre-v2 values during migration. */
    private fun ccCbcDecrypt(key: ByteArray, iv: ByteArray, body: ByteArray): ByteArray = memScoped {
        val outLength = alloc<size_tVar>()
        val bufferSize = body.size + CBC_IV_LENGTH
        val outBuffer = ByteArray(bufferSize)
        val status: CCCryptorStatus = key.usePinned { keyPin ->
            iv.usePinned { ivPin ->
                body.usePinned { dataPin ->
                    outBuffer.usePinned { outPin ->
                        CCCrypt(
                            op = kCCDecrypt,
                            alg = kCCAlgorithmAES,
                            options = kCCOptionPKCS7Padding,
                            key = keyPin.addressOf(0),
                            keyLength = key.size.toULong(),
                            iv = ivPin.addressOf(0),
                            dataIn = dataPin.addressOf(0),
                            dataInLength = body.size.toULong(),
                            dataOut = outPin.addressOf(0),
                            dataOutAvailable = bufferSize.toULong(),
                            dataOutMoved = outLength.ptr,
                        )
                    }
                }
            }
        }
        if (status != kCCSuccess) throw FieldDecryptException(DecryptFailure.TAMPERED_OR_WRONG_CONTEXT)
        outBuffer.copyOfRange(0, outLength.value.toInt())
    }

    private fun base64(bytes: ByteArray): String {
        val nsData = bytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
        return nsData.base64EncodedStringWithOptions(0u)
    }

    private fun decodeBase64(s: String): ByteArray {
        val nsData = NSData.create(base64EncodedString = s, options = 0u)
            ?: throw FieldDecryptException(DecryptFailure.BAD_FORMAT)
        val bytes = ByteArray(nsData.length.toInt())
        if (bytes.isNotEmpty()) {
            bytes.usePinned { pinned -> memcpy(pinned.addressOf(0), nsData.bytes, nsData.length) }
        }
        return bytes
    }
}
