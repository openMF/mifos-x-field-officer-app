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
 * Platform-agnostic biometric authentication interface.
 *
 * Platform actuals wrap:
 * - Android: BiometricPrompt
 * - iOS: LAContext (LocalAuthentication)
 * - Desktop/JS: Returns [BiometricResult.Unavailable]
 *
 * It is also the platform's [BiometricKeyBinding]: the biometric-bound key [SecureVault] seals its data key with.
 */
expect class BiometricAuthenticator() : BiometricKeyBinding {

    /** Check if biometric hardware is available and enrolled. */
    fun isAvailable(): Boolean

    /**
     * Prompt the user for biometric authentication.
     * Returns the result synchronously on the calling coroutine.
     */
    suspend fun authenticate(reason: String): BiometricResult

    /**
     * Notes the biometrics enrolled on the device right now, after a successful [authenticate] that turned biometric
     * unlock on. [enrollmentChanged] compares against this.
     */
    fun rememberEnrollment()

    /**
     * Whether a fingerprint or face was added or removed since [rememberEnrollment] — someone else's finger may now
     * unlock the app, so the caller asks for its own credential first. False where the platform cannot tell.
     */
    fun enrollmentChanged(): Boolean

    /** Whether a biometric strong enough to bind a key is enrolled now. */
    override fun canBindKey(): Boolean

    /** Seals [secret] with the biometric-bound key; see [BiometricKeyBinding.seal]. */
    override suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult

    /** Prompts and returns the sealed secret; see [BiometricKeyBinding.open]. */
    override suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult

    /** Deletes the biometric-bound key; see [BiometricKeyBinding.forget]. */
    override fun forget()
}

/**
 * The outcome of one biometric prompt.
 *
 * [Cancelled] and [Unavailable] are deliberately distinct from [Failure]: the user dismissing the
 * sheet and the device having no enrolled biometric are not authentication failures, and treating
 * them as such would count them toward a lockout the user cannot clear.
 */
sealed class BiometricResult {
    /** The user authenticated. */
    data object Success : BiometricResult()

    /**
     * Authentication was attempted and rejected; [message] explains why. Counts toward lockout.
     *
     * @property message why authentication failed. Deliberately coarse — a precise reason would reveal which factor
     *   is enrolled.
     */
    data class Failure(val message: String) : BiometricResult()

    /** The user dismissed the prompt. NOT a failure — it must not count toward lockout. */
    data object Cancelled : BiometricResult()

    /** No biometric is enrolled or the hardware is absent. A capability fact, not an attempt. */
    data object Unavailable : BiometricResult()
}
