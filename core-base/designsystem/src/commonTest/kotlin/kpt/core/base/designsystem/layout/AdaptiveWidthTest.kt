/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.designsystem.layout

import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import kotlin.test.Test
import kotlin.test.assertEquals

/** The breakpoints alone — no composition, so this also runs as an Android host test. */
class AdaptiveWidthTest {

    @Test
    fun theBreakpointsAreTheMaterialOnes() {
        fun widthAt(dp: Float) = WindowSizeClass.BREAKPOINTS_V1.computeWindowSizeClass(dp, 800f).toWindowWidth()

        assertEquals(WindowWidth.Compact, widthAt(393f))
        assertEquals(WindowWidth.Compact, widthAt(599f))
        assertEquals(WindowWidth.Medium, widthAt(600f))
        assertEquals(WindowWidth.Medium, widthAt(839f))
        assertEquals(WindowWidth.Expanded, widthAt(840f))
        assertEquals(WindowWidth.Expanded, widthAt(1440f))
    }

    @Test
    fun largeAndExtraLargeWindowsAreExpanded() {
        // currentWindowWidth() reads the V2 size classes, which add Large (1200dp) and Extra-large
        // (1600dp); both are still the Expanded layout.
        fun widthAt(dp: Float) = WindowSizeClass.BREAKPOINTS_V2.computeWindowSizeClass(dp, 800f).toWindowWidth()

        assertEquals(WindowWidth.Expanded, widthAt(1200f))
        assertEquals(WindowWidth.Expanded, widthAt(1920f))
    }
}
