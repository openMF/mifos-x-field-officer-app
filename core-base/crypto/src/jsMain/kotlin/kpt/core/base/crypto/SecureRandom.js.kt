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

/** Kotlin/JS — `crypto.getRandomValues`. */
internal actual fun webRandomBytes(size: Int): ByteArray {
    val values: dynamic = js("crypto.getRandomValues(new Uint8Array(size))")
    return ByteArray(size) { (values[it] as Int).toByte() }
}
