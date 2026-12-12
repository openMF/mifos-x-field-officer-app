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
import kpt.core.base.store.mutation.conflict.ConflictEntry
import kpt.core.base.store.mutation.conflict.ConflictInbox
import kpt.core.base.store.mutation.conflict.ConflictResolution
import kpt.core.base.ui.viewmodel.BaseViewModel

/**
 * D6 · Changed on the server: one conflict with only the fields that differ, Yours / On the server. Use server version
 * asks first; Keep mine needs a connection (it sends again); Open form shows only when the conflict names a form.
 *
 * @param conflictId the conflict to show (the route argument)
 */
internal class ConflictViewModel(
    private val conflictId: String,
    private val inbox: ConflictInbox,
    networkMonitor: NetworkMonitor,
) : BaseViewModel<ConflictState, ConflictEvent, ConflictAction>(ConflictState()) {

    init {
        combine(inbox.observePending(), networkMonitor.isOnline) { pending, online -> pending to online }
            .onEach { (pending, online) ->
                val entry = pending.firstOrNull { it.id == conflictId }
                updateState {
                    copy(
                        loading = false,
                        entry = entry,
                        diff = entry?.let { conflictDiff(it.localPayloadJson, it.serverPayloadJson) },
                        online = online,
                    )
                }
            }.launchIn(viewModelScope)
    }

    override fun handleAction(action: ConflictAction) {
        when (action) {
            ConflictAction.AskUseServer -> updateState { copy(confirmUseServer = true) }
            ConflictAction.CancelUseServer -> updateState { copy(confirmUseServer = false) }
            ConflictAction.ConfirmUseServer -> resolve(ConflictResolution.ACCEPT_SERVER)
            ConflictAction.KeepMine -> if (state.online) resolve(ConflictResolution.RETRY_LOCAL)
            ConflictAction.OpenForm -> state.entry?.formRoute?.let { sendEvent(ConflictEvent.OpenForm(it)) }
            ConflictAction.Back -> sendEvent(ConflictEvent.Back)
        }
    }

    private fun resolve(resolution: ConflictResolution) {
        updateState { copy(confirmUseServer = false) }
        viewModelScope.launch {
            inbox.resolve(conflictId, resolution)
            sendEvent(ConflictEvent.Back)
        }
    }
}

/**
 * What the Conflict screen renders.
 *
 * @property loading true until the inbox is read
 * @property entry the conflict; null once resolved elsewhere
 * @property diff the differing fields, or summaries
 * @property online whether Keep mine can run
 * @property confirmUseServer the Use server version dialog is open
 */
internal data class ConflictState(
    val loading: Boolean = true,
    val entry: ConflictEntry? = null,
    val diff: ConflictDiff? = null,
    val online: Boolean = true,
    val confirmUseServer: Boolean = false,
)

/** What the Conflict screen's user can do. */
internal sealed interface ConflictAction {
    /** Ask before using the server's version. */
    data object AskUseServer : ConflictAction

    /** Keep the conflict. */
    data object CancelUseServer : ConflictAction

    /** Use the server's version (drop the officer's change). */
    data object ConfirmUseServer : ConflictAction

    /** Send the officer's version again. */
    data object KeepMine : ConflictAction

    /** Open the form named by the conflict. */
    data object OpenForm : ConflictAction

    /** Leave the screen. */
    data object Back : ConflictAction
}

/** Where the Conflict screen leads. */
internal sealed interface ConflictEvent {
    /**
     * The form that can resolve the conflict by hand.
     *
     * @property route the conflict's form route
     */
    data class OpenForm(val route: String) : ConflictEvent

    /** Back (also after resolving). */
    data object Back : ConflictEvent
}
