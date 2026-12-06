/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.appflow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kpt.core.base.designsystem.layout.ContentWidth
import kpt.core.base.designsystem.layout.adaptiveContentWidth
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.fieldofficer.component.AppCard
import kpt.core.designsystem.fieldofficer.component.AppScaffold
import kpt.core.model.access.AppFeature
import kpt.core.model.access.UserAction
import kpt.core.ui.access.LocalAccess
import kpt.core.ui.access.ifAllowed
import kpt.feature.appflow.ACTION_LABELS
import kpt.feature.appflow.AppFlowArea
import kpt.feature.appflow.AppFlowMap
import kpt.feature.appflow.FlowSummary
import kpt.feature.appflow.VisibleFeature
import kpt.feature.appflow.generated.resources.Res
import kpt.feature.appflow.generated.resources.feature_appflow_available
import kpt.feature.appflow.generated.resources.feature_appflow_available_count
import kpt.feature.appflow.generated.resources.feature_appflow_coming_soon
import kpt.feature.appflow.generated.resources.feature_appflow_coming_soon_count
import kpt.feature.appflow.generated.resources.feature_appflow_empty
import kpt.feature.appflow.generated.resources.feature_appflow_expand
import kpt.feature.appflow.generated.resources.feature_appflow_open
import kpt.feature.appflow.generated.resources.feature_appflow_summary_title
import kpt.feature.appflow.generated.resources.feature_appflow_summary_total
import kpt.feature.appflow.generated.resources.feature_appflow_title
import kpt.feature.appflow.generated.resources.feature_appflow_web_app
import kpt.feature.appflow.generated.resources.feature_appflow_web_app_count
import kpt.feature.appflow.navigation.AppFlowLinks
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Every permission the user's role holds, out of the whole catalogue: available, coming soon, or web app. */
@Composable
internal fun AllFeaturesScreen(links: AppFlowLinks, onBack: () -> Unit) {
    val access = LocalAccess.current
    val features = remember(access) { AppFlowMap.visibleTo(access) }
    val opens = links.opens.mapNotNull { (feature, link) -> link.ifAllowed()?.let { feature to it } }.toMap()
    AllFeaturesContent(features = features, opens = opens, onBack = onBack)
}

