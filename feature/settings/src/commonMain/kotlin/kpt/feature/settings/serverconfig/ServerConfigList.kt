/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.settings.serverconfig

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.toLocalDateTime
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.LocalFinanceColors
import kpt.core.model.utils.ServerInstance
import kpt.feature.settings.generated.resources.Res
import kpt.feature.settings.generated.resources.feature_settings_server_add
import kpt.feature.settings.generated.resources.feature_settings_server_ago_days
import kpt.feature.settings.generated.resources.feature_settings_server_ago_hours
import kpt.feature.settings.generated.resources.feature_settings_server_ago_minutes
import kpt.feature.settings.generated.resources.feature_settings_server_ago_now
import kpt.feature.settings.generated.resources.feature_settings_server_cd_empty_illustration
import kpt.feature.settings.generated.resources.feature_settings_server_cd_more
import kpt.feature.settings.generated.resources.feature_settings_server_delete
import kpt.feature.settings.generated.resources.feature_settings_server_demo_collapsed
import kpt.feature.settings.generated.resources.feature_settings_server_demo_hint
import kpt.feature.settings.generated.resources.feature_settings_server_demo_title
import kpt.feature.settings.generated.resources.feature_settings_server_edit
import kpt.feature.settings.generated.resources.feature_settings_server_empty
import kpt.feature.settings.generated.resources.feature_settings_server_host_tenant
import kpt.feature.settings.generated.resources.feature_settings_server_in_use
import kpt.feature.settings.generated.resources.feature_settings_server_last_updated
import kpt.feature.settings.generated.resources.feature_settings_server_list_error
import kpt.feature.settings.generated.resources.feature_settings_server_own_empty
import kpt.feature.settings.generated.resources.feature_settings_server_own_empty_body
import kpt.feature.settings.generated.resources.feature_settings_server_retry
import kpt.feature.settings.generated.resources.feature_settings_server_signed_in_as
import kpt.feature.settings.generated.resources.feature_settings_server_tenant_line
import kpt.feature.settings.generated.resources.feature_settings_server_tested_on
import kpt.feature.settings.generated.resources.feature_settings_server_tested_today
import kpt.feature.settings.generated.resources.feature_settings_server_try_as
import kpt.feature.settings.generated.resources.feature_settings_server_use
import kpt.feature.settings.generated.resources.feature_settings_server_your_servers
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** The server lists of the server configuration screen — values from the approved D2a frames. */
/** rounded-md surface-container-low p-4 gap-3: cloud tile, name + "In use" chip, host, tenant, signed in as. */
@Composable
internal fun InUseCard(state: ServerConfigUiState) {
    val inUse = state.inUse ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp)
            .testTag(ServerConfigTestTags.IN_USE),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(
            AppIcons.CloudQueue,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = state.inUseName ?: inUse.endPoint,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                InUseChip()
            }
            Text(
                text = inUse.endPoint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            SmallLine(stringResource(Res.string.feature_settings_server_tenant_line, inUse.tenant))
            state.signedInAs?.let { user ->
                SmallLine(
                    stringResource(Res.string.feature_settings_server_signed_in_as, user),
                    Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** px-2.5 py-0.5 rounded-sm money-in container, label-md. */
@Composable
internal fun InUseChip() {
    val finance = LocalFinanceColors.current
    Text(
        text = stringResource(Res.string.feature_settings_server_in_use),
        style = MaterialTheme.typography.labelMedium,
        color = finance.onMoneyPositive,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(finance.moneyPositiveContainer)
            .padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

/** "Your servers": title-sm label, rows (or the empty illustration), the tonal Add server pill. */
@Composable
internal fun YourServers(state: ServerConfigUiState, onAction: (ServerConfigAction) -> Unit, wide: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(stringResource(Res.string.feature_settings_server_your_servers))
        if (state.own.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(ServerConfigTestTags.OWN_EMPTY),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(
                    painter = painterResource(Res.drawable.feature_settings_server_empty),
                    contentDescription = stringResource(Res.string.feature_settings_server_cd_empty_illustration),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.width(200.dp).height(150.dp).clip(RoundedCornerShape(16.dp)),
                )
                Column(Modifier.widthIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.feature_settings_server_own_empty),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(Res.string.feature_settings_server_own_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (!state.isOffline) AddServerButton(onAction, Modifier.padding(top = 4.dp))
            }
        } else {
            Column {
                state.own.forEach { server -> OwnServerRow(server, state, onAction, wide) }
            }
            if (!state.isOffline) AddServerButton(onAction)
        }
    }
}

/** min-h-[72px] py-2 gap-3: dns tile on surface-container, four lines, Use + ⋮. */
@Composable
internal fun OwnServerRow(
    server: ServerInstance,
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    wide: Boolean,
) {
    var menu by remember { mutableStateOf(false) }
    // lg: the row selects the server into the detail pane (px-3, rounded-DEFAULT, secondary-container/70 when
    // selected, its tile on primary-container); Edit / Delete move to the pane's ⋮.
    val selected = wide && state.form?.editingId == server.id
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .then(
                if (wide) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = SELECTED_ALPHA)
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable(role = Role.Button) { onAction(ServerConfigAction.EditServer(server.id)) }
                        .padding(horizontal = 12.dp)
                } else {
                    Modifier
                },
            )
            .padding(vertical = 8.dp)
            .testTag(ServerConfigTestTags.OWN_ROW),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (selected) {
            IconTile(
                AppIcons.Dns,
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer,
            )
        } else {
            IconTile(
                AppIcons.Dns,
                MaterialTheme.colorScheme.surfaceContainer,
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = server.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = server.config.endPoint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            SmallLine(stringResource(Res.string.feature_settings_server_tenant_line, server.config.tenant))
            server.testedAtMs?.let { SmallLine(testedLine(it)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.isInUse(server)) {
                InUseMark()
            } else {
                UseButton(
                    color = MaterialTheme.colorScheme.primary,
                    enabled = !state.isOffline,
                    onClick = { onAction(ServerConfigAction.Use(server.id)) },
                )
            }
            if (!wide) {
                Box {
                    IconButton(
                        onClick = { menu = true },
                        modifier = Modifier.size(40.dp).testTag(ServerConfigTestTags.OWN_MENU),
                    ) {
                        Icon(
                            AppIcons.MoreVert,
                            contentDescription = stringResource(Res.string.feature_settings_server_cd_more),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.feature_settings_server_edit)) },
                            onClick = {
                                menu = false
                                onAction(ServerConfigAction.EditServer(server.id))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.feature_settings_server_delete)) },
                            enabled = state.canDelete(server),
                            onClick = {
                                menu = false
                                onAction(ServerConfigAction.RequestDelete(server.id))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun testedLine(atMs: Long): String {
    val zone = LocalTestedZone.current
    val at = Instant.fromEpochMilliseconds(atMs).toLocalDateTime(zone)
    val today = LocalTestedNow.current.toLocalDateTime(zone).date
    val time = "${at.hour.toString().padStart(2, '0')}:${at.minute.toString().padStart(2, '0')}"
    return if (at.date == today) {
        stringResource(Res.string.feature_settings_server_tested_today, time)
    } else {
        stringResource(Res.string.feature_settings_server_tested_on, "${at.date} $time")
    }
}

/** w-full h-10 rounded-full secondary-container, add 18dp + label-lg. */
@Composable
internal fun AddServerButton(onAction: (ServerConfigAction) -> Unit, modifier: Modifier = Modifier) {
    PillButton(
        text = stringResource(Res.string.feature_settings_server_add),
        icon = AppIcons.Add,
        onClick = { onAction(ServerConfigAction.AddServer) },
        modifier = modifier.fillMaxWidth().testTag(ServerConfigTestTags.ADD),
    )
}

/** "Try a demo": collapsed to one row while the officer has servers, the quieter list otherwise. */
@Composable
internal fun DemoSection(state: ServerConfigUiState, onAction: (ServerConfigAction) -> Unit, now: Instant) {
    val instances = (state.demo as? ScreenState.Content<List<ServerInstance>>)?.data.orEmpty()
    val failed = state.demo !is ScreenState.Content && state.demo !is ScreenState.Loading
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        if (!state.demoExpanded && !failed) {
            Row(
                modifier = Modifier
                    .padding(top = 8.dp, bottom = 16.dp)
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { onAction(ServerConfigAction.ToggleDemo) }
                    .padding(vertical = 8.dp)
                    .testTag(ServerConfigTestTags.DEMO_HEADER),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionLabel(stringResource(Res.string.feature_settings_server_demo_collapsed, instances.size))
                Icon(AppIcons.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Column
        }
        Column(Modifier.padding(top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = state.own.isNotEmpty(), role = Role.Button) {
                        onAction(ServerConfigAction.ToggleDemo)
                    }
                    .testTag(ServerConfigTestTags.DEMO_HEADER),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionLabel(stringResource(Res.string.feature_settings_server_demo_title), Modifier.weight(1f))
                state.demoUpdatedAt?.takeIf { !failed }?.let { updated ->
                    Text(
                        text = stringResource(Res.string.feature_settings_server_last_updated, ago(updated, now)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag(ServerConfigTestTags.DEMO_UPDATED),
                    )
                }
            }
            if (failed) {
                DemoError(onAction)
                return@Column
            }
            Text(
                text = stringResource(Res.string.feature_settings_server_demo_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.padding(top = 4.dp)) {
                instances.forEachIndexed { index, instance ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                    DemoRow(instance, state, onAction)
                }
            }
        }
    }
}

@Composable
internal fun ago(updated: Instant, now: Instant): String {
    val minutes = (now - updated).inWholeMinutes
    return when {
        minutes < 1 -> stringResource(Res.string.feature_settings_server_ago_now)
        minutes < 60 -> stringResource(Res.string.feature_settings_server_ago_minutes, minutes.toInt())
        minutes < 60 * 24 -> stringResource(Res.string.feature_settings_server_ago_hours, (minutes / 60).toInt())
        else -> stringResource(Res.string.feature_settings_server_ago_days, (minutes / (60 * 24)).toInt())
    }
}

/** A quieter row: 36dp tile, body-md medium name, host · tenant, In use or Use; Try as chips under it (pl-12). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DemoRow(instance: ServerInstance, state: ServerConfigUiState, onAction: (ServerConfigAction) -> Unit) {
    val inUse = state.isInUse(instance)
    // In use: one row, min-h-[60px] py-2 (the 60 includes the padding). Otherwise py-2.5 around a min-h-[60px] row
    // and the chips, gap-2.5.
    Column(
        // One spacing for every demo row: the in-use row has its logins too now, so it needs the same space below.
        modifier = Modifier.padding(vertical = 10.dp).testTag(ServerConfigTestTags.DEMO_ROW),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconTile(
                AppIcons.CloudQueue,
                MaterialTheme.colorScheme.surfaceContainer,
                MaterialTheme.colorScheme.onSurfaceVariant,
                size = 36.dp,
                iconSize = 20.dp,
            )
            Column(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.Button) { onAction(ServerConfigAction.ViewDemo(instance.id)) }
                    .testTag(ServerConfigTestTags.DEMO_DETAILS),
            ) {
                Text(
                    text = instance.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        Res.string.feature_settings_server_host_tenant,
                        instance.config.endPoint,
                        instance.config.tenant,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (inUse) {
                InUseMark()
            } else {
                UseButton(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    enabled = !state.isOffline,
                    onClick = { onAction(ServerConfigAction.Use(instance.id)) },
                )
            }
        }
        // The server in use keeps its logins too: trying it as another user is a change of user, not of server.
        if (instance.demoAccounts.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(start = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                instance.demoAccounts.forEach { account ->
                    TryAsChip(
                        label = stringResource(Res.string.feature_settings_server_try_as, account.role),
                        enabled = !state.isOffline,
                        onClick = { onAction(ServerConfigAction.TryAs(instance.id, account.role)) },
                    )
                }
            }
        }
    }
}

/** h-8 px-3 rounded-sm border outline-variant, label-md on-surface-variant. */
@Composable
internal fun TryAsChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(ServerConfigTestTags.TRY_AS),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else DISABLED_ALPHA),
        )
    }
}

/** check 18dp + "In use" in money-in, label-md. */
@Composable
internal fun InUseMark() {
    val color = LocalFinanceColors.current.moneyPositive
    Row(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(AppIcons.Check, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(
            stringResource(Res.string.feature_settings_server_in_use),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

/** A text button: min-h 48, h-10 px-3, label-lg. */
@Composable
internal fun UseButton(color: Color, enabled: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp).testTag(ServerConfigTestTags.USE),
    ) {
        Text(
            stringResource(Res.string.feature_settings_server_use),
            style = MaterialTheme.typography.labelLarge,
            color = color.copy(alpha = if (enabled) 1f else DISABLED_ALPHA),
        )
    }
}

/** error-container card, 12dp: error icon + text, Retry at the end. */
@Composable
internal fun DemoError(onAction: (ServerConfigAction) -> Unit) {
    Column(
        modifier = Modifier
            .padding(top = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(16.dp)
            .testTag(ServerConfigTestTags.ERROR),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                AppIcons.ErrorOutlined,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(top = 2.dp).size(24.dp),
            )
            Text(
                text = stringResource(Res.string.feature_settings_server_list_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        TextButton(
            onClick = { onAction(ServerConfigAction.RetryDemo) },
            modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp).testTag(ServerConfigTestTags.RETRY),
        ) {
            Text(
                stringResource(Res.string.feature_settings_server_retry),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

private const val SELECTED_ALPHA = 0.7f
