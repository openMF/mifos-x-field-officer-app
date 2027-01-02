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

/**
 * The minimum log level for the whole app, set once at startup.
 *
 * Kermit's default is `Verbose`, and nothing changed it, so release builds wrote every debug line to
 * the system log (logcat, the iOS unified log, the browser console), where other tools on the device
 * can read them (KMPPT-102). Release keeps warnings and errors; debug keeps everything.
 */
object ReleaseLogPolicy {
    /** Lowest severity a release build logs. */
    val RELEASE_MIN_SEVERITY: Severity = Severity.Warn

    /** Applies the policy. [isRelease] must come from a build-time flag, not a runtime guess. */
    fun apply(isRelease: Boolean) {
        Logger.setMinSeverity(if (isRelease) RELEASE_MIN_SEVERITY else Severity.Verbose)
    }
}
