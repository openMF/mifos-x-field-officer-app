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

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.infra.DraftInventory
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.mutation.conflict.ConflictEntry
import kpt.core.base.store.mutation.conflict.ConflictInbox
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.offline.DeviceStorage
import kpt.core.data.offline.OfflineSyncRepository
import kpt.core.data.offline.isLowStorage
import kpt.core.model.offline.OfflineRecord
import kpt.core.model.offline.RefreshSettings
import kpt.core.model.offline.SyncJob
import kotlin.time.Clock

/**
 * D6 · the Sync & offline sheet, opened from Home's sync icon: is everything sent, what is waiting or broken, and is
 * this phone ready to work offline (screens/syncAndDrafts/ui.yaml). Every figure is local and observed — the outbox,
 * the conflict inbox, the offline records and their download, connectivity and "last sent" — so it follows a send or
 * a download as it happens. Sync now and Download hand work to the existing outbox syncer and download engine.
 */
internal class SyncSheetViewModel(
    private val inventory: DraftInventory,
    private val conflicts: ConflictInbox,
    private val offline: OfflineSyncRepository,
    networkMonitor: NetworkMonitor,
    lastSentAtMs: Flow<Long?>,
    private val storage: DeviceStorage,
    private val nowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : BaseViewModel<SyncSheetState, SyncSheetEvent, SyncSheetAction>(SyncSheetState()) {

    init {
        combine(
            combine(inventory.observeAll(), conflicts.observePending(), ::Pair),
            combine(offline.records, offline.latestJob, offline.refresh, ::Triple),
            networkMonitor.isOnline,
            lastSentAtMs,
        ) { (rows, pending), (records, job, refresh), online, sentAt ->
            Snapshot(rows, pending, records, job, refresh, online, sentAt)
        }.onEach { snapshot ->
            val now = nowMs()
            updateState {
                copy(
                    loading = false,
                    rows = snapshot.rows.inSyncOrder(),
                    conflicts = snapshot.conflicts,
                    online = snapshot.online,
                    lastSentMs = snapshot.lastSentMs,
                    offline = offlineSummary(snapshot.records, snapshot.refresh, now),
                    download = snapshot.job.runningDownload(),
                    lowStorage = isLowStorage(storage.freeBytes()),
                    nowMs = now,
                )
            }
        }.launchIn(viewModelScope)
    }

    override fun handleAction(action: SyncSheetAction) {
        handleWork(action)
        handleNavigation(action)
    }

    /** Actions that change the outbox or the download. */
    private fun handleWork(action: SyncSheetAction) {
        when (action) {
            SyncSheetAction.SyncNow -> if (state.online) syncNow()
            is SyncSheetAction.Retry -> if (state.online) launch { inventory.retry(action.id) }
            is SyncSheetAction.AskDiscard -> updateState { copy(discardId = action.id) }
            SyncSheetAction.CancelDiscard -> updateState { copy(discardId = null) }
            SyncSheetAction.ConfirmDiscard -> state.discardId?.let { id ->
                updateState { copy(discardId = null) }
                launch { inventory.discard(id) }
            }
            SyncSheetAction.DownloadNow -> if (state.canDownload) launch { offline.syncNow() }
            SyncSheetAction.CancelDownload -> launch { offline.cancel() }
            else -> Unit
        }
    }

    /** Actions that leave the sheet. */
    private fun handleNavigation(action: SyncSheetAction) {
        when (action) {
            SyncSheetAction.SeeAll -> sendEvent(SyncSheetEvent.OpenDrafts)
            SyncSheetAction.ChooseDownload -> sendEvent(SyncSheetEvent.OpenOfflineSync)
            // Pending conflicts come newest first; Review opens the oldest.
            SyncSheetAction.ReviewConflict -> state.conflicts.lastOrNull()?.let {
                sendEvent(SyncSheetEvent.OpenConflict(it.id))
            }
            SyncSheetAction.Close -> sendEvent(SyncSheetEvent.Close)
            else -> Unit
        }
    }

    /**
     * Sync now (business_logic sync_now): push the OUTBOX — re-queue every failed change so the submit
     * syncer re-attempts it (PENDING changes already send on the online transition). It does NOT trigger
     * an offline DOWNLOAD (that is "Download now"'s job). Then it leaves the sheet for the Sync & drafts
     * screen, where sending is tracked — the sheet is a quick status, the screen is where you watch it.
     */
    private fun syncNow() {
        launch {
            inventory.observeAll().first()
                .filter { it.status == SubmitOutboxStatus.FAILED }
                .forEach { inventory.retry(it.id) }
        }
        sendEvent(SyncSheetEvent.OpenDrafts)
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    private data class Snapshot(
        val rows: List<DraftRecord>,
        val conflicts: List<ConflictEntry>,
        val records: List<OfflineRecord>,
        val job: SyncJob?,
        val refresh: RefreshSettings,
        val online: Boolean,
        val lastSentMs: Long?,
    )
}

/**
 * Everything the Sync & offline sheet renders.
 *
 * @property loading true until the first snapshot
 * @property rows every change kept on the phone, failed first (inSyncOrder)
 * @property conflicts changes also edited on the server, newest first
 * @property online whether the phone has a connection
 * @property lastSentMs the last time a change was sent; null before the first send
 * @property offline what is kept for offline work
 * @property download the running download; null when none runs
 * @property lowStorage free space is under 200 MB
 * @property discardId the change whose discard is being confirmed
 * @property nowMs when the snapshot was taken, for relative times
 */
internal data class SyncSheetState(
    val loading: Boolean = true,
    val rows: List<DraftRecord> = emptyList(),
    val conflicts: List<ConflictEntry> = emptyList(),
    val online: Boolean = true,
    val lastSentMs: Long? = null,
    val offline: OfflineSummary = OfflineSummary(),
    val download: DownloadProgress? = null,
    val lowStorage: Boolean = false,
    val discardId: Long? = null,
    val nowMs: Long = 0,
) {
    private fun count(status: ChangeStatus) = rows.count { it.status.toChangeStatus() == status }

    /** Changes the server refused. */
    val failed: Int get() = count(ChangeStatus.FAILED)

    /** Changes being sent now. */
    val sending: Int get() = count(ChangeStatus.SENDING)

    /** Changes waiting, including those being sent (the headline's "N changes waiting"). */
    val waiting: Int get() = count(ChangeStatus.WAITING) + sending

    /** The status block's headline. */
    val headline: SyncHeadline
        get() = syncHeadline(failed, online, sending, waiting)

    /** The rows the sheet previews: at most three. */
    val preview: List<DraftRecord> get() = rows.take(PREVIEW_ROWS)

    /** What "See all (N)" counts: every change plus every conflict. */
    val total: Int get() = rows.size + conflicts.size

    /** Chosen data is downloaded and still fresh — there is nothing to re-fetch. */
    val offlineUpToDate: Boolean
        get() = offline.hasChosen && offline.lastDownloadMs != null && !offline.stale

    /** Download now is offered: online, records chosen, nothing downloading, and NOT already up to date. */
    val canDownload: Boolean get() = online && offline.hasChosen && download == null && !offlineUpToDate

    /**
     * Sync now is actionable only online AND with at least one change queued to send — pushing an
     * empty outbox does nothing, so the button is disabled when everything is already sent (conflicts
     * are excluded: they need manual resolution, not a push).
     */
    val canSync: Boolean get() = online && rows.isNotEmpty()
}

/** Rows the sheet previews before "See all". */
internal const val PREVIEW_ROWS = 3

/** What the sheet's user can do. */
internal sealed interface SyncSheetAction {
    /** Re-queue failed changes and re-download the chosen records. */
    data object SyncNow : SyncSheetAction

    /**
     * Re-queue one failed change.
     *
     * @property id the outbox row
     */
    data class Retry(val id: Long) : SyncSheetAction

    /**
     * Ask before discarding a change.
     *
     * @property id the outbox row
     */
    data class AskDiscard(val id: Long) : SyncSheetAction

    /** Keep the change. */
    data object CancelDiscard : SyncSheetAction

    /** Discard the change being confirmed. */
    data object ConfirmDiscard : SyncSheetAction

    /** Re-download every chosen record. */
    data object DownloadNow : SyncSheetAction

    /** Stop the running download. */
    data object CancelDownload : SyncSheetAction

    /** Open Sync & drafts. */
    data object SeeAll : SyncSheetAction

    /** Open Download for offline. */
    data object ChooseDownload : SyncSheetAction

    /** Open the oldest conflict. */
    data object ReviewConflict : SyncSheetAction

    /** Close the sheet. */
    data object Close : SyncSheetAction
}

/** Where the sheet leads. */
internal sealed interface SyncSheetEvent {
    /** Sync & drafts. */
    data object OpenDrafts : SyncSheetEvent

    /** Download for offline. */
    data object OpenOfflineSync : SyncSheetEvent

    /**
     * The Conflict screen.
     *
     * @property id the conflict
     */
    data class OpenConflict(val id: String) : SyncSheetEvent

    /** Close the sheet. */
    data object Close : SyncSheetEvent
}
