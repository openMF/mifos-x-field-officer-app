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

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** KMPPT-102: the build type the app declares at startup is the answer everywhere. */
class BuildInfoTest {

    @Test
    fun theDeclaredBuildTypeWinsOverThePlatformGuess() {
        declareReleaseBuild(true)
        assertTrue(isReleaseBuild())

        declareReleaseBuild(false)
        assertFalse(isReleaseBuild())
    }
}
