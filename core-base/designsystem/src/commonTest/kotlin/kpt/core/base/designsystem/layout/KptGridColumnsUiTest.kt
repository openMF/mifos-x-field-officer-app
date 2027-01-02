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

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Regression lock for the KptGrid column-count bug: the Tools grid rendered 3 narrow tiles per row on a
 * phone, each label wrapping one glyph per line, because [GridConfiguration.getColumnsForCurrentScreen]
 * read the window's PIXEL width and compared it to the dp breakpoints. Every real device (pixels far
 * exceed dp) therefore resolved to the widest 12-column "expanded" bucket. The width must be converted
 * from pixels to dp with the density so a phone lands in the 4-column compact bucket and a span-4 tile
 * is full width. Mirrors the sibling [AdaptiveWidthUiTest] (the separate adaptive-width path, KMPPT-96).
 */
@OptIn(ExperimentalTestApi::class)
class KptGridColumnsUiTest {

    // 393dp at density 2.75 = a 1081-pixel window. Pixel-as-dp would call it Expanded (12 columns).
    @Test
    fun aHighDensityPhoneUsesCompactColumns() = runComposeUiTest {
        var columns = -1
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(2.75f)) {
                AdaptivePreview(width = 393.dp, height = 873.dp) {
                    columns = config().getColumnsForCurrentScreen()
                }
            }
        }
        waitForIdle()
        assertEquals(4, columns, "a 393dp phone must use the 4-column compact bucket, not the 12-column expanded one")
    }

    @Test
    fun aDesktopWindowUsesExpandedColumns() = runComposeUiTest {
        var columns = -1
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f)) {
                AdaptivePreview(width = 1000.dp, height = 800.dp) {
                    columns = config().getColumnsForCurrentScreen()
                }
            }
        }
        waitForIdle()
        assertEquals(12, columns, "a 1000dp desktop window uses the 12-column expanded bucket")
    }

    private fun config() = GridConfiguration(spacing = 8.dp, horizontalPadding = 0.dp)
}
