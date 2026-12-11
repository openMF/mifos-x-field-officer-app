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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.mutation.conflict.ConflictEntry
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.designsystem.theme.KptTheme
import kpt.core.base.designsystem.theme.KptTheme as KptBaseTheme

// The Stitch D6 frames' demo data (mockups/syncAndDrafts/stitch). One phone width, one tablet size.
private const val NOW = 1_800_000_000_000L
private const val MINUTE = 60_000L
private const val PHONE_W = 412
private const val PHONE_H = 915
private const val TABLET_W = 1280
private const val TABLET_H = 800

private fun row(id: Long, status: SubmitOutboxStatus, formKey: String, minutesAgo: Long, error: String? = null) =
    DraftRecord(id, formKey, null, status, NOW - minutesAgo * MINUTE, NOW - minutesAgo * MINUTE, error)

private const val REFUSED = "Loan is closed — the server refused this repayment"
private val repayment = row(1, SubmitOutboxStatus.FAILED, "loan_repayment", 4, REFUSED)
private val client = row(2, SubmitOutboxStatus.PENDING, "create_client", 11)
private val collection = row(3, SubmitOutboxStatus.PENDING, "collection_run", 47)
private val titles = mapOf(
    1L to "Repayment · Sunita Devi · ₹500",
    2L to "New client · Rekha Yadav",
    3L to "Collection · Rampur Centre · ₹16,200",
)
private val extras: (DraftRecord) -> ChangeRowExtras? = { titles[it.id]?.let { title -> ChangeRowExtras(title) } }

private val rekha = ConflictEntry(
    id = "c1",
    entity = "clients",
    key = "Rekha Yadav",
    localPayloadJson = """{"mobileNo":"98765 43210","address":"Ward 4, Rampur","dateOfBirth":"12 Mar 1988"}""",
    serverPayloadJson = """{"mobileNo":"91234 56780","address":"Ward 7, Rampur","dateOfBirth":"21 Mar 1988"}""",
    formRoute = "client/edit",
    recordedAtMs = NOW - 95 * MINUTE,
)

private val sent = SyncSheetState(
    loading = false,
    lastSentMs = NOW - 18 * MINUTE,
    offline = OfflineSummary(centres = 12, groups = 48, clients = 310, lastDownloadMs = NOW - 150 * MINUTE),
    nowMs = NOW,
)

@Composable
private fun Theme(content: @Composable () -> Unit) = KptTheme(darkTheme = false) {
    Surface(color = KptBaseTheme.colorScheme.background, content = content)
}

/** The sheet over a dimmed backdrop, as the navigation dialog shows it. */
@Composable
private fun Sheet(state: SyncSheetState) = Theme {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f))) {
        SyncSheetFrame(onDismiss = {}) { SyncSheetContent(state = state, extras = extras, onAction = {}) }
    }
}

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncSheetAllSentPreview() = Sheet(sent)

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncSheetWaitingPreview() = Sheet(sent.copy(rows = listOf(client, collection)))

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncSheetFailedPreview() =
    Sheet(sent.copy(rows = listOf(repayment, client, collection), conflicts = listOf(rekha)))

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncSheetSendingPreview() = Sheet(
    sent.copy(rows = listOf(client.copy(status = SubmitOutboxStatus.RETRYING), collection)),
)

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncSheetOfflinePreview() = Sheet(sent.copy(online = false, rows = listOf(client, collection)))

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncSheetDownloadingPreview() =
    Sheet(sent.copy(download = DownloadProgress(34, 120, "Rampur Centre · clients")))

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncSheetLowStoragePreview() = Sheet(sent.copy(lowStorage = true))

@Preview(widthDp = TABLET_W, heightDp = TABLET_H)
@Composable
internal fun SyncSheetTabletPreview() =
    Sheet(sent.copy(rows = listOf(repayment, client, collection), conflicts = listOf(rekha)))

private val drafts = SyncDraftsState(
    loading = false,
    rows = listOf(repayment, client.copy(status = SubmitOutboxStatus.RETRYING), collection),
    conflicts = listOf(rekha),
)

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncDraftsContentPreview() = Theme { SyncDraftsContent(drafts, extras, onAction = {}, nowMs = NOW) }

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncDraftsLoadingPreview() =
    Theme { SyncDraftsContent(SyncDraftsState(), extras, onAction = {}, nowMs = NOW) }

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun SyncDraftsEmptyPreview() =
    Theme { SyncDraftsContent(SyncDraftsState(loading = false), extras, onAction = {}, nowMs = NOW) }

@Preview(widthDp = TABLET_W, heightDp = TABLET_H)
@Composable
internal fun SyncDraftsTabletPreview() = Theme { SyncDraftsContent(drafts, extras, onAction = {}, nowMs = NOW) }

private val conflictState = ConflictState(
    loading = false,
    entry = rekha,
    diff = conflictDiff(rekha.localPayloadJson, rekha.serverPayloadJson),
)

@Preview(widthDp = PHONE_W, heightDp = PHONE_H)
@Composable
internal fun ConflictPhonePreview() = Theme { ConflictContent(conflictState, onAction = {}, nowMs = NOW) }

@Preview(widthDp = TABLET_W, heightDp = TABLET_H)
@Composable
internal fun ConflictTabletPreview() = Theme { ConflictContent(conflictState, onAction = {}, nowMs = NOW) }
