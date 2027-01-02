/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * KMPPT-102: a packaged desktop app is release without anyone remembering a flag; `gradlew run` is not.
 * Every packaged DMG/MSI/DEB is launched by jpackage, which sets `jpackage.app-path`.
 */
class DesktopReleaseDetectionTest {

    @AfterTest
    fun clear() {
        System.clearProperty("jpackage.app-path")
        System.clearProperty("app.release")
    }

    @Test
    fun aJpackageLaunchedAppIsRelease() {
        System.setProperty("jpackage.app-path", "/Applications/App Toolkit.app/Contents/MacOS/App Toolkit")
        assertTrue(platformIsReleaseBuild())
    }

    @Test
    fun gradleRunIsDebug() {
        assertFalse(platformIsReleaseBuild())
    }

    @Test
    fun anExplicitPropertyWins() {
        System.setProperty("jpackage.app-path", "/x")
        System.setProperty("app.release", "false")
        assertFalse(platformIsReleaseBuild())
    }
}
