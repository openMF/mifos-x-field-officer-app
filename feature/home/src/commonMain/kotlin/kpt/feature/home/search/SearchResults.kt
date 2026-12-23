/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.component.KptShimmerLoadingBox
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.LocalFinanceColors
import kpt.core.model.search.SearchHit
import kpt.core.model.search.SearchStatus
import kpt.core.model.search.SearchType
import kpt.feature.home.dashboard.initials
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_d5_group_header
import kpt.feature.home.generated.resources.feature_home_d5_loading
import kpt.feature.home.generated.resources.feature_home_d5_no_recents
import kpt.feature.home.generated.resources.feature_home_d5_no_results
import kpt.feature.home.generated.resources.feature_home_d5_no_results_hint
import kpt.feature.home.generated.resources.feature_home_d5_offline
import kpt.feature.home.generated.resources.feature_home_d5_retry
import kpt.feature.home.generated.resources.feature_home_d5_search_all_types
import kpt.feature.home.generated.resources.feature_home_d5_see_all
import kpt.feature.home.generated.resources.feature_home_d5_server_error
import kpt.feature.home.generated.resources.feature_home_d5_status_active
import kpt.feature.home.generated.resources.feature_home_d5_status_closed
import kpt.feature.home.generated.resources.feature_home_d5_status_pending
import org.jetbrains.compose.resources.stringResource

/** `rounded-DEFAULT` in the D5 frames. */
private val Rounded = RoundedCornerShape(12.dp)

/**
 * A result group: "Clients · 4" (title-sm, primary), up to [max] rows, and See all N when there are more.
 * [max] null lists every row with no header (a type chip is selected).
 */
@Composable
internal fun ResultGroup(
    group: SearchGroup,
    max: Int?,
    onAction: (SearchAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (max != null) {
            SectionLabel(
                stringResource(
                    Res.string.feature_home_d5_group_header,
                    stringResource(group.type.label()),
                    group.hits.size,
                ),
                modifier = Modifier.padding(bottom = 4.dp).testTag(SearchTags.group(group.type)),
            )
        }
        Column {
            group.hits.take(max ?: group.hits.size).forEach { hit -> HitRow(hit, onAction) }
        }
        if (max != null && group.hits.size > max) {
            TextAction(
                stringResource(Res.string.feature_home_d5_see_all, group.hits.size),
                onClick = { onAction(SearchAction.SeeAll(group.type)) },
                modifier = Modifier.offset(x = (-8).dp).testTag(SearchTags.seeAll(group.type)),
            )
        }
    }
}

@Composable
private fun HitRow(hit: SearchHit, onAction: (SearchAction) -> Unit) {
    ResultRow(
        leading = { RecordLeading(hit.type, hit.name) },
        title = hit.name,
        // Office only for a record on the device (GET /search has none), and never twice.
        supporting = listOfNotNull(hit.accountNo, hit.parentName, hit.officeName?.takeIf { it != hit.parentName })
            .filter { it.isNotBlank() }
            .joinToString(" · "),
        status = hit.status,
        onClick = { onAction(SearchAction.OpenHit(hit)) },
        modifier = Modifier.testTag(SearchTags.result(hit.type, hit.id)),
    )
}

/** `flex items-center gap-4 min-h-[72px] px-1 py-2 rounded-DEFAULT`: leading, title-md over body-md, a status chip. */
@Composable
internal fun ResultRow(
    leading: @Composable () -> Unit,
    title: String,
    supporting: String,
    status: SearchStatus?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(Rounded)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        leading()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            if (supporting.isNotEmpty()) {
                Text(
                    supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (status != null) StatusPill(status)
    }
}

/** A client's initials on surface-container-high; any other record's type icon on primary-container. 40dp. */
@Composable
internal fun RecordLeading(type: SearchType, name: String) {
    val colors = MaterialTheme.colorScheme
    val icon = type.icon()
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (icon == null) colors.surfaceContainerHigh else colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (icon == null) {
            Text(name.initials(), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
        } else {
            Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(20.dp))
        }
    }
}

private fun SearchType.icon(): ImageVector? = when (this) {
    SearchType.CLIENT -> null
    SearchType.GROUP -> AppIcons.Groups
    SearchType.CENTRE -> AppIcons.LocationCity
    SearchType.LOAN -> AppIcons.RequestQuote
    SearchType.SAVINGS -> AppIcons.PiggyBank
}

