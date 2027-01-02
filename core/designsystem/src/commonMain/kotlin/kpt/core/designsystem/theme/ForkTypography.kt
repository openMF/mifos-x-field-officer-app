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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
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
    @Composable get() {
        /** The app's font family (Outfit), defined in Type.kt, read once for every style. */
        val family = fontFamily

        /**
         * From Material's own style, not a bare TextStyle(): that keeps M3's platform style and line-height alignment,
         * so a 36sp line is a 36dp box as in the frames rather than a trimmed one.
         */
        val base = Typography().bodyLarge

        /** One D1 style: [base] in [family] at the frame's size, line height, tracking and weight. */
        fun d1(size: Int, lineHeight: Int, tracking: TextUnit, weight: FontWeight) = base.copy(
            fontFamily = family,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = lineHeight.sp,
            letterSpacing = tracking,
        )
        return Typography(
            displayLarge = Typography().displayLarge.copy(fontFamily = family),
            // display-md
            displayMedium = d1(40, 48, (-0.5).sp, FontWeight.SemiBold),
            // display-sm
            displaySmall = d1(36, 44, (-0.5).sp, FontWeight.SemiBold),
            // headline-lg
            headlineLarge = d1(32, 40, (-0.25).sp, FontWeight.SemiBold),
            // headline-md
            headlineMedium = d1(28, 36, (-0.25).sp, FontWeight.SemiBold),
            // headline-sm
            headlineSmall = d1(24, 32, 0.sp, FontWeight.SemiBold),
            // title-lg
            titleLarge = d1(22, 28, 0.sp, FontWeight.Medium),
            // title-md
            titleMedium = d1(16, 24, 0.15.sp, FontWeight.SemiBold),
            // title-sm
            titleSmall = d1(14, 20, 0.1.sp, FontWeight.SemiBold),
            // body-lg
            bodyLarge = d1(16, 24, 0.15.sp, FontWeight.Normal),
            // body-md
            bodyMedium = d1(14, 20, 0.25.sp, FontWeight.Normal),
            // body-sm
            bodySmall = d1(12, 16, 0.4.sp, FontWeight.Normal),
            // label-lg
            labelLarge = d1(14, 20, 0.1.sp, FontWeight.SemiBold),
            // label-md
            labelMedium = d1(12, 16, 0.5.sp, FontWeight.SemiBold),
            // label-sm
            labelSmall = d1(11, 16, 0.5.sp, FontWeight.SemiBold),
        ).toKptTypography()
    }
