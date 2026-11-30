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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.icon.AppIcons
import kpt.core.ui.generated.resources.Res
import kpt.core.ui.generated.resources.core_ui_list_offline
import kpt.core.ui.generated.resources.core_ui_record_active_since
import kpt.core.ui.generated.resources.core_ui_record_officer
import kpt.core.ui.generated.resources.core_ui_record_submitted
import kpt.core.ui.generated.resources.core_ui_record_synced
import kpt.core.ui.generated.resources.core_ui_status_active
import kpt.core.ui.generated.resources.core_ui_status_all
import kpt.core.ui.generated.resources.core_ui_status_closed
import kpt.core.ui.generated.resources.core_ui_status_filter
import kpt.core.ui.generated.resources.core_ui_status_filter_count
import kpt.core.ui.generated.resources.core_ui_status_pending
import kpt.core.ui.generated.resources.core_ui_status_rejected
import kpt.core.ui.generated.resources.core_ui_status_withdrawn
import org.jetbrains.compose.resources.stringResource

/** One column on a phone, two from 600dp, three from 840dp — the window size classes. */
fun portfolioColumns(maxWidth: Dp): Int = when {
    maxWidth >= 840.dp -> 3
    maxWidth >= 600.dp -> 2
    else -> 1
}

/**
 * The card all three lists share: a leading tile, the name with its status pill, the account line,
 * then whatever detail rows the list adds. The whole card is the tap target. [synced] adds the tick
 * for a record saved on the device through Settings → Offline sync.
 */
@Composable
fun PortfolioCard(
    title: String,
    status: RecordStatus,
    serverStatusLabel: String?,
    accountLine: String,
    leading: @Composable () -> Unit,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    synced: Boolean = false,
    highlight: String = "",
    details: @Composable ColumnScope.() -> Unit = {},
) {
    // A soft tinted surface with a faint lift, no outline — the approved Stitch card.
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(PortfolioCardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = PortfolioCardShape,
        // surfaceContainer, not …Low: in this theme Low (#F8FAFC) is indistinguishable from the page.
        colors = CardDefaults.cardColors(containerColor = KptTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION),
    ) {
        Row(
            modifier = Modifier.padding(KptTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
        ) {
            leading()
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
                ) {
                    Text(
                        text = highlightMatch(title, highlight, KptTheme.colorScheme.primary),
                        style = KptTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(status, serverStatusLabel)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
                ) {
                    Text(
                        text = accountLine,
                        style = KptTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = KptTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (synced) {
                        Icon(
                            AppIcons.CheckCircle,
                            contentDescription = stringResource(Res.string.core_ui_record_synced),
                            tint = KptTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                details()
            }
        }
    }
}

/** Status as a word in a tinted pill — never colour alone. [serverLabel] names an [RecordStatus.Other] state. */
@Composable
fun StatusPill(status: RecordStatus, serverLabel: String?, modifier: Modifier = Modifier) {
    val scheme = KptTheme.colorScheme
    val (container, content) = when (status) {
        RecordStatus.Active -> scheme.secondaryContainer to scheme.onSecondaryContainer
        RecordStatus.Pending -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        RecordStatus.Rejected, RecordStatus.Withdrawn -> scheme.errorContainer to scheme.onErrorContainer
        RecordStatus.Closed, RecordStatus.Other -> scheme.surfaceVariant to scheme.onSurfaceVariant
    }
    val icon = when (status) {
        RecordStatus.Active -> AppIcons.Check
        RecordStatus.Pending -> AppIcons.Update
        RecordStatus.Closed, RecordStatus.Other -> AppIcons.Close
        RecordStatus.Rejected, RecordStatus.Withdrawn -> AppIcons.Cancel
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = KptTheme.spacing.sm, vertical = 2.dp)
            .testTag(PortfolioTestTags.STATUS_PILL),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(12.dp))
        Text(statusLabel(status, serverLabel), style = KptTheme.typography.labelSmall, color = content)
    }
}

/** The localized word for [status]; an unknown state keeps the server's label. */
@Composable
fun statusLabel(status: RecordStatus, serverLabel: String?): String = when (status) {
    RecordStatus.Active -> stringResource(Res.string.core_ui_status_active)
    RecordStatus.Pending -> stringResource(Res.string.core_ui_status_pending)
    RecordStatus.Closed -> stringResource(Res.string.core_ui_status_closed)
    RecordStatus.Rejected -> stringResource(Res.string.core_ui_status_rejected)
    RecordStatus.Withdrawn -> stringResource(Res.string.core_ui_status_withdrawn)
    RecordStatus.Other -> serverLabel.orEmpty()
}

/** All · Active · Pending · Closed with counts. Single-select; [counts] null while loading hides the numbers. */
@Composable
fun StatusFilterRow(
    selected: StatusFilter,
    counts: Map<StatusFilter, Int>?,
    onSelect: (StatusFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.core_ui_status_filter)
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .semantics { contentDescription = description }
            .testTag(PortfolioTestTags.STATUS_ROW),
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) {
        StatusFilter.entries.forEach { filter ->
            val name = when (filter) {
                StatusFilter.All -> stringResource(Res.string.core_ui_status_all)
                StatusFilter.Active -> stringResource(Res.string.core_ui_status_active)
                StatusFilter.Pending -> stringResource(Res.string.core_ui_status_pending)
                StatusFilter.Closed -> stringResource(Res.string.core_ui_status_closed)
            }
            val count = counts?.get(filter)
            val label = if (count == null) name else stringResource(Res.string.core_ui_status_filter_count, name, count)
            val isSelected = filter == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(filter) },
                label = { Text(label) },
                leadingIcon = if (isSelected) {
                    { Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else {
                    null
                },
                // Borderless tinted pills; the selected one takes the indigo container.
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = KptTheme.colorScheme.surfaceContainer,
                    labelColor = KptTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = KptTheme.colorScheme.primaryContainer,
                    selectedLabelColor = KptTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = KptTheme.colorScheme.onPrimaryContainer,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = Color.Transparent,
                    selectedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.testTag(PortfolioTestTags.STATUS_CHIP + filter.name.lowercase()),
            )
        }
    }
}

/** One wrapping row of small icon + text items: officer, date, phone, center, office. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetaRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) { content() }
}

/** A small icon and its label, muted. [description] replaces the label for screen readers when given. */
@Composable
fun MetaItem(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    color: Color? = null,
) {
    val described = if (description != null) {
        modifier.semantics(mergeDescendants = true) { contentDescription = description }
    } else {
        modifier
    }
    Row(
        modifier = described,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        // Icons carry the accent, text stays muted — unless a tone (pending) colours both.
        Icon(
            icon,
            contentDescription = null,
            tint = color ?: KptTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
        )
        Text(text, style = KptTheme.typography.bodySmall, color = color ?: KptTheme.colorScheme.onSurfaceVariant)
    }
}

/** The loan officer, first name first. */
@Composable
fun OfficerItem(staffName: String?) {
    val name = flipStaffName(staffName) ?: return
    MetaItem(AppIcons.Person, name, description = stringResource(Res.string.core_ui_record_officer, name))
}

/** "Active since …" or, for a record never activated, "Submitted …" in the pending tone. */
@Composable
fun RecordDateItem(date: RecordDate?) {
    when (date) {
        is RecordDate.ActiveSince -> MetaItem(
            AppIcons.Calendar,
            stringResource(Res.string.core_ui_record_active_since, date.date),
        )
        is RecordDate.Submitted -> MetaItem(
            AppIcons.Update,
            stringResource(Res.string.core_ui_record_submitted, date.date),
            color = KptTheme.colorScheme.tertiary,
        )
        null -> Unit
    }
}

/** A circular avatar with a person's initials, tinted amber while the record is pending. */
@Composable
fun InitialsAvatar(initials: String, modifier: Modifier = Modifier, status: RecordStatus = RecordStatus.Active) {
    val scheme = KptTheme.colorScheme
    val (container, content) = if (status == RecordStatus.Pending) {
        scheme.tertiaryContainer to scheme.onTertiaryContainer
    } else {
        scheme.primaryContainer to scheme.onPrimaryContainer
    }
    Box(
        modifier = modifier.size(AVATAR).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, style = KptTheme.typography.titleSmall, color = content)
    }
}

