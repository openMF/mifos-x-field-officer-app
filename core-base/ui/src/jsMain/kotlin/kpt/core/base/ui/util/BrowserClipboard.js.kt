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

import kotlinx.browser.window

/** `writeBrowserClipboard` on Kotlin/JS. */
internal actual fun writeBrowserClipboard(text: String) {
    window.navigator.clipboard.writeText(text).catch { it }.let { } // fire-and-forget; swallow rejection
}
