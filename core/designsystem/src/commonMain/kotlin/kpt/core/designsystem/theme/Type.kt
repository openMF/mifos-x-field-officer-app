/*
 * Copyright 2025 Mifos Initiative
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kpt.core.base.designsystem.core.KptTypography
import kpt.core.base.designsystem.toKptTypography
import kpt.core.designsystem.generated.resources.Res
import kpt.core.designsystem.generated.resources.outfit_black
import kpt.core.designsystem.generated.resources.outfit_bold
import kpt.core.designsystem.generated.resources.outfit_extra_bold
import kpt.core.designsystem.generated.resources.outfit_extra_light
import kpt.core.designsystem.generated.resources.outfit_light
import kpt.core.designsystem.generated.resources.outfit_medium
import kpt.core.designsystem.generated.resources.outfit_regular
import kpt.core.designsystem.generated.resources.outfit_semi_bold
import kpt.core.designsystem.generated.resources.outfit_thin
import org.jetbrains.compose.resources.Font

/**
 * Outfit — `design-tokens.yaml#typography.font_family`, the face every Stitch mockup is set in
 * (`kmp-designsystem-gen --project-theme`). Brand decision 2026-10-27 (operator): the design-token
 * palette and type are the brand, replacing the 2026-10-22 Inter port (c79850800). All nine weights
 * ship in composeResources/font.
 */
val fontFamily: FontFamily
    @Composable get() = FontFamily(
        Font(Res.font.outfit_black, FontWeight.Black),
        Font(Res.font.outfit_bold, FontWeight.Bold),
        Font(Res.font.outfit_semi_bold, FontWeight.SemiBold),
        Font(Res.font.outfit_medium, FontWeight.Medium),
        Font(Res.font.outfit_regular, FontWeight.Normal),
        Font(Res.font.outfit_light, FontWeight.Light),
        Font(Res.font.outfit_thin, FontWeight.Thin),
        Font(Res.font.outfit_extra_light, FontWeight.ExtraLight),
        Font(Res.font.outfit_extra_bold, FontWeight.ExtraBold),
    )

/**
 * The D1 type scale of the approved Release 1 Stitch frames (`fontSize` tokens of their tailwind config), applied by
 * [KptTheme]. Sizes, line heights, tracking and weights are the frames' own values; headline, title and label styles
 * are SemiBold where stock Material 3 is Regular/Medium. `displayLarge` is not in D1 and keeps the stock style.
 * Copied exactly by the no-argument `toKptTypography()` — the template's font-family overload would re-weight
 * `titleLarge`.
 */
val appTypography: KptTypography
    @Composable get() {
        /** The app's font family, read once for every style. */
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