/** A rounded square holding an icon — groups, centers and business clients. */
@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    container: Color = KptTheme.colorScheme.primaryContainer,
    content: Color = KptTheme.colorScheme.onPrimaryContainer,
) {
    Box(
        modifier = modifier.size(AVATAR).clip(KptTheme.shapes.medium).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content)
    }
}

/** The tertiary strip shown above a list rendered from the saved copy. */
@Composable
fun OfflineListBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(KptTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm)
            .testTag(PortfolioTestTags.OFFLINE_BANNER),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) {
        Icon(AppIcons.CloudOff, contentDescription = null, tint = KptTheme.colorScheme.onTertiaryContainer)
        Text(
            stringResource(Res.string.core_ui_list_offline),
            style = KptTheme.typography.bodySmall,
            color = KptTheme.colorScheme.onTertiaryContainer,
        )
    }
}

private val AVATAR = 40.dp
private val CARD_ELEVATION = 1.dp

/** The list card's shape — 16dp corners, shared with the skeleton so loading matches content. */
val PortfolioCardShape = RoundedCornerShape(16.dp)

/**
 * [text] with every case-insensitive occurrence of [query] in bold [color] — the search match on a card
 * name ("Dulce **Maria** Garcia"). A blank query returns the text unstyled.
 */
fun highlightMatch(text: String, query: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    val needle = query.trim()
    if (needle.isEmpty()) return@buildAnnotatedString
    var from = text.indexOf(needle, ignoreCase = true)
    while (from >= 0) {
        addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold), from, from + needle.length)
        from = text.indexOf(needle, from + needle.length, ignoreCase = true)
    }
}
