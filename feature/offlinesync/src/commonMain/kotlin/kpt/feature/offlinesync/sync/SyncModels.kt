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

import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.model.offline.OfflineRecord
import kpt.core.model.offline.RecordKind
import kpt.core.model.offline.RefreshSettings
import kpt.core.model.offline.SyncJob
import kpt.core.model.offline.SyncJobStatus

/** A change kept on this phone, as the sheet and Sync & drafts show it (ui.yaml#change_row). */
enum class ChangeStatus {
    /** Saved on the phone, waiting to send (PENDING). */
    WAITING,

    /** Being sent right now (RETRYING). */
    SENDING,

    /** The server refused it (FAILED); carries the server's message. */
    FAILED,
}

/** The [ChangeStatus] of an outbox row; null for a SUBMITTED row, which is never listed. */
fun SubmitOutboxStatus.toChangeStatus(): ChangeStatus? = when (this) {
    SubmitOutboxStatus.PENDING -> ChangeStatus.WAITING
    SubmitOutboxStatus.RETRYING -> ChangeStatus.SENDING
    SubmitOutboxStatus.FAILED -> ChangeStatus.FAILED
    // SUBMITTED is never listed; a resume-only DRAFT is a saved form, not a change being synced —
    // the officer resumes it from its own screen (the form's draft banner), not from this list.
    SubmitOutboxStatus.SUBMITTED, SubmitOutboxStatus.DRAFT -> null
}

/**
 * Outbox rows in the order every D6 surface lists them: failed first, then sending, then waiting; newest first within
 * each (business_logic.rules.preview_rows).
 */
fun List<DraftRecord>.inSyncOrder(): List<DraftRecord> =
    mapNotNull { record -> record.status.toChangeStatus()?.let { record to it.rank() } }
        .sortedWith(compareBy<Pair<DraftRecord, Int>> { it.second }.thenByDescending { it.first.updatedAtMs })
        .map { it.first }

private fun ChangeStatus.rank(): Int = when (this) {
    ChangeStatus.FAILED -> 0
    ChangeStatus.SENDING -> 1
    ChangeStatus.WAITING -> 2
}

/** What the sheet's status block says (ui.yaml#sheet_status), in priority order. */
enum class SyncHeadline {
    /** At least one change was refused. */
    FAILED,

    /** No connection. */
    OFFLINE,

    /** A change is being sent. */
    SENDING,

    /** Changes are waiting to send. */
    WAITING,

    /** Nothing is waiting. */
    ALL_SENT,
}

/**
 * The headline for these counts (business_logic.rules.headline_priority). The status block reflects the
 * OUTBOX (upload) only — a running download is NOT a headline state (design: "Everything is sent" shows
 * while a download runs); the download is shown solely in the offline-data card.
 */
fun syncHeadline(failed: Int, online: Boolean, sending: Int, waiting: Int): SyncHeadline = when {
    failed > 0 -> SyncHeadline.FAILED
    !online -> SyncHeadline.OFFLINE
    sending > 0 -> SyncHeadline.SENDING
    waiting > 0 -> SyncHeadline.WAITING
    else -> SyncHeadline.ALL_SENT
}

/**
 * What the phone holds for offline work (ui.yaml#sheet_offline_data).
 *
 * @property centres centres chosen for offline
 * @property groups groups chosen for offline
 * @property clients clients chosen for offline
 * @property lastDownloadMs the newest download of a chosen record; null when nothing was downloaded
 * @property stale whether that download is older than the refresh setting allows
 */
data class OfflineSummary(
    val centres: Int = 0,
    val groups: Int = 0,
    val clients: Int = 0,
    val lastDownloadMs: Long? = null,
    val stale: Boolean = false,
) {
    /** Whether any record is chosen for offline (Download now shows only then). */
    val hasChosen: Boolean get() = centres + groups + clients > 0
}

/** The offline summary of [records] at [nowMs] under [refresh] (business_logic.rules.stale_download). */
fun offlineSummary(records: List<OfflineRecord>, refresh: RefreshSettings, nowMs: Long): OfflineSummary {
    val chosen = records.filter { it.chosen }
    val last = chosen.mapNotNull { it.refreshedAtMs }.maxOrNull()
    return OfflineSummary(
        centres = chosen.count { it.kind == RecordKind.CENTRE },
        groups = chosen.count { it.kind == RecordKind.GROUP },
        clients = chosen.count { it.kind == RecordKind.CLIENT },
        lastDownloadMs = last,
        stale = last != null && nowMs - last > refresh.maxAgeMs,
    )
}

/**
 * A running download (ui.yaml#download_progress).
 *
 * @property done records downloaded
 * @property total records to download
 * @property current what is downloading now, when the engine names it
 */
data class DownloadProgress(val done: Int, val total: Int, val current: String?)

/** The running download in [job]; null when no download runs. */
fun SyncJob?.runningDownload(): DownloadProgress? =
    this?.takeIf { it.status == SyncJobStatus.RUNNING }?.let { DownloadProgress(it.done, it.total, it.currentLabel) }

/**
 * What an app adds to one change row: a readable [title] in place of the raw form key, a [subtitle], and [onOpen] —
 * reopen the form the change came from. Supplied by the navigation registry; null fields keep the defaults.
 */
data class ChangeRowExtras(
    /** Title shown in place of the form key. */
    val title: String? = null,
    /** Subtitle shown under the title. */
    val subtitle: String? = null,
    /** Reopens the form the change came from. */
    val onOpen: (() -> Unit)? = null,
)

/** The form name shown for a change without extras ("Saved change · <form>"): the form key, readable. */
fun DraftRecord.formName(): String = formKey.substringAfterLast('.').substringAfterLast('/')
    .replace('_', ' ').replace('-', ' ').trim()
    .replaceFirstChar { it.uppercase() }
