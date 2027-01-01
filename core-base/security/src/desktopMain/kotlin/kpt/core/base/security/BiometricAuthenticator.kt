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

/** Desktop (JVM) implementation of `BiometricAuthenticator`. */
actual class BiometricAuthenticator actual constructor() : BiometricKeyBinding {

    /** `isAvailable` on Desktop (JVM). */
    actual fun isAvailable(): Boolean = false

    /** `authenticate` on Desktop (JVM). */
    actual suspend fun authenticate(reason: String): BiometricResult {
        return BiometricResult.Unavailable
    }

    /** Nothing to remember without a biometric. */
    actual fun rememberEnrollment() = Unit

    /** The JVM cannot tell. */
    actual fun enrollmentChanged(): Boolean = false

    /** No biometric to bind a key to. */
    actual override fun canBindKey(): Boolean = false

    /** Nothing seals on desktop; [secret] is still zeroed. */
    actual override suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult {
        secret.fill(0)
        return BiometricSealResult.Unavailable
    }

    /** Nothing was sealed. */
    actual override suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult =
        BiometricOpenResult.Unavailable

    /** Nothing to delete. */
    actual override fun forget() = Unit
}
