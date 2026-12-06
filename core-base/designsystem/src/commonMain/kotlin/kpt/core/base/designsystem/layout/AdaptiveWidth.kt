/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.designsystem.layout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

/**
 * The three window widths every screen is designed for — the Material window size classes.
 *
 * Read it with [currentWindowWidth]. Most screens never need it: [adaptiveContentWidth] keeps a form
 * or a detail readable at any width on its own. Branch on it only where the layout itself changes
 * (one pane or two, a list or a grid).
 */
enum class WindowWidth(
    /** How many columns a grid of cards uses at this width. */
    val columns: Int,
    /** The width [AdaptivePreview] renders at — a typical window of this class. */
    val previewWidth: Dp,
) {
    /** Under 600dp: phones in portrait. */
    Compact(columns = 1, previewWidth = 400.dp),

    /** 600dp to 840dp: small tablets, foldables, phones in landscape. */
    Medium(columns = 2, previewWidth = 720.dp),

    /** 840dp and wider: tablets, desktop and web. */
    Expanded(columns = 3, previewWidth = 1000.dp),
}

/**
 * The current [WindowWidth], from the official window size class: density-correct (dp, not pixels)
 * and recomposed when the window is resized — desktop, web, foldables and multi-window included.
 */
@Composable
fun currentWindowWidth(): WindowWidth = currentWindowAdaptiveInfoV2().windowSizeClass.toWindowWidth()

/** Maps a window size class onto the three widths the app designs for. */
fun WindowSizeClass.toWindowWidth(): WindowWidth = when {
    isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) -> WindowWidth.Expanded
    isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> WindowWidth.Medium
    else -> WindowWidth.Compact
}

/** The widest a kind of content may grow before it stops being comfortable to read or fill in. */
enum class ContentWidth(
    /** The maximum width. */
    val max: Dp,
) {
    /** Sign-in, create and edit forms: one comfortable column of fields. */
    Form(max = 560.dp),

    /** Detail pages, lists of cards and settings: room for two-part rows without long lines. */
    Detail(max = 840.dp),

    /** Dashboards and grids that use the space. */
    Wide(max = 1200.dp),
}

/**
 * Fills the width up to [width]'s maximum and centers the content beyond it: full width on a
 * phone, a centered column on a tablet, desktop or web window.
 *
 * Put it on the container that holds the content: after `verticalScroll` on a scrolling `Column`
 * (so the whole window still scrolls), or directly on a `LazyColumn`.
 */
fun Modifier.adaptiveContentWidth(width: ContentWidth = ContentWidth.Form): Modifier = this
    .fillMaxWidth()
    .wrapContentWidth(Alignment.CenterHorizontally)
    .widthIn(max = width.max)
    .fillMaxWidth()
