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
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.submit.SubmitOutboxStatus.FAILED
import kpt.core.base.store.submit.SubmitOutboxStatus.PENDING
import kpt.core.base.store.submit.SubmitOutboxStatus.RETRYING
import kpt.core.data.testing.FakeNetworkMonitor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Sync & drafts (D6): three sections, shimmer then content, empty, Retry only when online, Clear old drafts. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncDraftsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsIntoNeedsAttentionSendingAndSavedOnThisPhone() = runTest {
        val inventory = FakeDraftInventory(
            listOf(change(1, PENDING), change(2, FAILED), change(3, RETRYING), change(4, PENDING)),
        )
        val vm = SyncDraftsViewModel(inventory, FakeConflictInbox(listOf(conflict("c1"))), FakeNetworkMonitor())
        assertTrue(vm.stateFlow.value.loading)
        advanceUntilIdle()

        assertFalse(vm.stateFlow.value.loading)
        assertEquals(listOf(2L), vm.stateFlow.value.failed.map { it.id })
        assertEquals(listOf(3L), vm.stateFlow.value.sending.map { it.id })
        assertEquals(listOf(4L, 1L), vm.stateFlow.value.saved.map { it.id })
        assertEquals(1, vm.stateFlow.value.conflicts.size)
        assertFalse(vm.stateFlow.value.empty)
    }

    @Test
    fun nothingWaitingAndNoConflictsIsEmpty() = runTest {
        val vm = SyncDraftsViewModel(FakeDraftInventory(), FakeConflictInbox(), FakeNetworkMonitor())
        advanceUntilIdle()

        assertTrue(vm.stateFlow.value.empty)
    }

    @Test
    fun retryNeedsAConnectionAndClearOldReachesTheInventory() = runTest {
        val inventory = FakeDraftInventory(listOf(change(2, FAILED)))
        val network = FakeNetworkMonitor(online = false)
        val vm = SyncDraftsViewModel(inventory, FakeConflictInbox(), network)
        advanceUntilIdle()

        vm.trySendAction(SyncDraftsAction.Retry(2))
        vm.trySendAction(SyncDraftsAction.ClearOld)
        advanceUntilIdle()

        assertTrue(inventory.retried.isEmpty())
        assertEquals(1, inventory.pruned)
    }

    @Test
    fun discardOnlyAfterTheConfirmation() = runTest {
        val inventory = FakeDraftInventory(listOf(change(5, PENDING)))
        val vm = SyncDraftsViewModel(inventory, FakeConflictInbox(), FakeNetworkMonitor())
        advanceUntilIdle()

        vm.trySendAction(SyncDraftsAction.AskDiscard(5))
        advanceUntilIdle()
        assertTrue(inventory.discarded.isEmpty())

        vm.trySendAction(SyncDraftsAction.ConfirmDiscard)
        advanceUntilIdle()
        assertEquals(listOf(5L), inventory.discarded)
    }
}
