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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** The height [AdaptivePreview] renders at: fits the 1024 x 768 window of the desktop render tests. */
val AdaptivePreviewHeight: Dp = 760.dp

/**
 * Renders [content] as if the window were [width] wide: the window size the adaptive APIs read
 * ([currentWindowWidth], navigation suite, list-detail) and the space the layout gets both match.
 *
 * Wrap a screen's `@Preview` in it to see — and, through the screenshot tests, keep — the screen at
 * compact, medium and expanded widths:
 *
 * ```
 * @Preview
 * @Composable
 * internal fun SignInExpandedPreview() {
 *     AdaptivePreview(WindowWidth.Expanded) { KptTheme { SignInContent(...) } }
 * }
 * ```
 */
@Composable
fun AdaptivePreview(width: WindowWidth, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AdaptivePreview(
        width = width.previewWidth,
        height = AdaptivePreviewHeight,
        modifier = modifier,
        content = content,
    )
}

/** [AdaptivePreview] at an exact window size, for tests at a breakpoint's edge. */
@Composable
fun AdaptivePreview(width: Dp, height: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val pixels = with(density) { IntSize(width.roundToPx(), height.roundToPx()) }
    val windowInfo = remember(pixels) { FixedWindowInfo(pixels) }
    CompositionLocalProvider(LocalWindowInfo provides windowInfo) {
        Box(modifier.requiredSize(width, height)) { content() }
    }
}

/** A window of a fixed size, always focused. */
private class FixedWindowInfo(override val containerSize: IntSize) : WindowInfo {
    override val isWindowFocused: Boolean = true
}