/** Stateless half — rendered in tests without a session. Design: Stitch "All features" (MIFOSAC-793). */
@Composable
internal fun AllFeaturesContent(
    features: List<VisibleFeature>,
    opens: Map<AppFeature, () -> Unit>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by rememberSaveable { mutableStateOf(AllFeaturesFilter.ALL) }
    val summary = remember(features) { AppFlowMap.summary(features) }
    val shown = remember(features, filter) { features.mapNotNull(filter::apply).groupBy { it.flow.area } }
    AppScaffold(
        title = stringResource(Res.string.feature_appflow_title),
        onBackPressed = onBack,
        modifier = modifier.testTag(AllFeaturesTestTags.SCREEN),
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .adaptiveContentWidth(ContentWidth.Detail)
                .testTag(AllFeaturesTestTags.LIST),
            contentPadding = PaddingValues(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
        ) {
            item(key = "summary") { SummaryCard(summary) }
            item(key = "filters") { Filters(filter) { filter = it } }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.feature_appflow_empty),
                        style = KptTheme.typography.bodyLarge,
                        color = KptTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = KptTheme.spacing.lg).testTag(AllFeaturesTestTags.EMPTY),
                    )
                }
            }
            shown.forEach { (area, inArea) ->
                item(key = "area:${area.name}") {
                    Text(
                        text = stringResource(area.label).uppercase(),
                        style = KptTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KptTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = KptTheme.spacing.md, start = KptTheme.spacing.xs),
                    )
                }
                item(key = "card:${area.name}") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        inArea.forEachIndexed { index, feature ->
                            if (index > 0) HorizontalDivider(color = KptTheme.colorScheme.outlineVariant)
                            FeatureRow(feature, area.icon, opens[feature.flow.feature])
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(summary: FlowSummary) {
    val c = KptTheme.colorScheme
    AppCard(modifier = Modifier.fillMaxWidth().testTag(AllFeaturesTestTags.SUMMARY)) {
        Column(
            modifier = Modifier.padding(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = c.primary)
                Spacer(Modifier.width(KptTheme.spacing.sm))
                Column {
                    Text(
                        stringResource(Res.string.feature_appflow_summary_title),
                        style = KptTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(Res.string.feature_appflow_summary_total, summary.total),
                        style = KptTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
                Tile(Status.AVAILABLE, summary.available, Modifier.weight(1f))
                Tile(Status.COMING_SOON, summary.comingSoon, Modifier.weight(1f))
                Tile(Status.WEB_APP, summary.webApp, Modifier.weight(1f))
            }
            ShareBar(summary)
        }
    }
}

@Composable
private fun Tile(status: Status, count: Int, modifier: Modifier = Modifier) {
    val colors = status.colors()
    Column(
        modifier = modifier
            .background(colors.container, KptTheme.shapes.medium)
            .padding(KptTheme.spacing.sm + KptTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        Icon(
            status.icon,
            contentDescription = null,
            tint = colors.content,
            modifier = Modifier.size(KptTheme.spacing.md),
        )
        Text(
            count.toString(),
            style = KptTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.content,
        )
        Text(
            stringResource(status.label),
            style = KptTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.content,
            minLines = 2,
            maxLines = 2,
        )
    }
}

/** The share of the role's permissions in each status, as one segmented bar. */
@Composable
private fun ShareBar(summary: FlowSummary) {
    if (summary.total == 0) return
    Row(
        Modifier
            .fillMaxWidth()
            .height(KptTheme.spacing.xs + KptTheme.spacing.xs / 2)
            .background(KptTheme.colorScheme.surfaceVariant, CircleShape),
    ) {
        listOf(
            Status.AVAILABLE to summary.available,
            Status.COMING_SOON to summary.comingSoon,
            Status.WEB_APP to summary.webApp,
        )
            .filter { it.second > 0 }
            .forEach { (status, count) ->
                Box(
                    Modifier
                        .weight(count.toFloat())
                        .fillMaxSize()
                        .background(status.colors().bar, CircleShape),
                )
            }
    }
}

@Composable
private fun Filters(selected: AllFeaturesFilter, onSelect: (AllFeaturesFilter) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
        items(AllFeaturesFilter.entries) { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = { Text(stringResource(filter.label)) },
                modifier = Modifier.testTag(AllFeaturesTestTags.filter(filter)),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeatureRow(feature: VisibleFeature, icon: ImageVector, open: (() -> Unit)?) {
    val c = KptTheme.colorScheme
    val id = feature.flow.feature
    var expanded by rememberSaveable(id.name) { mutableStateOf(false) }
    val muted = feature.available.isEmpty()
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = KptTheme.spacing.xxl)
                .clickable { expanded = !expanded }
                .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm)
                .testTag(AllFeaturesTestTags.feature(id)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm + KptTheme.spacing.xs),
        ) {
            Box(
                Modifier
                    .size(KptTheme.spacing.xl + KptTheme.spacing.xs)
                    .background(if (muted) c.surfaceVariant else c.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (muted) c.onSurfaceVariant else c.onPrimaryContainer,
                    modifier = Modifier.size(KptTheme.spacing.md + KptTheme.spacing.xs),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs)) {
                Text(
                    feature.flow.label?.let { stringResource(it) } ?: feature.flow.serverName,
                    style = KptTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (muted) c.onSurfaceVariant else c.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
                ) {
                    CountPill(Status.AVAILABLE, feature.available.size, AllFeaturesTestTags.available(id))
                    CountPill(Status.COMING_SOON, feature.comingSoon.size, AllFeaturesTestTags.comingSoon(id))
                    CountPill(Status.WEB_APP, feature.webApp.size, AllFeaturesTestTags.webApp(id))
                }
            }
            if (open != null && feature.available.isNotEmpty()) {
                TextButton(onClick = open, modifier = Modifier.testTag(AllFeaturesTestTags.open(id))) {
                    Text(stringResource(Res.string.feature_appflow_open))
                    Spacer(Modifier.width(KptTheme.spacing.xs))
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(KptTheme.spacing.md),
                    )
                }
            }
            Icon(
                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = stringResource(Res.string.feature_appflow_expand),
                tint = c.onSurfaceVariant,
            )
        }
        if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surfaceContainerLow)
                    .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm)
                    .testTag(AllFeaturesTestTags.actions(id)),
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
            ) {
                ActionGroup(Status.AVAILABLE, feature.available)
                ActionGroup(Status.COMING_SOON, feature.comingSoon)
                ActionGroup(Status.WEB_APP, feature.webApp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionGroup(status: Status, actions: List<UserAction>) {
    if (actions.isEmpty()) return
    val colors = status.colors()
    Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs)) {
        Text(
            stringResource(status.label),
            style = KptTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = KptTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
        ) {
            actions.forEach { action ->
                Row(
                    modifier = Modifier
                        .background(colors.container, CircleShape)
                        .padding(horizontal = KptTheme.spacing.sm, vertical = KptTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        status.icon,
                        contentDescription = null,
                        tint = colors.content,
                        modifier = Modifier.size(KptTheme.spacing.sm + KptTheme.spacing.xs),
                    )
                    Spacer(Modifier.width(KptTheme.spacing.xs))
                    Text(
                        stringResource(ACTION_LABELS.getValue(action)),
                        style = KptTheme.typography.labelMedium,
                        color = colors.content,
                    )
                }
            }
        }
    }
}

