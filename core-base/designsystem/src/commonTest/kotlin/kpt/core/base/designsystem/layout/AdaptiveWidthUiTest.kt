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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Composes the window width and the content width. `*UiTest`: runs on desktop, iOS and web, not Android host. */
@OptIn(ExperimentalTestApi::class)
class AdaptiveWidthUiTest {

    // A typical phone: 393dp at density 2.75 is a 1081-pixel window. Comparing pixels with the dp
    // breakpoints would call it Expanded and show the desktop layout on a phone (KMPPT-96).
    @Test
    fun aHighDensityPhoneIsCompact() = runComposeUiTest {
        var width: WindowWidth? = null
        setContent {
            AtDensity(2.75f) {
                AdaptivePreview(width = 393.dp, height = 873.dp) { width = currentWindowWidth() }
            }
        }
        waitForIdle()
        assertEquals(WindowWidth.Compact, width)
    }

    @Test
    fun aDesktopWindowIsExpandedAtAnyDensity() = runComposeUiTest {
        var width: WindowWidth? = null
        setContent {
            AtDensity(2f) {
                AdaptivePreview(width = 900.dp, height = 700.dp) { width = currentWindowWidth() }
            }
        }
        waitForIdle()
        assertEquals(WindowWidth.Expanded, width)
    }

    @Test
    fun aFormFillsAPhoneAndStaysReadableOnADesktop() {
        assertContentWidth(WindowWidth.Compact, ContentWidth.Form, expected = 400.dp)
        assertContentWidth(WindowWidth.Medium, ContentWidth.Form, expected = 560.dp)
        assertContentWidth(WindowWidth.Expanded, ContentWidth.Form, expected = 560.dp)
    }

    @Test
    fun detailAndWideContentGrowFurther() {
        assertContentWidth(WindowWidth.Medium, ContentWidth.Detail, expected = 720.dp)
        assertContentWidth(WindowWidth.Expanded, ContentWidth.Detail, expected = 840.dp)
        assertContentWidth(WindowWidth.Expanded, ContentWidth.Wide, expected = 1000.dp)
    }

    private fun assertContentWidth(window: WindowWidth, content: ContentWidth, expected: Dp) = runComposeUiTest {
        setContent {
            AtDensity(1f) {
                AdaptivePreview(window) {
                    Box(Modifier.adaptiveContentWidth(content).height(10.dp).testTag(CONTENT))
                }
            }
        }
        onNodeWithTag(CONTENT).assertWidthIsEqualTo(expected)
    }

    @Composable
    private fun AtDensity(density: Float, content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalDensity provides Density(density), content = content)
    }

    private companion object {
        const val CONTENT = "content"
    }
}
