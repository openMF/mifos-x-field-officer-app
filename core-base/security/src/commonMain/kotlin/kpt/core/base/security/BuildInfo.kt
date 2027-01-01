/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import kotlin.concurrent.Volatile

@Volatile
private var declaredRelease: Boolean? = null

/**
 * Records whether this is a release build, from a BUILD-TIME flag the app knows and a library does
 * not (Android `BuildConfig.DEBUG`). Called once at startup by `initKoin`; from then on it is the
 * answer [isReleaseBuild] gives on every platform.
 */
fun declareReleaseBuild(isRelease: Boolean) {
    declaredRelease = isRelease
}

/**
 * Whether this is a release build: the value declared at startup ([declareReleaseBuild]), else the
 * platform's own signal. Every platform fallback answers "release" when it cannot tell, because a
 * release build treated as debug leaks logs and debug screens, while the reverse only hides them.
 *
 * Used for the log level, debug-only screens and release-gated security hardening (KMPPT-102
 * replaced runtime guesses such as "no debugger attached means release").
 */
fun isReleaseBuild(): Boolean = declaredRelease ?: platformIsReleaseBuild()

/** The platform's own release signal, used until the app declares one. */
internal expect fun platformIsReleaseBuild(): Boolean
