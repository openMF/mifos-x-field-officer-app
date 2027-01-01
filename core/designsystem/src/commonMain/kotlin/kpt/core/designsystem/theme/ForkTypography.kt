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

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import kpt.core.base.designsystem.core.KptTypography
import kpt.core.base.designsystem.toKptTypography

// ForkTypography.kt — the fork-owned half of typography: the type scale [KptTheme] applies, as
// ForkTheme.kt is for colour. Edit freely; the template sync never touches this file once a fork has
// it, and seeds it into a fork that does not have it yet. Fonts stay in Type.kt (`fontFamily`).

/**
 * The type scale [KptTheme] applies.
 *
 * The template ships the stock Material 3 scale set in [fontFamily]. A fork whose design system has its own sizes
 * or weights returns that scale here, e.g. `Typography(headlineMedium = TextStyle(...), ...).toKptTypography()`
 * (the no-argument overload copies each style exactly, with no template adjustments).
 */
val appTypography: KptTypography
    @Composable get() = Typography().toKptTypography(fontFamily)
