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

/**
 * Seals a secret with a key the OS releases only after a biometric match, and invalidates when the
 * enrolled biometrics change.
 *
 * A biometric prompt that only returns "success" proves nothing to the app's storage: anything able to
 * skip the prompt skips the check. Here the match is what makes the key usable, so without it there is
 * nothing to decrypt.
 *
 * - Android: an AES-GCM Keystore key with `setUserAuthenticationRequired` and
 *   `setInvalidatedByBiometricEnrollment`, used through `BiometricPrompt.CryptoObject`.
 * - iOS: a Keychain item with `biometryCurrentSet` access control; the OS shows Face ID / Touch ID
 *   when it is read.
 * - Desktop, web: unavailable.
 */
interface BiometricKeyBinding {
    /** Whether a biometric strong enough to bind a key is enrolled now. */
    fun canBindKey(): Boolean

    /**
     * Seals [secret] with the biometric-bound key, creating the key (and replacing any earlier one).
     * [secret] is zeroed. Android prompts to do this; iOS does not.
     */
    suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult

    /** Prompts for a biometric and returns the secret [sealed] holds. */
    suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult

    /** Deletes the biometric-bound key. Whatever it sealed can no longer be opened. */
    fun forget()
}

/** The outcome of [BiometricKeyBinding.seal]. */
sealed interface BiometricSealResult {
    /**
     * Sealed. Store [sealed] and hand it back to [BiometricKeyBinding.open].
     *
     * @property sealed opaque; on Android the ciphertext, on iOS a marker (the Keychain holds the secret).
     */
    class Sealed(val sealed: ByteArray) : BiometricSealResult

    /** The user dismissed the prompt. */
    data object Cancelled : BiometricSealResult

    /** No biometric strong enough to bind a key is enrolled. */
    data object Unavailable : BiometricSealResult

    /**
     * Sealing failed.
     *
     * @property message the platform's reason, for logs.
     */
    data class Failure(val message: String) : BiometricSealResult
}

/** The outcome of [BiometricKeyBinding.open]. */
sealed interface BiometricOpenResult {
    /**
     * The biometric matched.
     *
     * @property secret the sealed secret; the caller zeroes it when done.
     */
    class Opened(val secret: ByteArray) : BiometricOpenResult

    /** The enrolled biometrics changed and the OS destroyed the key; the secret is gone. */
    data object Invalidated : BiometricOpenResult

    /** The user dismissed the prompt. */
    data object Cancelled : BiometricOpenResult

    /** No usable biometric on this device. */
    data object Unavailable : BiometricOpenResult

    /**
     * The prompt ended in an error, e.g. too many non-matching attempts.
     *
     * @property message the platform's reason, for logs.
     */
    data class Failure(val message: String) : BiometricOpenResult
}
