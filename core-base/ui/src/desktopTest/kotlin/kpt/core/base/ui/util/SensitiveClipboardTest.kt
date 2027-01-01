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

import java.awt.datatransfer.Clipboard
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * KMPPT-105 (M6): a sensitive copy is cleared after its delay, but never erases what the user copied
 * after it. Uses a private [Clipboard], so it runs without a display.
 */
class SensitiveClipboardTest {

    private fun Clipboard.text(): String = getData(DataFlavor.stringFlavor) as String

    @Test
    fun anUntouchedSensitiveCopyIsCleared() {
        val clipboard = Clipboard("test")
        ShareUtils.copySensitiveTo(clipboard, "4111 1111 1111 1111", clearAfterMillis = 200)
        assertEquals("4111 1111 1111 1111", clipboard.text())
        Thread.sleep(800)
        assertEquals("", clipboard.text(), "the secret is gone after the delay")
    }

    @Test
    fun aLaterCopyByTheUserIsLeftAlone() {
        val clipboard = Clipboard("test")
        ShareUtils.copySensitiveTo(clipboard, "one-time-code-123456", clearAfterMillis = 400)
        clipboard.setContents(StringSelection("the user's own note"), null)
        Thread.sleep(1_000)
        assertEquals("the user's own note", clipboard.text())
    }
}
