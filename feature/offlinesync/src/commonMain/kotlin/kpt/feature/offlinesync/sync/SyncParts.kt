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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kpt.core.base.store.infra.DraftRecord
import kpt.feature.offlinesync.generated.resources.Res
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_cancel
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_chip_failed
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_chip_sending
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_chip_waiting
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_discard
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_discard_body
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_discard_confirm
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_discard_title
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_more
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_open
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_retry
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_saved_at
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_saved_change
import kpt.feature.offlinesync.ui.relative
import org.jetbrains.compose.resources.stringResource

/**
 * One change kept on the phone (ui.yaml#change_row): type icon, readable title, the server's message or the saved
 * time, a Waiting / Sending / Failed chip, Retry under a failed row, and a menu with Open and Discard….
 *
 * @param record the outbox row
 * @param extras the app's readable title and Open, when it can name the change
 * @param online whether Retry can run
 * @param nowMs now, for the saved time
 * @param onRetry re-queue a failed change
 * @param onDiscard ask before discarding
 */
@Composable
internal fun ChangeRow(
    record: DraftRecord,
    extras: ChangeRowExtras?,
    online: Boolean,
    nowMs: Long,
    onRetry: () -> Unit,
    onDiscard: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val status = record.status.toChangeStatus() ?: return
    val failed = status == ChangeStatus.FAILED
    Column(Modifier.fillMaxWidth().testTag(SyncTestTags.CHANGE_ROW).padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TypeIcon(record, failed)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val fallback = stringResource(Res.string.feature_offlinesync_d6_saved_change, record.formName())
                Text(
                    text = extras?.title ?: fallback,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val message = record.errorMessage
                if (failed && !message.isNullOrBlank()) {
                    Text(message, style = MaterialTheme.typography.bodySmall, color = colors.error)
                } else {
                    Text(
                        stringResource(Res.string.feature_offlinesync_d6_saved_at, relative(record.updatedAtMs, nowMs)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            StatusChip(status)
            RowMenu(onOpen = extras?.onOpen, onDiscard = onDiscard)
        }
        if (failed) {
            TextButton(
                onClick = onRetry,
                enabled = online,
                modifier = Modifier.padding(start = 44.dp).testTag(SyncTestTags.RETRY),
            ) { Text(stringResource(Res.string.feature_offlinesync_d6_retry)) }
        }
    }
}

/** The type icon in a tonal circle — error-tinted on a failed change. */
@Composable
private fun TypeIcon(record: DraftRecord, failed: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(40.dp)
            .background(if (failed) colors.errorContainer else colors.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            record.typeIcon(),
            contentDescription = null,
            tint = if (failed) colors.onErrorContainer else colors.onSecondaryContainer,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** The change's type from its form key: repayment, client, collection, savings, document or a generic edit. */
private fun DraftRecord.typeIcon(): ImageVector {
    val key = formKey.lowercase()
    return when {
        "collect" in key -> Icons.Outlined.Groups
        "repay" in key || "loan" in key -> Icons.Outlined.Payments
        "saving" in key || "deposit" in key -> Icons.Outlined.Savings
        "document" in key -> Icons.Outlined.Description
        "client" in key || "group" in key || "center" in key || "centre" in key -> Icons.Outlined.Person
        else -> Icons.Outlined.EditNote
    }
}

/** Waiting (secondary) · Sending (tertiary) · Failed (error) — the as-built colours, renamed. */
@Composable
internal fun StatusChip(status: ChangeStatus) {
    val colors = MaterialTheme.colorScheme
    val (label, container, content) = when (status) {
        ChangeStatus.WAITING -> Triple(
            Res.string.feature_offlinesync_d6_chip_waiting,
            colors.secondaryContainer,
            colors.onSecondaryContainer,
        )
        ChangeStatus.SENDING -> Triple(
            Res.string.feature_offlinesync_d6_chip_sending,
            colors.tertiaryContainer,
            colors.onTertiaryContainer,
        )
        ChangeStatus.FAILED -> Triple(
            Res.string.feature_offlinesync_d6_chip_failed,
            colors.errorContainer,
            colors.onErrorContainer,
        )
    }
    Text(
        stringResource(label),
        style = MaterialTheme.typography.labelMedium,
        color = content,
        modifier = Modifier.background(container, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun RowMenu(onOpen: (() -> Unit)?, onDiscard: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(Res.string.feature_offlinesync_d6_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (onOpen != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.feature_offlinesync_d6_open)) },
                    onClick = {
                        open = false
                        onOpen()
                    },
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(Res.string.feature_offlinesync_d6_discard),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    open = false
                    onDiscard()
                },
            )
        }
    }
}

/** "Discard this change? It was never sent and can't be recovered." (ui.yaml#discard_dialog). */
@Composable
internal fun DiscardDialog(onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.feature_offlinesync_d6_discard_title)) },
        text = { Text(stringResource(Res.string.feature_offlinesync_d6_discard_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    stringResource(Res.string.feature_offlinesync_d6_discard_confirm),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(Res.string.feature_offlinesync_d6_cancel)) }
        },
    )
}

/** A small section header: label-large, on-surface-variant. */
@Composable
internal fun SyncSectionHeader(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}