@Composable
private fun CountPill(status: Status, count: Int, tag: String) {
    if (count == 0) return
    val colors = status.colors()
    Pill(stringResource(status.count, count), colors.container, colors.content, Modifier.testTag(tag))
}

@Composable
private fun Pill(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = KptTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = content,
        maxLines = 1,
        modifier = modifier
            .background(container, CircleShape)
            .padding(horizontal = KptTheme.spacing.sm, vertical = KptTheme.spacing.xs / 2),
    )
}

/** The three things the app can do about a permission the user holds, and how each looks. */
private enum class Status(
    val label: StringResource,
    val count: StringResource,
    val icon: ImageVector,
) {
    AVAILABLE(
        label = Res.string.feature_appflow_available,
        count = Res.string.feature_appflow_available_count,
        icon = Icons.Outlined.CheckCircle,
    ),
    COMING_SOON(
        label = Res.string.feature_appflow_coming_soon,
        count = Res.string.feature_appflow_coming_soon_count,
        icon = Icons.Outlined.Schedule,
    ),
    WEB_APP(
        label = Res.string.feature_appflow_web_app,
        count = Res.string.feature_appflow_web_app_count,
        icon = Icons.Outlined.Language,
    ),
}

private data class StatusColors(val container: Color, val content: Color, val bar: Color)

/** Available = primary (built), coming soon = tertiary (warm), web app = neutral — theme roles only. */
@Composable
private fun Status.colors(): StatusColors {
    val c = KptTheme.colorScheme
    return when (this) {
        Status.AVAILABLE -> StatusColors(c.primaryContainer, c.onPrimaryContainer, c.primary)
        Status.COMING_SOON -> StatusColors(c.tertiaryContainer, c.onTertiaryContainer, c.tertiary)
        Status.WEB_APP -> StatusColors(c.surfaceVariant, c.onSurfaceVariant, c.outline)
    }
}

/** One icon per area, so a long list scans by section. */
private val AppFlowArea.icon: ImageVector
    get() = when (this) {
        AppFlowArea.CLIENTS -> Icons.Outlined.Person
        AppFlowArea.GROUPS -> Icons.Outlined.Groups
        AppFlowArea.LOANS -> Icons.Outlined.AccountBalance
        AppFlowArea.SAVINGS -> Icons.Outlined.Savings
        AppFlowArea.SHARES -> Icons.Outlined.PieChart
        AppFlowArea.COLLECTIONS -> Icons.Outlined.EventNote
        AppFlowArea.RECORDS -> Icons.Outlined.Description
        AppFlowArea.REPORTS -> Icons.Outlined.Assessment
        AppFlowArea.PRODUCTS -> Icons.Outlined.Inventory2
        AppFlowArea.ORGANISATION -> Icons.Outlined.Store
        AppFlowArea.ACCOUNTING -> Icons.Outlined.MenuBook
        AppFlowArea.MESSAGING -> Icons.Outlined.Mail
        AppFlowArea.USERS -> Icons.Outlined.AdminPanelSettings
        AppFlowArea.SYSTEM -> Icons.Outlined.Settings
        AppFlowArea.INTEGRATIONS -> Icons.Outlined.Hub
    }
