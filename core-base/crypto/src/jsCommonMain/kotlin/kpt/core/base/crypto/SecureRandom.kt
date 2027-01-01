/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.crypto

/**
 * Web — the browser's CSPRNG, `crypto.getRandomValues`. Replaces a `kotlin.random.Random` stub,
 * which is a PRNG and must never produce key material (KMPPT-102). The JS and Wasm interop differ,
 * so each target supplies [webRandomBytes].
 */
actual class SecureRandom {
    /** [size] bytes from `crypto.getRandomValues`. */
    actual fun nextBytes(size: Int): ByteArray = webRandomBytes(size)
}

/** [size] bytes from `crypto.getRandomValues`. */
internal expect fun webRandomBytes(size: Int): ByteArray
