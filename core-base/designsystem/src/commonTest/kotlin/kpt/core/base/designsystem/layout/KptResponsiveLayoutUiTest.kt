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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** KMPPT-96: the window was read in pixels and compared with dp breakpoints, and never recomputed. */
@OptIn(ExperimentalTestApi::class)
class KptResponsiveLayoutUiTest {

    @Test
    fun aHighDensityPhoneIsCompactAndReportsDp() = runComposeUiTest {
        var info: ResponsiveLayoutInfo? = null
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(2.75f)) {
                AdaptivePreview(width = 393.dp, height = 873.dp) { info = rememberResponsiveLayoutInfo() }
            }
        }
        waitForIdle()
        val phone = requireNotNull(info)
        assertTrue(phone.isCompact, "a 393dp phone at density 2.75 must be compact")
        assertEquals(393f, phone.screenWidthDp.value, absoluteTolerance = 0.5f)
        assertEquals(873f, phone.screenHeightDp.value, absoluteTolerance = 0.5f)
    }

    @Test
    fun theLayoutFollowsTheWindowWhenItIsResized() = runComposeUiTest {
        var width by mutableStateOf(400.dp)
        var shown = ""
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                AdaptivePreview(width = width, height = 700.dp) {
                    KptResponsiveLayout(
                        compact = { shown = "compact" },
                        medium = { shown = "medium" },
                        expanded = { shown = "expanded" },
                    )
                }
            }
        }
        waitForIdle()
        assertEquals("compact", shown)

        width = 700.dp
        waitForIdle()
        assertEquals("medium", shown)

        width = 1000.dp
        waitForIdle()
        assertEquals("expanded", shown)
    }
}
