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

/**
 * Android — a library cannot read the app's `BuildConfig.DEBUG`, so this answers "release" until the
 * app declares the truth through [declareReleaseBuild] (`initKoin(isRelease = !BuildConfig.DEBUG)`).
 *
 * It used to return `!Debug.isDebuggerConnected()`, which called every debug build without an
 * attached debugger a release build, and would call a release build with a debugger attached a debug
 * build.
 */
internal actual fun platformIsReleaseBuild(): Boolean = true
