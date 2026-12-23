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

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.submit.SubmitOutboxStatus.FAILED
import kpt.core.base.store.submit.SubmitOutboxStatus.PENDING
import kpt.core.base.store.submit.SubmitOutboxStatus.RETRYING
import kpt.core.data.offline.LOW_STORAGE_BYTES
import kpt.core.data.testing.FakeNetworkMonitor
import kpt.core.data.testing.FakeOfflineSyncRepository
import kpt.core.model.offline.OfflineRecord
import kpt.core.model.offline.RecordKind
import kpt.core.model.offline.SyncJob
import kpt.core.model.offline.SyncJobStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The Sync & offline sheet (D6): headline, preview rows, Sync now, offline gating, download, low storage. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncSheetViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val centre =
        OfflineRecord(kind = RecordKind.CENTRE, id = 1, name = "Rampur", chosen = true, refreshedAtMs = 0)

    private fun vm(
        inventory: FakeDraftInventory = FakeDraftInventory(),
        inbox: FakeConflictInbox = FakeConflictInbox(),
        offline: FakeOfflineSyncRepository = FakeOfflineSyncRepository(listOf(centre)),
        network: FakeNetworkMonitor = FakeNetworkMonitor(),
        freeBytes: Long? = 10L * LOW_STORAGE_BYTES,
    ) = SyncSheetViewModel(
        inventory = inventory,
        conflicts = inbox,
        offline = offline,
        networkMonitor = network,
        lastSentAtMs = flowOf(0L),
        storage = { freeBytes },
        nowMs = { 60_000 },
    )

    @Test
    fun nothingWaitingIsAllSentWithLastSentAndNoRows() = runTest {
        val vm = vm()
        advanceUntilIdle()

        assertEquals(SyncHeadline.ALL_SENT, vm.stateFlow.value.headline)
        assertEquals(0L, vm.stateFlow.value.lastSentMs)
        assertTrue(vm.stateFlow.value.preview.isEmpty())
        assertEquals(1, vm.stateFlow.value.offline.centres)
    }

    @Test
    fun aFailedChangeLeadsTheHeadlineAndTheRowsAndPreviewStopsAtThree() = runTest {
        val inventory = FakeDraftInventory(
            listOf(change(1, PENDING), change(2, PENDING), change(3, FAILED), change(4, PENDING)),
        )
        val vm = vm(inventory = inventory, inbox = FakeConflictInbox(listOf(conflict("c1"))))
        advanceUntilIdle()

        assertEquals(SyncHeadline.FAILED, vm.stateFlow.value.headline)
        assertEquals(1, vm.stateFlow.value.failed)
        assertEquals(listOf(3L, 4L, 2L), vm.stateFlow.value.preview.map { it.id })
        assertEquals(5, vm.stateFlow.value.total)
    }

    @Test
    fun sendingShowsWhileARowIsBeingSent() = runTest {
        val vm = vm(inventory = FakeDraftInventory(listOf(change(1, RETRYING), change(2, PENDING))))
        advanceUntilIdle()

        assertEquals(SyncHeadline.SENDING, vm.stateFlow.value.headline)
        assertEquals(1, vm.stateFlow.value.sending)
        assertEquals(2, vm.stateFlow.value.waiting)
    }

    @Test
    fun syncNowPushesTheOutboxAndOpensSyncAndDrafts() = runTest {
        val inventory = FakeDraftInventory(listOf(change(1, FAILED), change(2, PENDING), change(3, FAILED)))
        val offline = FakeOfflineSyncRepository(listOf(centre))
        val vm = vm(inventory = inventory, offline = offline)
        advanceUntilIdle()
        val events = mutableListOf<SyncSheetEvent>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.eventFlow.collect { events += it }
        }

        vm.trySendAction(SyncSheetAction.SyncNow)
        advanceUntilIdle()

        // Push the outbox: re-queue the failed rows (the syncer sends them + the pending one).
        assertEquals(listOf(1L, 3L), inventory.retried.sorted())
        assertTrue(inventory.discarded.isEmpty())
        // It does NOT trigger an offline download…
        assertFalse("syncNow" in offline.calls)
        // …it leaves the sheet for the Sync & drafts screen.
        assertEquals(listOf<SyncSheetEvent>(SyncSheetEvent.OpenDrafts), events)
        job.cancel()
    }

    @Test
    fun offlineTheNetworkActionsDoNothing() = runTest {
        val inventory = FakeDraftInventory(listOf(change(1, FAILED)))
        val offline = FakeOfflineSyncRepository(listOf(centre))
        val vm = vm(inventory = inventory, offline = offline, network = FakeNetworkMonitor(online = false))
        advanceUntilIdle()

        vm.trySendAction(SyncSheetAction.SyncNow)
        vm.trySendAction(SyncSheetAction.Retry(1))
        vm.trySendAction(SyncSheetAction.DownloadNow)
        advanceUntilIdle()

        assertTrue(inventory.retried.isEmpty())
        assertTrue(offline.calls.isEmpty())
        assertFalse(vm.stateFlow.value.canDownload)
        assertFalse(vm.stateFlow.value.canSync, "offline there is nothing to push")
    }

    @Test
    fun syncNowIsEnabledOnlineWhenAChangeIsQueued() = runTest {
        val vm = vm(inventory = FakeDraftInventory(listOf(change(1, PENDING))))
        advanceUntilIdle()

        assertTrue(vm.stateFlow.value.canSync)
    }

    @Test
    fun syncNowIsDisabledWhenEverythingIsAlreadySent() = runTest {
        val vm = vm() // empty inventory → ALL_SENT, no rows to push
        advanceUntilIdle()

        assertTrue(vm.stateFlow.value.rows.isEmpty())
        assertFalse(vm.stateFlow.value.canSync, "pushing an empty outbox does nothing")
    }

    @Test
    fun syncNowIsDisabledOfflineEvenWithAQueuedChange() = runTest {
        val vm = vm(
            inventory = FakeDraftInventory(listOf(change(1, PENDING))),
            network = FakeNetworkMonitor(online = false),
        )
        advanceUntilIdle()

        assertFalse(vm.stateFlow.value.canSync)
    }

    @Test
    fun discardAsksFirstAndCancelKeepsTheChange() = runTest {
        val inventory = FakeDraftInventory(listOf(change(7, PENDING)))
        val vm = vm(inventory = inventory)
        advanceUntilIdle()

        vm.trySendAction(SyncSheetAction.AskDiscard(7))
        advanceUntilIdle()
        assertEquals(7L, vm.stateFlow.value.discardId)

        vm.trySendAction(SyncSheetAction.CancelDiscard)
        advanceUntilIdle()
        assertNull(vm.stateFlow.value.discardId)
        assertTrue(inventory.discarded.isEmpty())

        vm.trySendAction(SyncSheetAction.AskDiscard(7))
        vm.trySendAction(SyncSheetAction.ConfirmDiscard)
        advanceUntilIdle()
        assertEquals(listOf(7L), inventory.discarded)
    }

    @Test
    fun aRunningDownloadShowsProgressAndCancelStopsIt() = runTest {
        val job = SyncJob(
            id = 1,
            status = SyncJobStatus.RUNNING,
            targets = emptyList(),
            done = 34,
            total = 120,
            startedAtMs = 0,
        )
        val offline = FakeOfflineSyncRepository(listOf(centre), job = job)
        val vm = vm(offline = offline)
        advanceUntilIdle()

        // A running download does NOT change the status headline (design: it stays the outbox status —
        // here "Everything is sent"); the progress is surfaced only through state.download / the card.
        assertEquals(SyncHeadline.ALL_SENT, vm.stateFlow.value.headline)
        assertEquals(DownloadProgress(34, 120, null), vm.stateFlow.value.download)

        vm.trySendAction(SyncSheetAction.CancelDownload)
        advanceUntilIdle()
        assertTrue("cancel" in offline.calls)
    }

    @Test
    fun freeSpaceUnder200MbShowsTheLowStorageWarning() = runTest {
        val low = vm(freeBytes = LOW_STORAGE_BYTES - 1)
        val unknown = vm(freeBytes = null)
        advanceUntilIdle()

        assertTrue(low.stateFlow.value.lowStorage)
        assertFalse(unknown.stateFlow.value.lowStorage)
    }

    @Test
    fun reviewOpensTheOldestConflict() = runTest {
        val vm = vm(inbox = FakeConflictInbox(listOf(conflict("newest"), conflict("oldest"))))
        advanceUntilIdle()
        val events = mutableListOf<SyncSheetEvent>()
        // Collect on an UnconfinedTestDispatcher so the eventFlow collector is actually live: a
        // backgroundScope collector on the StandardTestDispatcher is not driven by advanceUntilIdle(),
        // so the buffered OpenConflict event would never be observed.
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.eventFlow.collect { events += it }
        }

        vm.trySendAction(SyncSheetAction.ReviewConflict)
        advanceUntilIdle()

        assertEquals(listOf<SyncSheetEvent>(SyncSheetEvent.OpenConflict("oldest")), events)
        collectJob.cancel()
    }

    @Test
    fun syncNowOpensSyncAndDraftsEvenWhenNothingIsPending() = runTest {
        // Everything sent, nothing failed — Sync now still takes the user to Sync & drafts (the acknowledgment
        // is the navigation, not a spinner), rather than looking dead.
        val vm = vm()
        advanceUntilIdle()
        val events = mutableListOf<SyncSheetEvent>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.eventFlow.collect { events += it }
        }

        vm.trySendAction(SyncSheetAction.SyncNow)
        advanceUntilIdle()

        assertEquals(listOf<SyncSheetEvent>(SyncSheetEvent.OpenDrafts), events)
        job.cancel()
    }

    @Test
    fun downloadNowIsDisabledWhenOfflineDataIsAlreadyFresh() = runTest {
        // The default chosen centre was refreshed at 0 and now is 60s — fresh and downloaded, so it is up
        // to date and Download now must NOT re-walk the tree (the "it redownloads again" bug).
        val vm = vm()
        advanceUntilIdle()

        assertTrue(vm.stateFlow.value.offlineUpToDate)
        assertFalse(vm.stateFlow.value.canDownload)
    }
}
