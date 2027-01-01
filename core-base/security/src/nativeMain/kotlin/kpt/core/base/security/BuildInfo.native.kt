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

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

/**
 * Apple — the compiler's own flag: a framework built for a Release configuration is not a debug binary.
 *
 * It used to look for `DYLD_INSERT_LIBRARIES` in the environment, which is about injected libraries,
 * not the build type, so a debug build was reported as release.
 */
@OptIn(ExperimentalNativeApi::class)
internal actual fun platformIsReleaseBuild(): Boolean = !Platform.isDebugBinary
