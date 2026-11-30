/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.portfolio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.KptTheme

/**
 * The cards of a client / group / center list, 1 / 2 / 3 columns by width, with [header] (status
 * chips, the open filter panel, the result count) as the first, full-width item of the SAME scroll.
 *
 * The header scrolls away with the cards. Drawn above the grid instead, an open filter panel plus the
 * chips and count took most of a phone screen and left the list a strip it could not grow past
 * (device, 2026-11-30).
 */
@Composable
fun <T> PortfolioGrid(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = FAB_CLEARANCE,
    header: @Composable () -> Unit = {},
    itemContent: @Composable (T) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(portfolioColumns(maxWidth)),
            contentPadding = PaddingValues(
                start = KptTheme.spacing.md,
                end = KptTheme.spacing.md,
                top = KptTheme.spacing.sm,
                bottom = bottomPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
        ) {
            item(key = HEADER_KEY, span = { GridItemSpan(maxLineSpan) }) { header() }
            items(items, key = key) { itemContent(it) }
        }
    }
}

private const val HEADER_KEY = "portfolio:header"

/** Room under the last card so the extended Create FAB never covers it. */
val FAB_CLEARANCE: Dp = 96.dp
