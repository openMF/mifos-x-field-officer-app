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

/** Web (JS/WasmJS) implementation of `BiometricAuthenticator`. */
actual class BiometricAuthenticator actual constructor() : BiometricKeyBinding {

    /** `isAvailable` on Web (JS/WasmJS). */
    actual fun isAvailable(): Boolean = false

    /** `authenticate` on Web (JS/WasmJS). */
    actual suspend fun authenticate(reason: String): BiometricResult {
        return BiometricResult.Unavailable
    }

    /** Nothing to remember without a platform authenticator. */
    actual fun rememberEnrollment() = Unit

    /** The browser does not say. */
    actual fun enrollmentChanged(): Boolean = false

    /** No platform authenticator the app can bind a key to. */
    actual override fun canBindKey(): Boolean = false

    /** Nothing seals on the web; [secret] is still zeroed. */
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
