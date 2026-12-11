/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.sync

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.SdCardAlert
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.store.infra.DraftRecord
import kpt.feature.offlinesync.generated.resources.Res
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_cancel
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_choose
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_close
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_conflicts_row
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_download_now
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_downloading
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_last_download
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_last_sent
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_low_storage
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_no_connection
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_nothing_offline
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_offline_header
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_ready_offline
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_review
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_see_all
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_send_by_themselves
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_sending_button
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_sheet_title
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_stale
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_status_all_sent
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_status_failed
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_status_offline
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_status_offline_body
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_status_sending
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_status_waiting
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_sync_now
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_waiting_header
import kpt.feature.offlinesync.ui.relative
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** From this width the sheet is a side sheet (ui.yaml#sync_sheet.layout.medium_expanded). */
private val SIDE_SHEET_FROM = 600.dp

/** The side sheet's width on tablet and wide. */
private val SIDE_SHEET_WIDTH = 400.dp

/**
 * The Sync & offline sheet over Home (D6): a bottom sheet on phones, a 400dp end side sheet from 600dp. The scrim
 * closes it.
 *
 * @param extras the app's readable title and Open for a change
 * @param onClose close the sheet
 * @param onOpenDrafts open Sync & drafts
 * @param onOpenOfflineSync open Download for offline
 * @param onOpenConflict open a conflict
 */
@Composable
internal fun SyncSheet(
    extras: (DraftRecord) -> ChangeRowExtras?,
    onClose: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenOfflineSync: () -> Unit,
    onOpenConflict: (String) -> Unit,
    viewModel: SyncSheetViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                SyncSheetEvent.Close -> onClose()
                SyncSheetEvent.OpenDrafts -> onOpenDrafts()
                SyncSheetEvent.OpenOfflineSync -> onOpenOfflineSync()
                is SyncSheetEvent.OpenConflict -> onOpenConflict(event.id)
            }
        }
    }
    SyncSheetFrame(onDismiss = { viewModel.trySendAction(SyncSheetAction.Close) }) {
        SyncSheetContent(state = state, extras = extras, onAction = viewModel::trySendAction)
    }
    state.discardId?.let {
        DiscardDialog(
            onConfirm = { viewModel.trySendAction(SyncSheetAction.ConfirmDiscard) },
            onCancel = { viewModel.trySendAction(SyncSheetAction.CancelDiscard) },
        )
    }
}

/** The scrim and the sheet surface: bottom on phones, end side sheet from [SIDE_SHEET_FROM]. */
@Composable
internal fun SyncSheetFrame(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // The navigation dialog dims what is behind it; this area only catches the tap that closes the sheet.
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
    ) {
        val side = maxWidth >= SIDE_SHEET_FROM
        val surface = Modifier
            .clip(if (side) SideShape else BottomShape)
            .background(colors.surface)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .testTag(SyncTestTags.SHEET)
        if (side) {
            Box(surface.align(Alignment.CenterEnd).width(SIDE_SHEET_WIDTH).fillMaxHeight()) { content() }
        } else {
            Box(surface.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = maxHeight * SHEET_MAX)) {
                content()
            }
        }
    }
}

private val BottomShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val SideShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
private const val SHEET_MAX = 0.9f

/** The sheet's sections (ui.yaml state_detail sheet_*). */
@Composable
internal fun SyncSheetContent(
    state: SyncSheetState,
    extras: (DraftRecord) -> ChangeRowExtras?,
    onAction: (SyncSheetAction) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SheetTitle(onClose = { onAction(SyncSheetAction.Close) })
        if (state.lowStorage) LowStorageBanner()
        StatusBlock(state, onSyncNow = { onAction(SyncSheetAction.SyncNow) })
        if (state.preview.isNotEmpty() || state.conflicts.isNotEmpty()) {
            WaitingSection(state, extras, onAction)
        }
        OfflineDataCard(state, onAction)
    }
}

@Composable
private fun SheetTitle(onClose: () -> Unit) {
    Column {
        Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
            val handle = MaterialTheme.colorScheme.outlineVariant
            Box(Modifier.size(width = 32.dp, height = 4.dp).clip(CircleShape).background(handle))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.feature_offlinesync_d6_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.feature_offlinesync_d6_close))
            }
        }
    }
}

