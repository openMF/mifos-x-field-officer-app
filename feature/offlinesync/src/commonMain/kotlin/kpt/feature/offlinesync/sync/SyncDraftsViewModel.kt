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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.infra.DraftInventory
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.mutation.conflict.ConflictEntry
import kpt.core.base.store.mutation.conflict.ConflictInbox
import kpt.core.base.ui.viewmodel.BaseViewModel

/**
 * D6 · Sync & drafts: every change kept on this phone in three sections — Needs attention (conflicts, then failed),
 * Sending, Saved on this phone — with Retry on failed rows, Discard after a confirmation, and Clear old drafts. The
 * fork's screen over the same core-base outbox and conflict inbox the template's Settings screen reads.
 */
internal class SyncDraftsViewModel(
    private val inventory: DraftInventory,
    conflicts: ConflictInbox,
    networkMonitor: NetworkMonitor,
) : BaseViewModel<SyncDraftsState, SyncDraftsEvent, SyncDraftsAction>(SyncDraftsState()) {

    init {
        combine(inventory.observeAll(), conflicts.observePending(), networkMonitor.isOnline) { rows, pending, online ->
            Triple(rows, pending, online)
        }.onEach { (rows, pending, online) ->
            updateState { copy(loading = false, rows = rows.inSyncOrder(), conflicts = pending, online = online) }
        }.launchIn(viewModelScope)
    }

    override fun handleAction(action: SyncDraftsAction) {
        when (action) {
            is SyncDraftsAction.Retry -> if (state.online) launch { inventory.retry(action.id) }
            is SyncDraftsAction.AskDiscard -> updateState { copy(discardId = action.id) }
            SyncDraftsAction.CancelDiscard -> updateState { copy(discardId = null) }
            SyncDraftsAction.ConfirmDiscard -> state.discardId?.let { id ->
                updateState { copy(discardId = null) }
                launch { inventory.discard(id) }
            }
            SyncDraftsAction.ClearOld -> launch { inventory.pruneExpired() }
            is SyncDraftsAction.OpenConflict -> sendEvent(SyncDraftsEvent.OpenConflict(action.id))
            SyncDraftsAction.Back -> sendEvent(SyncDraftsEvent.Back)
        }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}

/**
 * Everything Sync & drafts renders.
 *
 * @property loading true until the first outbox emission (screen-shaped shimmer)
 * @property rows every change, failed first (inSyncOrder)
 * @property conflicts changes also edited on the server
 * @property online whether Retry can run
 * @property discardId the change whose discard is being confirmed
 */
internal data class SyncDraftsState(
    val loading: Boolean = true,
    val rows: List<DraftRecord> = emptyList(),
    val conflicts: List<ConflictEntry> = emptyList(),
    val online: Boolean = true,
    val discardId: Long? = null,
) {
    private fun withStatus(status: ChangeStatus) = rows.filter { it.status.toChangeStatus() == status }

    /** Needs attention · N: failed rows (conflicts are listed above them). */
    val failed: List<DraftRecord> get() = withStatus(ChangeStatus.FAILED)

    /** Sending · N. */
    val sending: List<DraftRecord> get() = withStatus(ChangeStatus.SENDING)

    /** Saved on this phone · N. */
    val saved: List<DraftRecord> get() = withStatus(ChangeStatus.WAITING)

    /** Nothing waiting and no conflicts. */
    val empty: Boolean get() = !loading && rows.isEmpty() && conflicts.isEmpty()
}

/** What Sync & drafts' user can do. */
internal sealed interface SyncDraftsAction {
    /**
     * Re-queue a failed change.
     *
     * @property id the outbox row
     */
    data class Retry(val id: Long) : SyncDraftsAction

    /**
     * Ask before discarding a change.
     *
     * @property id the outbox row
     */
    data class AskDiscard(val id: Long) : SyncDraftsAction

    /** Keep the change. */
    data object CancelDiscard : SyncDraftsAction

    /** Discard the change being confirmed. */
    data object ConfirmDiscard : SyncDraftsAction

    /** Delete sent and failed drafts past the retention window. */
    data object ClearOld : SyncDraftsAction

    /**
     * Open a conflict.
     *
     * @property id the conflict
     */
    data class OpenConflict(val id: String) : SyncDraftsAction

    /** Leave the screen. */
    data object Back : SyncDraftsAction
}

/** Where Sync & drafts leads. */
internal sealed interface SyncDraftsEvent {
    /**
     * The Conflict screen.
     *
     * @property id the conflict
     */
    data class OpenConflict(val id: String) : SyncDraftsEvent

    /** Back. */
    data object Back : SyncDraftsEvent
}
