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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kpt.core.base.store.infra.DraftInventory
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.datastore.offline.LastSentStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * "Last sent" (D6): a row that was being sent and is gone was sent; a waiting or failed row that is gone was
 * discarded, which is not a send.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LastSentTrackerTest {

    private class Inventory : DraftInventory {
        val rows = MutableStateFlow<List<DraftRecord>>(emptyList())
        override fun observeAll(): Flow<List<DraftRecord>> = rows
        override suspend fun discard(id: Long) = Unit
        override suspend fun retry(id: Long) = Unit
        override suspend fun pruneExpired() = Unit
    }

    private class Store : LastSentStore {
        override val lastSentAtMs: StateFlow<Long?> = MutableStateFlow(null)
        override fun record(atMs: Long) {
            (lastSentAtMs as MutableStateFlow).value = atMs
        }
    }

    private fun row(id: Long, status: SubmitOutboxStatus) =
        DraftRecord(id, "collect", null, status, createdAtMs = 0, updatedAtMs = 0, errorMessage = null)

    @Test
    fun aRowThatWasBeingSentAndIsGoneWasSent() {
        val before = mapOf(1L to SubmitOutboxStatus.RETRYING, 2L to SubmitOutboxStatus.PENDING)

        assertTrue(before.sentSince(mapOf(2L to SubmitOutboxStatus.PENDING)))
        assertFalse(before.sentSince(before))
    }

    @Test
    fun aDiscardedWaitingOrFailedRowIsNotASend() {
        val before = mapOf(1L to SubmitOutboxStatus.PENDING, 2L to SubmitOutboxStatus.FAILED)

        assertFalse(before.sentSince(emptyMap()))
    }

    @Test
    fun theTrackerRecordsTheTimeOfASendOnly() = runTest {
        val inventory = Inventory()
        val store = Store()
        // The tracker watches the outbox from a background coroutine; drive it on an
        // UnconfinedTestDispatcher so each StateFlow emission is collected eagerly
        // (a backgroundScope collector on the default StandardTestDispatcher is not
        // run by advanceUntilIdle(), so the fold would never see the RETRYING→gone step).
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        val job = LastSentTracker(scope, inventory, store, nowMs = { 42 }).start()
        advanceUntilIdle()

        inventory.rows.value = listOf(row(1, SubmitOutboxStatus.PENDING))
        advanceUntilIdle()
        inventory.rows.value = emptyList()
        advanceUntilIdle()
        assertNull(store.lastSentAtMs.value)

        inventory.rows.value = listOf(row(2, SubmitOutboxStatus.RETRYING))
        advanceUntilIdle()
        inventory.rows.value = emptyList()
        advanceUntilIdle()
        assertEquals(42L, store.lastSentAtMs.value)
        job.cancel()
    }
}
