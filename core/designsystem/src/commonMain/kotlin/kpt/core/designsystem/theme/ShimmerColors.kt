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

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * The loading shimmer's two colours (design-tokens.yaml#shimmer): the D1 frames' `skeleton-shimmer` gradient runs
 * base → highlight → base. Pass them to `KptShimmerLoadingBox(shimmerColor = base, highlightColor = highlight)`.
 */
@Immutable
data class ShimmerColors(
    /** The resting colour of a placeholder. */
    val base: Color,
    /** The sweep's lighter middle. */
    val highlight: Color,
)

/** The shimmer for the scheme in use — light or dark is read from the theme's surface, not the system setting. */
@Composable
fun shimmerColors(): ShimmerColors = if (MaterialTheme.colorScheme.surface.luminance() > LIGHT_SURFACE) {
    ShimmerColors(base = shimmerBaseLight, highlight = shimmerHighlightLight)
} else {
    ShimmerColors(base = shimmerBaseDark, highlight = shimmerHighlightDark)
}

private const val LIGHT_SURFACE = 0.5f
