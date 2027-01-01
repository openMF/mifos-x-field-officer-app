/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.common.logging

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** KMPPT-102 (M2): a release build does not write debug lines to the system log. */
class ReleaseLogPolicyTest {

    @AfterTest
    fun reset() = Logger.setMinSeverity(Severity.Verbose)

    @Test
    fun releaseLogsWarningsAndErrorsOnly() {
        ReleaseLogPolicy.apply(isRelease = true)
        assertEquals(Severity.Warn, Logger.config.minSeverity)
    }

    @Test
    fun debugKeepsEverything() {
        ReleaseLogPolicy.apply(isRelease = false)
        assertEquals(Severity.Verbose, Logger.config.minSeverity)
    }
}
