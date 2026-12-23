/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.designsystem.fieldofficer.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.designsystem.theme.DesignToken

/** One table row: `cells` laid out at `widths`, with optional borders. */
@Composable
fun AppTableRow(
    cells: List<@Composable () -> Unit>,
    widths: List<Dp>,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    edgeOffset: Dp = 0.dp,
    cornerShape: Shape = DesignToken.shapes.none,
    showTopBorder: Boolean = false,
    showBottomBorder: Boolean = true,
    showSideBorders: Boolean = true,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    borderThickness: Dp = DesignToken.strokes.dpPoint5,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        if (showTopBorder) {
            HorizontalDivider(
                modifier = Modifier
                    .padding(horizontal = edgeOffset),
                thickness = borderThickness,
                color = borderColor,
            )
        }
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(horizontal = edgeOffset)
                .clip(cornerShape)
                .background(backgroundColor)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        ) {
            cells.forEachIndexed { index, content ->
                val cellWidth = widths.getOrElse(index) { DesignToken.sizes.tableCellWidthMedium }
                if (showSideBorders) {
                    VerticalDivider(
                        thickness = borderThickness,
                        color = borderColor,
                    )
                }
                Box(modifier = Modifier.width(cellWidth)) {
                    content()
                    if (showBottomBorder) {
                        HorizontalDivider(
                            modifier = Modifier.align(Alignment.BottomStart),
                            thickness = borderThickness,
                            color = borderColor,
                        )
                    }
                }
                if (showSideBorders && index == cells.lastIndex) {
                    VerticalDivider(
                        thickness = borderThickness,
                        color = borderColor,
                    )
                }
            }
        }
    }
}
