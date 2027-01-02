/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.coroutines.resume

/**
 * Android: the system BiometricPrompt — fingerprint or face, whichever the user enrolled.
 *
 * The prompt needs the foreground `FragmentActivity`; [ForegroundActivity] tracks it from the Application (registered
 * by `platformSecurityModule`), so this class keeps the no-argument constructor every platform shares. With no
 * activity on screen the prompt cannot show and the result is [BiometricResult.Unavailable].
 *
 * [enrollmentChanged] uses a Keystore key created with `setInvalidatedByBiometricEnrollment(true)`: Android
 * permanently invalidates it when a fingerprint or face is added, which is the only way an app can learn of it.
 *
 * As a [BiometricKeyBinding] it seals with a second Keystore key that needs a strong biometric for EVERY use
 * (`BiometricPrompt.CryptoObject`) and is invalidated by an enrollment change, so the sealed secret can only be
 * read straight after a match, by the fingers and faces enrolled when it was sealed.
 */
actual class BiometricAuthenticator actual constructor() : BiometricKeyBinding {

    /** A fingerprint or face is enrolled and the hardware can check it. */
    actual fun isAvailable(): Boolean {
        val context = ForegroundActivity.application ?: return false
        return BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Prompts via AndroidX BiometricPrompt. A non-matching finger is retried inside the sheet; only the sheet's end
     * reaches here: success, the user dismissing it ([BiometricResult.Cancelled]) or a hardware lockout.
     *
     * @param reason shown in the system sheet — the OS renders it, so it must read as user-facing copy rather than a
     * log line.
     */
    actual suspend fun authenticate(reason: String): BiometricResult {
        if (!isAvailable()) return BiometricResult.Unavailable
        return when (val outcome = prompt(reason, BIOMETRIC_WEAK, crypto = null)) {
            is Prompted.Success -> BiometricResult.Success
            Prompted.Cancelled -> BiometricResult.Cancelled
            Prompted.Unavailable -> BiometricResult.Unavailable
            is Prompted.Error -> BiometricResult.Failure(outcome.message)
        }
    }

    /** Creates the enrollment-bound Keystore key (replacing any earlier one). */
    actual fun rememberEnrollment() {
        if (!canBindKey()) return
        runCatching {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
            generator.init(
                KeyGenParameterSpec.Builder(ENROLLMENT_KEY, KeyProperties.PURPOSE_ENCRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
                    .setUserAuthenticationRequired(true)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build(),
            )
            generator.generateKey()
        }.onFailure { } // key generation is best-effort; a Keystore failure just means no enrollment anchor
    }

    /** True when Android invalidated the enrollment key — a biometric was added since [rememberEnrollment]. */
    actual fun enrollmentChanged(): Boolean = runCatching {
        val key = keyStore().getKey(ENROLLMENT_KEY, null) ?: return false
        Cipher.getInstance("AES/CBC/PKCS7Padding").init(Cipher.ENCRYPT_MODE, key)
        false
    }.getOrElse { it is KeyPermanentlyInvalidatedException }

    /** A strong (class 3) biometric is enrolled — the only kind Keystore can bind a key to. */
    actual override fun canBindKey(): Boolean {
        val context = ForegroundActivity.application ?: return false
        return BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /** Creates a fresh biometric-bound key and encrypts [secret] with it after a match. Returns `iv || ciphertext`. */
    actual override suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult = try {
        if (!canBindKey()) {
            BiometricSealResult.Unavailable
        } else {
            val cipher = Cipher.getInstance(AES_GCM).apply { init(Cipher.ENCRYPT_MODE, createVaultKey()) }
            when (val outcome = prompt(reason, BIOMETRIC_STRONG, BiometricPrompt.CryptoObject(cipher))) {
                is Prompted.Success -> {
                    val authorised = outcome.cipher ?: cipher
                    BiometricSealResult.Sealed(authorised.iv + authorised.doFinal(secret))
                }
                Prompted.Cancelled -> BiometricSealResult.Cancelled
                Prompted.Unavailable -> BiometricSealResult.Unavailable
                is Prompted.Error -> BiometricSealResult.Failure(outcome.message)
            }
        }
    } catch (e: java.security.GeneralSecurityException) {
        BiometricSealResult.Failure(e.message ?: e::class.simpleName.orEmpty())
    } finally {
        secret.fill(0)
    }

    /**
     * Decrypts [sealed] after a match. A key Android invalidated (biometrics added or removed) fails at
     * `Cipher.init`, before any prompt: the key is deleted and the result is [BiometricOpenResult.Invalidated].
     */
    actual override suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult {
        val cipher = decryptCipher(sealed) ?: return BiometricOpenResult.Invalidated
        return when (val outcome = prompt(reason, BIOMETRIC_STRONG, BiometricPrompt.CryptoObject(cipher))) {
            is Prompted.Success -> runCatching {
                (outcome.cipher ?: cipher).doFinal(sealed, GCM_IV_BYTES, sealed.size - GCM_IV_BYTES)
            }.fold(
                onSuccess = { BiometricOpenResult.Opened(it) },
                onFailure = { BiometricOpenResult.Failure(it.message ?: "decrypt failed") },
            )
            Prompted.Cancelled -> BiometricOpenResult.Cancelled
            Prompted.Unavailable -> BiometricOpenResult.Unavailable
            is Prompted.Error -> BiometricOpenResult.Failure(outcome.message)
        }
    }

    /** Deletes the biometric-bound vault key. */
    actual override fun forget() {
        val store = keyStore()
        if (store.containsAlias(VAULT_KEY)) store.deleteEntry(VAULT_KEY)
    }

    /** A cipher ready to decrypt [sealed] once authorised, or null when the key is gone or Android invalidated it. */
    private fun decryptCipher(sealed: ByteArray): Cipher? {
        val key = keyStore().getKey(VAULT_KEY, null) as? SecretKey
        if (sealed.size <= GCM_IV_BYTES || key == null) return null
        return try {
            Cipher.getInstance(AES_GCM).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, sealed, 0, GCM_IV_BYTES))
            }
        } catch (e: KeyPermanentlyInvalidatedException) {
            forget()
            null
        }
    }

    private fun createVaultKey(): SecretKey {
        forget()
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val builder = KeyGenParameterSpec.Builder(VAULT_KEY, purposes)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_BITS)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        // Every use needs its own match: no window in which the key works without one.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
            .apply { init(builder.build()) }
            .generateKey()
    }

    /** Shows the system sheet and waits for its end. With [crypto], success carries the authorised cipher. */
    private suspend fun prompt(reason: String, authenticators: Int, crypto: BiometricPrompt.CryptoObject?): Prompted {
        val activity = ForegroundActivity.current ?: return Prompted.Unavailable
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (continuation.isActive) continuation.resume(Prompted.Success(result.cryptoObject?.cipher))
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (continuation.isActive) continuation.resume(errorResult(errorCode, errString))
                    }
                }
                val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(reason)
                    // The system's own localised "Cancel": the user falls back to the passcode.
                    .setNegativeButtonText(activity.getString(android.R.string.cancel))
                    .setAllowedAuthenticators(authenticators)
                    .build()
                if (crypto == null) prompt.authenticate(info) else prompt.authenticate(info, crypto)
                continuation.invokeOnCancellation { prompt.cancelAuthentication() }
            }
        }
    }

    private fun errorResult(errorCode: Int, message: CharSequence): Prompted = when (errorCode) {
        BiometricPrompt.ERROR_USER_CANCELED,
        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
        BiometricPrompt.ERROR_CANCELED,
        -> Prompted.Cancelled

        BiometricPrompt.ERROR_NO_BIOMETRICS,
        BiometricPrompt.ERROR_HW_NOT_PRESENT,
        BiometricPrompt.ERROR_HW_UNAVAILABLE,
        -> Prompted.Unavailable

        else -> Prompted.Error(message.toString())
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    /** How a prompt ended. */
    private sealed interface Prompted {
        class Success(val cipher: Cipher?) : Prompted
        data object Cancelled : Prompted
        data object Unavailable : Prompted
        class Error(val message: String) : Prompted
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ENROLLMENT_KEY = "kpt.biometric.enrollment"
        const val VAULT_KEY = "kpt.vault.biometric.v1"
        const val AES_GCM = "AES/GCM/NoPadding"
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
        const val KEY_BITS = 256
    }
}
