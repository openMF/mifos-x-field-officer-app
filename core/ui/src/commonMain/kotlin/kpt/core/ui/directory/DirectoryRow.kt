/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.directory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.component.KptShimmerLoadingBox
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.finance
import kpt.core.ui.portfolio.InitialsAvatar
import kpt.core.ui.portfolio.RecordStatus

/**
 * One directory row — the clean two-line shape locked for Clients · Groups · Centres.
 *
 * Line 1 is the name with a quiet status indicator (a green dot for Active, a small tonal chip for
 * Pending / Closed); line 2 is the muted "account · office" caption. Both ellipsis on overflow so a long
 * office or name never pushes the other off. The [trailing] slot is the one row action — a Call button
 * for clients, a chevron for groups and centres.
 *
 * @param name the record's display name.
 * @param status its lifecycle state, for the status indicator and the avatar tint.
 * @param statusLabel the server's own label, shown only for [RecordStatus.Other].
 * @param subtitle the "account · office" caption.
 * @param initials two-letter avatar initials.
 * @param onClick opens the record, or null when the row has nowhere to go (never a dead tap).
 * @param trailing the trailing action, or null for none.
 */
@Composable
fun DirectoryRow(
    name: String,
    status: RecordStatus,
    statusLabel: String?,
    subtitle: String,
    initials: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        color = KptTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth().testTag(DirectoryTestTags.ROW),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ROW_GAP),
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = KptTheme.spacing.md,
                    vertical = ROW_VERTICAL_PADDING,
                ),
            ) {
                Box {
                    InitialsAvatar(initials, status = status)
                    // The Active status rides on the avatar as a small presence badge (bottom-right), the
                    // way a contacts app shows it — Pending / Closed stay as a labelled chip by the name.
                    if (status == RecordStatus.Active) {
                        StatusBadge(MaterialTheme.finance.moneyPositive, Modifier.align(Alignment.BottomEnd))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
                    ) {
                        Text(
                            text = name,
                            style = KptTheme.typography.titleMedium,
                            color = KptTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        StatusIndicator(status, statusLabel)
                    }
                    Text(
                        text = subtitle,
                        style = KptTheme.typography.bodySmall,
                        color = KptTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                trailing?.invoke()
            }
            // The locked design's hairline (`divide-outline-variant/35`), not a full-weight rule.
            HorizontalDivider(color = KptTheme.colorScheme.outlineVariant.copy(alpha = DIVIDER_ALPHA))
        }
    }
}

/**
 * The [DirectoryRow] shape as a shimmer, for the first-page load: the avatar circle, the name and
 * subtitle lines, and the same hairline divider, at the row's EXACT gaps, padding and avatar size — so
 * when the real rows arrive they fill in with no layout shift. Animated via [KptShimmerLoadingBox],
 * never a spinner (data loading is always a screen-shaped shimmer). Lives beside [DirectoryRow] so the
 * two layouts cannot drift apart.
 */
@Composable
fun DirectoryRowSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ROW_GAP),
            modifier = Modifier.fillMaxWidth().padding(
                horizontal = KptTheme.spacing.md,
                vertical = ROW_VERTICAL_PADDING,
            ),
        ) {
            KptShimmerLoadingBox(modifier = Modifier.size(SKELETON_AVATAR), shape = CircleShape)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SKELETON_LINE_GAP)) {
                KptShimmerLoadingBox(
                    modifier = Modifier.fillMaxWidth(SKELETON_NAME_WIDTH).height(SKELETON_NAME_HEIGHT),
                    shape = RoundedCornerShape(SKELETON_LINE_CORNER),
                )
                KptShimmerLoadingBox(
                    modifier = Modifier.fillMaxWidth(SKELETON_SUBTITLE_WIDTH).height(SKELETON_SUBTITLE_HEIGHT),
                    shape = RoundedCornerShape(SKELETON_LINE_CORNER),
                )
            }
        }
        HorizontalDivider(color = KptTheme.colorScheme.outlineVariant.copy(alpha = DIVIDER_ALPHA))
    }
}

/** A column of [rowCount] [DirectoryRowSkeleton]s — the roster's first-page loading placeholder. */
@Composable
fun DirectoryListSkeleton(rowCount: Int, modifier: Modifier = Modifier) {
    Column(modifier) {
        repeat(rowCount) { DirectoryRowSkeleton() }
    }
}

/**
 * A small status badge (a ringed dot) for the avatar's bottom-right corner — the semantic "money-in"
 * green of the locked design, brand-shifting with the theme. The surface ring lifts it off the avatar.
 */
@Composable
private fun StatusBadge(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(BADGE_RING).clip(CircleShape).background(KptTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(BADGE_DOT).clip(CircleShape).background(color))
    }
}

/** Active rides on the avatar badge; the exceptions (Pending / Closed / Other) stay a labelled chip. */
@Composable
private fun StatusIndicator(status: RecordStatus, statusLabel: String?) {
    val scheme = KptTheme.colorScheme
    when (status) {
        RecordStatus.Active -> Unit // shown as the avatar badge

        RecordStatus.Pending ->
            StatusChip("Pending", scheme.tertiaryContainer, scheme.onTertiaryContainer)

        RecordStatus.Other ->
            statusLabel?.let { StatusChip(it, scheme.surfaceVariant, scheme.onSurfaceVariant) }

        else ->
            StatusChip("Closed", scheme.surfaceVariant, scheme.onSurfaceVariant)
    }
}

@Composable
private fun StatusChip(label: String, container: Color, content: Color) {
    Surface(color = container, shape = RoundedCornerShape(CHIP_CORNER)) {
        Text(
            text = label,
            style = KptTheme.typography.labelSmall,
            color = content,
            modifier = Modifier.padding(horizontal = KptTheme.spacing.sm, vertical = 2.dp),
        )
    }
}

/**
 * The outlined circular Call button on a client row. The phone number is not shown as text — the button
 * is the whole affordance (the directory row's one action).
 *
 * @param onCall placed to the device dialer for this client's number.
 */
@Composable
fun DirectoryCallButton(onCall: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onCall,
        shape = CircleShape,
        color = KptTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KptTheme.colorScheme.outlineVariant),
        modifier = modifier.size(36.dp).testTag(DirectoryTestTags.ROW_CALL),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                AppIcons.Phone,
                contentDescription = "Call",
                tint = KptTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** The trailing chevron on group and centre rows (which open a detail but have no quick action). */
@Composable
fun DirectoryChevron(modifier: Modifier = Modifier) {
    Icon(
        AppIcons.ChevronRight,
        contentDescription = null,
        tint = KptTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(24.dp),
    )
}

private val CHIP_CORNER = 8.dp
private val BADGE_RING = 14.dp
private val BADGE_DOT = 10.dp

// The locked row metrics (clients_directory_final.html): py-2.5 rows, a gap-3.5 gutter, a /35 hairline.
private val ROW_GAP = 14.dp
private val ROW_VERTICAL_PADDING = 10.dp
private const val DIVIDER_ALPHA = 0.35f

// The skeleton's avatar + name/subtitle bars — the circle and the two text lines of a [DirectoryRow]
// as shimmer. The avatar matches InitialsAvatar's own size so the loaded row does not shift.
private val SKELETON_AVATAR = 40.dp
private val SKELETON_LINE_GAP = 6.dp
private val SKELETON_NAME_HEIGHT = 16.dp
private val SKELETON_SUBTITLE_HEIGHT = 12.dp
private val SKELETON_LINE_CORNER = 4.dp
private const val SKELETON_NAME_WIDTH = 0.6f
private const val SKELETON_SUBTITLE_WIDTH = 0.35f