/** `px-2.5 py-1 rounded-full label-md`: Active money-in, Pending due, Closed neutral. */
@Composable
private fun StatusPill(status: SearchStatus) {
    val finance = LocalFinanceColors.current
    val colors = MaterialTheme.colorScheme
    val (container, content, label) = when (status) {
        SearchStatus.ACTIVE ->
            Triple(finance.moneyPositiveContainer, finance.onMoneyPositive, Res.string.feature_home_d5_status_active)
        SearchStatus.PENDING ->
            Triple(finance.dueContainer, finance.onDueContainer, Res.string.feature_home_d5_status_pending)
        SearchStatus.CLOSED ->
            Triple(colors.surfaceContainerHigh, colors.onSurfaceVariant, Res.string.feature_home_d5_status_closed)
    }
    Text(
        stringResource(label),
        style = MaterialTheme.typography.labelMedium,
        color = content,
        modifier = Modifier.clip(CircleShape).background(container).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** no_recents_hint: one quiet line, no illustration. */
@Composable
internal fun NoRecents(modifier: Modifier = Modifier) {
    Text(
        stringResource(Res.string.feature_home_d5_no_recents),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 8.dp).testTag(SearchTags.NO_RECENTS),
    )
}

/**
 * results_shimmer: a label bar, then five result-shaped rows — 40dp circle, bars at ~55% and ~35%, a chip bar
 * (NFR-PROG-02: never a spinner, never the Mifos Lottie).
 */
@Composable
internal fun ResultsShimmer(modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.feature_home_d5_loading)
    Column(
        modifier = modifier
            // pt-2 in the frame, of which the list gives 4.
            .padding(top = 4.dp)
            .semantics { contentDescription = description }
            .testTag(SearchTags.LOADING),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Shimmer(CircleShape, Modifier.width(96.dp).height(16.dp))
        SHIMMER_ROWS.forEach { (title, supporting, chip) ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Shimmer(CircleShape, Modifier.size(40.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Shimmer(CircleShape, Modifier.fillMaxWidth(title).height(16.dp))
                    Shimmer(CircleShape, Modifier.fillMaxWidth(supporting).height(14.dp))
                }
                Shimmer(CircleShape, Modifier.width(chip).height(24.dp))
            }
        }
    }
}

@Composable
private fun Shimmer(shape: Shape, modifier: Modifier = Modifier) {
    KptShimmerLoadingBox(
        modifier = modifier,
        shape = shape,
        shimmerColor = MaterialTheme.colorScheme.surfaceContainer,
        highlightColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
}

/** The frame's five rows: title width, supporting width, chip width. */
private val SHIMMER_ROWS: List<Triple<Float, Float, Dp>> = listOf(
    Triple(0.55f, 0.35f, 56.dp),
    Triple(0.52f, 0.38f, 56.dp),
    Triple(0.58f, 0.32f, 64.dp),
    Triple(0.5f, 0.36f, 56.dp),
    Triple(0.56f, 0.3f, 56.dp),
)

/** offline_line: `min-h-[40px] px-3 rounded-DEFAULT bg-surface-container`, cloud_off 18dp, body-md. */
@Composable
internal fun OfflineLine(modifier: Modifier = Modifier) {
    StatusLine(
        icon = AppIcons.CloudOff,
        iconSize = 18.dp,
        text = stringResource(Res.string.feature_home_d5_offline),
        container = MaterialTheme.colorScheme.surfaceContainer,
        content = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.heightIn(min = 40.dp).testTag(SearchTags.OFFLINE),
    )
}

/** server_error_line: `min-h-[48px] bg-error-container`, error 20dp, body-md, Retry. */
@Composable
internal fun ServerErrorLine(onAction: (SearchAction) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    StatusLine(
        icon = AppIcons.Error,
        iconSize = 20.dp,
        text = stringResource(Res.string.feature_home_d5_server_error),
        container = colors.errorContainer,
        content = colors.onErrorContainer,
        modifier = modifier.heightIn(min = 48.dp).testTag(SearchTags.SERVER_ERROR),
    ) {
        Box(
            Modifier
                .heightIn(min = 40.dp)
                .clip(CircleShape)
                .clickable { onAction(SearchAction.Retry) }
                .padding(horizontal = 12.dp)
                .testTag(SearchTags.RETRY),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(Res.string.feature_home_d5_retry),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onErrorContainer,
            )
        }
    }
}

@Composable
private fun StatusLine(
    icon: ImageVector,
    iconSize: Dp,
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(Rounded)
            .background(container)
            .padding(start = 12.dp, end = if (action != null) 6.dp else 12.dp, top = 6.dp, bottom = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = content, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/** no_results_block: title-lg, body-md, and Search all types while a chip is selected; left-aligned, no picture. */
@Composable
internal fun NoResults(
    query: String,
    chipSelected: Boolean,
    onAction: (SearchAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.padding(top = 16.dp).testTag(SearchTags.NO_RESULTS),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(Res.string.feature_home_d5_no_results, query),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
        )
        Text(
            stringResource(Res.string.feature_home_d5_no_results_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        if (chipSelected) {
            Box(
                Modifier
                    .padding(top = 12.dp)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(colors.primaryContainer)
                    .clickable { onAction(SearchAction.SearchAllTypes) }
                    .padding(horizontal = 24.dp)
                    .testTag(SearchTags.SEARCH_ALL_TYPES),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(Res.string.feature_home_d5_search_all_types),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimaryContainer,
                )
            }
        }
    }
}
