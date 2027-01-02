/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.ui.util

/**
 * Writes [text] with `navigator.clipboard.writeText` — asynchronous, and only allowed from a user gesture
 * on a secure (https) page; a refusal is ignored, as there is nothing the caller could do about it.
 * Kotlin/JS and Kotlin/Wasm reach the browser differently, so each has its own actual.
 */
internal expect fun writeBrowserClipboard(text: String)
