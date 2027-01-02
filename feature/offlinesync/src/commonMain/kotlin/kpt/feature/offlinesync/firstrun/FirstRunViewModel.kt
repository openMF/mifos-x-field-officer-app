/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.firstrun

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.loadOnce
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.client.ClientRepository
import kpt.core.data.offline.OfflineSyncRepository
import kpt.core.data.session.SessionRepository
import kpt.core.model.client.Client
import kpt.core.model.objects.users.User
import kpt.core.model.offline.RecordKind
import kpt.core.model.offline.SyncJobStatus
import kpt.core.model.offline.SyncTarget

/**
 * Which first-run screen is up: ui.yaml#states first_run / first_run_downloading (paused is [FirstRunState.paused]).
 */
enum class FirstRunStep {
    /** first_run: what will download and how big; nothing downloads until Download now. */
    Offer,

    /** first_run_downloading / first_run_paused. */
    Downloading,
}

/**
 * "Get ready for offline" after a first sign-in (offlineSync first_run mode, D2 FR-OFF-09/10).
 *
 * @property step the offer, or the running download
 * @property office the officer's office, from the session
 * @property clientCount the officer's clients, null while the roster loads
 * @property done clients downloaded so far
 * @property total clients in the job
 * @property online whether there is a connection — without one the download is paused (NFR-OFF-01)
 */
data class FirstRunState(
    val step: FirstRunStep = FirstRunStep.Offer,
    val office: String = "",
    val clientCount: Int? = null,
    val done: Int = 0,
    val total: Int = 0,
    val online: Boolean = true,
) {
    /** The roster is in, so there is something to download. */
    val canDownload: Boolean get() = clientCount != null && clientCount > 0

    /** first_run_paused: the job is running and there is no connection. */
    val paused: Boolean get() = step == FirstRunStep.Downloading && !online && done < total
}

/** What the first-run screen can ask for (ui.yaml#components on_click). */
sealed interface FirstRunAction {
    /** download_now_button. */
    data object Download : FirstRunAction

    /** later_button. */
    data object Later : FirstRunAction

    /** continue_button — the download keeps going in the background. */
    data object Continue : FirstRunAction
}

/** One-shot outcomes. */
sealed interface FirstRunEvent {
    /** Move on to Create a passcode (appLock setup). */
    data object Done : FirstRunEvent
}

/**
 * The first download is the officer's client roster — every client with what is shown on it — queued as ONE
 * background job in the same offline sync the dashboard uses ([OfflineSyncRepository.download]), so it survives the
 * app closing, resumes after a lost connection and shows in Settings › Offline sync afterwards.
 */
class FirstRunViewModel(
    session: SessionRepository,
    clients: ClientRepository,
    private val offline: OfflineSyncRepository,
    network: NetworkMonitor,
) : BaseViewModel<FirstRunState, FirstRunEvent, FirstRunAction>(FirstRunState()) {

    private var roster: List<SyncTarget> = emptyList()

    init {
        viewModelScope.launch {
            // stream-seed: the office name is read once at first-run entry to label the screen
            session.sessionStream(viewModelScope).loadOnce().state
                .filterIsInstance<ScreenState.Content<User>>().collect {
                    mutableStateFlow.value = state.copy(office = it.data.officeName.orEmpty())
                }
        }
        viewModelScope.launch {
            // stream-seed: the download roster is captured once at entry and owned by the sync afterwards
            clients.clientsStream(viewModelScope).loadOnce().state
                .filterIsInstance<ScreenState.Content<List<Client>>>().collect {
                    roster = it.data.map { c -> SyncTarget(RecordKind.CLIENT, c.id, c.displayName.orEmpty()) }
                    mutableStateFlow.value = state.copy(clientCount = roster.size)
                }
        }
        viewModelScope.launch {
            network.isOnline.collect { mutableStateFlow.value = state.copy(online = it) }
        }
        viewModelScope.launch {
            offline.latestJob.collect { job ->
                if (job != null && job.status != SyncJobStatus.CANCELLED && state.step == FirstRunStep.Downloading) {
                    mutableStateFlow.value = state.copy(done = job.done, total = job.total)
                }
            }
        }
    }

    override fun handleAction(action: FirstRunAction) {
        when (action) {
            FirstRunAction.Download -> download()
            FirstRunAction.Later, FirstRunAction.Continue -> sendEvent(FirstRunEvent.Done)
        }
    }

    private fun download() {
        if (!state.canDownload || state.step == FirstRunStep.Downloading) return
        mutableStateFlow.value = state.copy(step = FirstRunStep.Downloading, done = 0, total = roster.size)
        viewModelScope.launch { offline.download(roster) }
    }
}

/**
 * About how much the download takes. Fineract does not say before the download, so it is the roster times the
 * average a client with its loans, savings and photo took in the 2026-10 offline-sync measurements — labelled
 * "About" on screen.
 */
internal fun estimatedBytes(clients: Int): Long = clients * BYTES_PER_CLIENT

/**
 * Whole megabytes from 10 MB ("24 MB"), one decimal below it ("0.2 MB", "8 MB"), so the progress line moves from the
 * first client and nothing downloaded reads "0 MB".
 */
internal fun formatMegabytes(bytes: Long): String {
    if (bytes >= TEN_MB) return "${bytes / BYTES_PER_MB} MB"
    val tenths = (bytes * 10 + BYTES_PER_MB / 2) / BYTES_PER_MB
    return if (tenths % 10 == 0L) "${tenths / 10} MB" else "${tenths / 10}.${tenths % 10} MB"
}

private const val TEN_MB = 10_000_000L

private const val BYTES_PER_CLIENT = 80_000L
private const val BYTES_PER_MB = 1_000_000L