@Composable
private fun LowStorageBanner() {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.tertiaryContainer)
            .padding(12.dp)
            .testTag(SyncTestTags.LOW_STORAGE),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.SdCardAlert, contentDescription = null, tint = colors.onTertiaryContainer)
        Text(
            stringResource(Res.string.feature_offlinesync_d6_low_storage),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onTertiaryContainer,
        )
    }
}

/** Status icon, headline, one supporting line, then Sync now (ui.yaml#sheet_status + #sheet_sync_now). */
@Composable
private fun StatusBlock(state: SyncSheetState, onSyncNow: () -> Unit) {
    val (icon, container, content) = statusIcon(state.headline)
    Column(Modifier.fillMaxWidth().testTag(SyncTestTags.STATUS), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = content)
            }
            Column(Modifier.weight(1f)) {
                Text(headlineText(state), style = MaterialTheme.typography.titleMedium)
                supportingText(state)?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        val busy = state.headline == SyncHeadline.SENDING
        Button(
            onClick = onSyncNow,
            // Online AND something queued (state.canSync) — pushing an empty outbox does nothing.
            enabled = state.canSync && !busy,
            modifier = Modifier.fillMaxWidth().testTag(SyncTestTags.SYNC_NOW),
        ) {
            if (busy) {
                CircularProgressIndicator(
                    Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current,
                )
                Spacer(Modifier.width(8.dp))
            }
            val label = if (busy) {
                Res.string.feature_offlinesync_d6_sending_button
            } else {
                Res.string.feature_offlinesync_d6_sync_now
            }
            Text(stringResource(label))
        }
        if (!state.online) {
            Text(
                stringResource(Res.string.feature_offlinesync_d6_no_connection),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun statusIcon(headline: SyncHeadline): Triple<ImageVector, Color, Color> {
    val c = MaterialTheme.colorScheme
    return when (headline) {
        SyncHeadline.FAILED -> Triple(Icons.Outlined.ErrorOutline, c.errorContainer, c.onErrorContainer)
        SyncHeadline.OFFLINE -> Triple(Icons.Outlined.CloudOff, c.tertiaryContainer, c.onTertiaryContainer)
        SyncHeadline.SENDING, SyncHeadline.WAITING ->
            Triple(Icons.Outlined.CloudUpload, c.secondaryContainer, c.onSecondaryContainer)
        SyncHeadline.ALL_SENT -> Triple(Icons.Outlined.CloudDone, c.secondaryContainer, c.onSecondaryContainer)
    }
}

@Composable
private fun headlineText(state: SyncSheetState): String = when (state.headline) {
    SyncHeadline.FAILED ->
        pluralStringResource(Res.plurals.feature_offlinesync_d6_status_failed, state.failed, state.failed)
    SyncHeadline.OFFLINE -> stringResource(Res.string.feature_offlinesync_d6_status_offline)
    SyncHeadline.SENDING -> stringResource(
        Res.string.feature_offlinesync_d6_status_sending,
        state.waiting - state.rows.count { it.status.toChangeStatus() == ChangeStatus.WAITING },
        state.waiting,
    )
    SyncHeadline.WAITING ->
        pluralStringResource(Res.plurals.feature_offlinesync_d6_status_waiting, state.waiting, state.waiting)
    SyncHeadline.ALL_SENT -> stringResource(Res.string.feature_offlinesync_d6_status_all_sent)
}

@Composable
private fun supportingText(state: SyncSheetState): String? = when {
    state.headline == SyncHeadline.OFFLINE -> stringResource(Res.string.feature_offlinesync_d6_status_offline_body)
    state.lastSentMs != null ->
        stringResource(Res.string.feature_offlinesync_d6_last_sent, relative(state.lastSentMs, state.nowMs))
    state.headline == SyncHeadline.WAITING -> stringResource(Res.string.feature_offlinesync_d6_send_by_themselves)
    else -> null
}

/** Up to three changes, the conflicts row and See all (ui.yaml#sheet_waiting_rows). */
@Composable
private fun WaitingSection(
    state: SyncSheetState,
    extras: (DraftRecord) -> ChangeRowExtras?,
    onAction: (SyncSheetAction) -> Unit,
) {
    Column(Modifier.fillMaxWidth().testTag(SyncTestTags.ROWS)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SyncSectionHeader(stringResource(Res.string.feature_offlinesync_d6_waiting_header), Modifier.weight(1f))
            TextButton(
                onClick = { onAction(SyncSheetAction.SeeAll) },
                modifier = Modifier.testTag(SyncTestTags.SEE_ALL),
            ) { Text(stringResource(Res.string.feature_offlinesync_d6_see_all, state.total)) }
        }
        state.preview.forEachIndexed { index, record ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ChangeRow(
                record = record,
                extras = extras(record),
                online = state.online,
                nowMs = state.nowMs,
                onRetry = { onAction(SyncSheetAction.Retry(record.id)) },
                onDiscard = { onAction(SyncSheetAction.AskDiscard(record.id)) },
            )
        }
        if (state.conflicts.isNotEmpty()) {
            ConflictsRow(state.conflicts.size) { onAction(SyncSheetAction.ReviewConflict) }
        }
    }
}

@Composable
private fun ConflictsRow(count: Int, onReview: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(SyncTestTags.CONFLICTS),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(colors.tertiaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.SyncProblem, contentDescription = null, tint = colors.onTertiaryContainer)
        }
        Text(
            pluralStringResource(Res.plurals.feature_offlinesync_d6_conflicts_row, count, count),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onReview) { Text(stringResource(Res.string.feature_offlinesync_d6_review)) }
    }
}

