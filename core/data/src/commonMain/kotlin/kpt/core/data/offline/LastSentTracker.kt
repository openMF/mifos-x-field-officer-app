/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.offline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.runningFold
import kpt.core.base.data.annotation.DataProvider
import kpt.core.base.store.infra.DraftInventory
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.datastore.offline.LastSentStore
import kotlin.time.Clock

/**
 * Records when this phone last sent a change (the Sync & offline sheet's "Last sent 10:42", D6).
 *
 * The outbox drops a row from its live feed once it is SUBMITTED, so "sent" is seen as a row that was being sent
 * (RETRYING) and is gone from the next emission. A row discarded while waiting or failed is not a send and does not
 * move the time. Runs app-wide from start, so a send that happens with no screen open is still recorded.
 */
class LastSentTracker(
    private val scope: CoroutineScope,
    private val inventory: DraftInventory,
    private val store: LastSentStore,
    private val nowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    /** The last time a change was sent, epoch millis; null before the first send. */
    val lastSentAtMs: StateFlow<Long?> get() = store.lastSentAtMs

    /** Starts watching the outbox; returns the watching job. */
    fun start(): Job = inventory.observeAll()
        .map { rows -> rows.statuses() }
        .runningFold(Step(emptyMap(), sent = false)) { previous, current ->
            Step(current, sent = previous.rows.sentSince(current))
        }
        .onEach { if (it.sent) store.record(nowMs()) }
        .launchIn(scope)

    private data class Step(val rows: Map<Long, SubmitOutboxStatus>, val sent: Boolean)
}

/** Whether a row that was being sent in this snapshot is gone from [next] — the syncer marked it SUBMITTED. */
internal fun Map<Long, SubmitOutboxStatus>.sentSince(next: Map<Long, SubmitOutboxStatus>): Boolean =
    any { (id, status) -> status == SubmitOutboxStatus.RETRYING && id !in next }

/** Starts the [LastSentTracker] with the app, so a send with no screen open is still recorded. */
@DataProvider(createdAtStart = true)
fun provideLastSentTracker(
    scope: CoroutineScope,
    inventory: DraftInventory,
    store: LastSentStore,
): LastSentTracker = LastSentTracker(scope, inventory, store).also { it.start() }

/** The outbox rows as statuses by id — for [LastSentTracker] and its tests. */
internal fun List<DraftRecord>.statuses(): Map<Long, SubmitOutboxStatus> = associate { it.id to it.status }
