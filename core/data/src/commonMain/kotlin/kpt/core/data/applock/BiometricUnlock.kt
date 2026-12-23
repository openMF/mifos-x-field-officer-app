/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.applock

import kpt.core.base.security.BiometricAuthenticator
import kpt.core.base.security.BiometricResult

/** The platform's biometric, which names the unlock button (appLock ui.yaml#unlock_button.label_by_platform). */
enum class BiometricMethod {
    /** Android: fingerprint or face through the system prompt. */
    FINGERPRINT,

    /** iOS. */
    FACE_ID,

    /** macOS. */
    TOUCH_ID,

    /** Windows. */
    WINDOWS_HELLO,

    /** The web's platform authenticator. */
    PASSKEY,
}

/** The end of one biometric prompt, as the app lock treats it. */
enum class BiometricOutcome {
    /** Recognised. */
    Success,

    /** Checked and refused (hardware lockout or too many tries in the sheet). */
    Rejected,

    /** Dismissed by the officer — never a failed attempt (FR-LOCK-07). */
    Cancelled,

    /** No biometric enrolled, or no prompt could show — never a failed attempt. */
    Unavailable,
}

/** The device biometric the app lock uses — the seam a test replaces. */
interface BiometricUnlock {
    /** What the platform calls it. */
    val method: BiometricMethod

    /** A biometric is enrolled and can be checked. */
    fun isAvailable(): Boolean

    /** Shows the system prompt with [reason]. */
    suspend fun authenticate(reason: String): BiometricOutcome

    /** Notes the enrolled biometrics when biometric unlock is turned on. */
    fun rememberEnrollment()

    /** A fingerprint or face was added since [rememberEnrollment]. */
    fun enrollmentChanged(): Boolean
}

/** [BiometricUnlock] over core-base/security's [BiometricAuthenticator]. */
class DeviceBiometricUnlock(private val authenticator: BiometricAuthenticator) : BiometricUnlock {
    override val method: BiometricMethod = platformBiometricMethod

    override fun isAvailable(): Boolean = authenticator.isAvailable()

    override suspend fun authenticate(reason: String): BiometricOutcome = when (authenticator.authenticate(reason)) {
        BiometricResult.Success -> BiometricOutcome.Success
        is BiometricResult.Failure -> BiometricOutcome.Rejected
        BiometricResult.Cancelled -> BiometricOutcome.Cancelled
        BiometricResult.Unavailable -> BiometricOutcome.Unavailable
    }

    override fun rememberEnrollment() = authenticator.rememberEnrollment()

    override fun enrollmentChanged(): Boolean = authenticator.enrollmentChanged()
}

/**
 * Android names its prompt fingerprint; elsewhere the only biometric that reaches the lock today is Apple's (desktop
 * and web report no biometric, so their button never shows).
 */
internal expect val platformBiometricMethod: BiometricMethod