/** Ready offline, last download (stale note), Download now / progress + Cancel, Choose (ui.yaml#sheet_offline_data). */
@Composable
private fun OfflineDataCard(state: SyncSheetState, onAction: (SyncSheetAction) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val summary = state.offline
    Column(Modifier.fillMaxWidth().testTag(SyncTestTags.OFFLINE_DATA)) {
        SyncSectionHeader(stringResource(Res.string.feature_offlinesync_d6_offline_header))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surfaceContainer).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // A running download OWNS the card (design: just the progress + Cancel, no summary or Choose);
            // otherwise the card shows what is ready offline (or the empty note) plus Download now / Choose.
            val download = state.download
            if (download != null) {
                DownloadProgressRow(download) { onAction(SyncSheetAction.CancelDownload) }
            } else {
                if (summary.hasChosen) {
                    Text(
                        stringResource(
                            Res.string.feature_offlinesync_d6_ready_offline,
                            summary.centres,
                            summary.groups,
                            summary.clients,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    summary.lastDownloadMs?.let { last ->
                        val line = if (summary.stale) {
                            Res.string.feature_offlinesync_d6_stale
                        } else {
                            Res.string.feature_offlinesync_d6_last_download
                        }
                        Text(
                            stringResource(line, relative(last, state.nowMs)),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (summary.stale) colors.error else colors.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = { onAction(SyncSheetAction.DownloadNow) },
                        enabled = state.canDownload,
                        modifier = Modifier.fillMaxWidth().testTag(SyncTestTags.DOWNLOAD_NOW),
                    ) { Text(stringResource(Res.string.feature_offlinesync_d6_download_now)) }
                } else {
                    Text(
                        stringResource(Res.string.feature_offlinesync_d6_nothing_offline),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                TextButton(
                    onClick = { onAction(SyncSheetAction.ChooseDownload) },
                    modifier = Modifier.align(Alignment.CenterHorizontally).testTag(SyncTestTags.CHOOSE),
                ) { Text(stringResource(Res.string.feature_offlinesync_d6_choose)) }
            }
        }
    }
}

@Composable
private fun DownloadProgressRow(download: DownloadProgress, onCancel: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(Res.string.feature_offlinesync_d6_downloading, download.done, download.total),
            style = MaterialTheme.typography.bodyMedium,
        )
        LinearProgressIndicator(
            progress = { if (download.total > 0) download.done.toFloat() / download.total else 0f },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                download.current.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onCancel) { Text(stringResource(Res.string.feature_offlinesync_d6_cancel)) }
        }
    }
}
