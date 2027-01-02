/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package kpt.core.base.ui.util

/** `writeBrowserClipboard` on Kotlin/Wasm. */
internal actual fun writeBrowserClipboard(text: String) = writeClipboard(text)

@Suppress("UnusedParameter") // read by the JS body below
private fun writeClipboard(text: String): Unit = js("{ navigator.clipboard.writeText(text).catch(() => {}); }")
