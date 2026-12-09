/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import sergio.sastre.composable.preview.scanner.android.AndroidComposablePreviewScanner
import kotlin.test.assertTrue

/**
 * Device-free render tier for Home: one golden per D4 Stitch frame preview (`mockups/home/stitch/d4-*`),
 * rendered at the frame's size so each golden compares against its `screen.png` whole.
 */
@OptIn(ExperimentalTestApi::class)
class HomePreviewScreenshotTest {

    @Test
    fun captureAllPreviews() {
        val previews = AndroidComposablePreviewScanner()
            .scanPackageTrees("kpt.feature.home")
            .getPreviews()

        assertTrue(previews.isNotEmpty(), "no @Preview found — previews must be internal or public, never private")
        val duplicates = previews.map { it.methodName }.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertTrue(
            duplicates.isEmpty(),
            "Preview names must be unique — goldens are keyed by name. Duplicated: $duplicates",
        )

        previews.forEach { preview ->
            // The preview's declared size when it has one (the D4 previews carry their Stitch frame's size), else a
            // phone-width window tall enough for the whole page.
            val info = preview.previewInfo
            val width = info.widthDp.takeIf { it > 0 } ?: PHONE_WIDTH
            val height = info.heightDp.takeIf { it > 0 } ?: PHONE_TALL
            runDesktopComposeUiTest(width = width, height = height) {
                // As the IDE renders a @Preview: inspection mode on, so time-dependent copy holds still.
                setContent { CompositionLocalProvider(LocalInspectionMode provides true) { preview() } }
                val roots = onAllNodes(isRoot())
                for (i in 0 until roots.fetchSemanticsNodes().size) {
                    roots[i].captureRoboImage(
                        "src/desktopTest/resources/screenshots/home/${preview.methodName}${frameSuffix(i)}.png",
                    )
                }
            }
        }
    }

    private companion object {
        const val PHONE_WIDTH = 412
        const val PHONE_TALL = 2200
    }
}

/** The first root is the screen itself; each popup or dialog root above it gets `-1`, `-2`, … */
private fun frameSuffix(i: Int): String = if (i == 0) "" else "-$i"
