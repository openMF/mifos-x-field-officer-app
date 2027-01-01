/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package kpt.core.base.crypto

/** Kotlin/Wasm — `crypto.getRandomValues`. */
internal actual fun webRandomBytes(size: Int): ByteArray {
    val values = randomUint8Array(size)
    return ByteArray(size) { byteAt(values, it).toByte() }
}

// The parameters are read inside the js() bodies, which detekt cannot see.
@Suppress("UnusedParameter")
private fun randomUint8Array(size: Int): JsAny = js("crypto.getRandomValues(new Uint8Array(size))")

@Suppress("UnusedParameter")
private fun byteAt(array: JsAny, index: Int): Int = js("array[index]")
