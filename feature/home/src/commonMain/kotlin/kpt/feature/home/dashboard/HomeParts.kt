/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.common.utils.CurrencyFormatter

/*
 * The D4 Home's building blocks, measured from the Stitch frames (D1 theme): section titles, M3 list rows with a
 * 40dp round icon tile, status chips and the round action buttons. `rounded-DEFAULT` is not a Tailwind class, so the
 * approved renders draw the rows square — kept square here.
 */

/** `rounded-md` (16dp). */
internal val RoundedMd = RoundedCornerShape(16.dp)

/** `rounded-lg` (24dp). */
internal val RoundedLg = RoundedCornerShape(24.dp)

/** `px-page-margin` on phones, `md:px-6` from 600dp. */
internal fun pageMargin(compact: Boolean): Dp = if (compact) 16.dp else 24.dp

/** One amount as the device formats its currency — never summed across currencies. */
internal fun Money.format(): String = CurrencyFormatter.format(amount, currencyCode, 0)

/** Several currencies side by side: `₹24,000 · $120`. */
internal fun List<Money>.format(): String = joinToString(" · ") { it.format() }

/** `font-title text-title-sm text-light-on-surface-variant px-1`, a heading. */
@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp).semantics { heading() },
    )
}

/**
 * A section title with an end link (`More ›`, `View all 12 ›`): `min-h-[48px] px-3 rounded-full
 * text-light-primary`.
 */
@Composable
internal fun SectionHeader(
    title: String,
    link: String?,
    onLink: () -> Unit,
    linkTag: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionTitle(title)
        if (link != null) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onLink)
                    .padding(horizontal = 12.dp)
                    .testTag(linkTag),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(link, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** The 40dp round icon tile at the start of a list row (`w-10 h-10 rounded-full`, icon 20). */
@Composable
internal fun IconTile(
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
    }
}

/**
 * An M3 list row: `flex items-center gap-4 min-h-[64px] px-2 py-2` — the icon tile, a title-md title over a body-md
 * line, and [trailing] (an amount, a chip, a chevron). One node for screen readers (ui.yaml#a11y).
 */
@Composable
internal fun ListRow(
    icon: @Composable () -> Unit,
    title: String,
    meta: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Column(Modifier.weight(1f)) {
            // Stitch "Home — Real data" (2026-12-10): a long title wraps at word boundaries to two lines at
            // most, with an ellipsis only past line two — never squeezed, never broken mid-word.
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = TITLE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta != null) {
                Text(
                    meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing()
    }
}

/** The row's chevron (`text-[22px] text-light-on-surface-variant`). */
@Composable
internal fun Chevron(modifier: Modifier = Modifier) {
    Icon(
        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(22.dp),
    )
}

/** A status chip: `px-3 py-1 rounded-full font-label text-label-md`. */
@Composable
internal fun StatusChip(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = content,
        modifier = modifier.clip(CircleShape).background(container).padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

/**
 * A round tonal action with its label under it (`flex-col items-center gap-1.5`, circle `w-14` or `w-12`, label
 * body-sm). The first action of a grid is primary-container, the rest surface-container with a primary icon.
 */
@Composable
internal fun RoundAction(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    circle: Dp = 56.dp,
    iconSize: Dp = 24.dp,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        // No rounded clip here: it cut the corners off a full-width label (device-found 2026-12-09, "Open savings").
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconTile(
            icon = icon,
            container = if (highlighted) colors.primaryContainer else colors.surfaceContainer,
            content = if (highlighted) colors.onPrimaryContainer else colors.primary,
            size = circle,
            iconSize = iconSize,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Most lines a list title takes before it ellipsizes (Stitch "Home — Real data"). */
internal const val TITLE_MAX_LINES = 2
