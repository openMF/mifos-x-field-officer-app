/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [KptTheme] applies the fork-owned [appTypography] — the seam a fork brands its type scale through, as
 * `ForkTheme.kt` is for colour. Before it, KptTheme built a stock `Typography()` inline and a fork's own sizes and
 * weights could not reach any screen.
 */
@OptIn(ExperimentalTestApi::class)
class ForkThemeTypographyUiTest {

    @Test
    fun theThemeUsesTheForksTypeScale() = runComposeUiTest {
        val applied = mutableListOf<TextStyle>()
        val declared = mutableListOf<TextStyle>()
        setContent {
            KptTheme(darkTheme = false) {
                applied += listOf(
                    MaterialTheme.typography.headlineMedium,
                    MaterialTheme.typography.titleSmall,
                    MaterialTheme.typography.labelLarge,
                    MaterialTheme.typography.bodyMedium,
                )
                declared += listOf(
                    appTypography.headlineMedium,
                    appTypography.titleSmall,
                    appTypography.labelLarge,
                    appTypography.bodyMedium,
                )
            }
        }
        waitForIdle()
        assertEquals(declared.map { it.fontSize to it.fontWeight }, applied.map { it.fontSize to it.fontWeight })
    }
}
