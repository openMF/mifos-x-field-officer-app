/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.client

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.takahirom.roborazzi.captureRoboImage
import kpt.core.designsystem.theme.KptTheme
import kpt.core.ui.directory.DirectoryListSkeleton
import org.junit.Test

/**
 * Device-free render proof for the Clients first-page loading state. The old `DirectorySkeleton` drew
 * empty, backgroundless boxes, so loading looked blank; this pins that the skeleton now renders the
 * roster's own row shape (avatar circle + name/subtitle lines) as a real shimmer.
 */
@OptIn(ExperimentalTestApi::class)
class DirectorySkeletonScreenshotTest {

    @Test
    fun theLoadingSkeletonRendersTheRosterRowShape() = runDesktopComposeUiTest {
        setContent {
            KptTheme(darkTheme = false) {
                // A phone-width column — the skeleton fills whatever width the roster gets on any platform.
                DirectoryListSkeleton(rowCount = 6, modifier = Modifier.width(412.dp).fillMaxWidth())
            }
        }
        onRoot().captureRoboImage("src/desktopTest/resources/screenshots/client/directory-skeleton.png")
    }
}
