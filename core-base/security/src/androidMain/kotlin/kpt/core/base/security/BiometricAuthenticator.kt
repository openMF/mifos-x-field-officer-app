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
import kotlin.coroutines.resume

/**
 * Android: the system BiometricPrompt — fingerprint or face, whichever the officer enrolled.
 *
 * The prompt needs the foreground `FragmentActivity`; [ForegroundActivity] tracks it from the Application (registered
 * by `platformSecurityModule`), so this class keeps the no-argument constructor every platform shares. With no
 * activity on screen the prompt cannot show and the result is [BiometricResult.Unavailable].
 *
 * [enrollmentChanged] uses a Keystore key created with `setInvalidatedByBiometricEnrollment(true)`: Android
 * permanently invalidates it when a fingerprint or face is added, which is the only way an app can learn of it.
 */
actual class BiometricAuthenticator actual constructor() {

    /** A fingerprint or face is enrolled and the hardware can check it. */
    actual fun isAvailable(): Boolean {
        val context = ForegroundActivity.application ?: return false
        return BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Prompts via AndroidX BiometricPrompt. A non-matching finger is retried inside the sheet; only the sheet's end
     * reaches here: success, the officer dismissing it ([BiometricResult.Cancelled]) or a hardware lockout.
     *
     * @param reason shown in the system sheet — the OS renders it, so it must read as user-facing copy rather than a
     * log line.
     */
    actual suspend fun authenticate(reason: String): BiometricResult {
        val activity = ForegroundActivity.current
        if (activity == null || !isAvailable()) return BiometricResult.Unavailable
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (continuation.isActive) continuation.resume(BiometricResult.Success)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (continuation.isActive) continuation.resume(errorResult(errorCode, errString))
                    }
                }
                val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
                prompt.authenticate(
                    BiometricPrompt.PromptInfo.Builder()
                        .setTitle(reason)
                        // The system's own localised "Cancel": the officer falls back to the passcode.
                        .setNegativeButtonText(activity.getString(android.R.string.cancel))
                        .setAllowedAuthenticators(BIOMETRIC_WEAK)
                        .build(),
                )
                continuation.invokeOnCancellation { prompt.cancelAuthentication() }
            }
        }
    }

    /** Creates the enrollment-bound Keystore key (replacing any earlier one). */
    actual fun rememberEnrollment() {
        val context = ForegroundActivity.application ?: return
        // A strong biometric is what Keystore can bind a key to; face-only (weak) devices cannot tell.
        if (BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG) != BiometricManager.BIOMETRIC_SUCCESS) {
            return
        }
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
        }
    }

    /** True when Android invalidated the enrollment key — a biometric was added since [rememberEnrollment]. */
    actual fun enrollmentChanged(): Boolean = runCatching {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        val key = keyStore.getKey(ENROLLMENT_KEY, null) ?: return false
        Cipher.getInstance("AES/CBC/PKCS7Padding").init(Cipher.ENCRYPT_MODE, key)
        false
    }.getOrElse { it is KeyPermanentlyInvalidatedException }

    private fun errorResult(errorCode: Int, message: CharSequence): BiometricResult = when (errorCode) {
        BiometricPrompt.ERROR_USER_CANCELED,
        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
        BiometricPrompt.ERROR_CANCELED,
        -> BiometricResult.Cancelled
        BiometricPrompt.ERROR_NO_BIOMETRICS,
        BiometricPrompt.ERROR_HW_NOT_PRESENT,
        BiometricPrompt.ERROR_HW_UNAVAILABLE,
        -> BiometricResult.Unavailable
        else -> BiometricResult.Failure(message.toString())
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ENROLLMENT_KEY = "kpt.biometric.enrollment"
    }
}
