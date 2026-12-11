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
import kpt.core.base.store.mutation.conflict.ConflictResolution
import kpt.core.data.testing.FakeNetworkMonitor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Changed on the server (D6): the diff, Use server version asks first, Keep mine needs a connection. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConflictViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun showsOnlyTheDifferingFieldOfTheConflict() = runTest {
        val vm = ConflictViewModel("c1", FakeConflictInbox(listOf(conflict("c1"))), FakeNetworkMonitor())
        advanceUntilIdle()

        val diff = assertIs<ConflictDiff.Fields>(vm.stateFlow.value.diff)
        assertEquals(listOf("mobileNo"), diff.fields.map { it.key })
    }

    @Test
    fun useServerVersionAsksFirstThenResolvesAcceptServer() = runTest {
        val inbox = FakeConflictInbox(listOf(conflict("c1")))
        val vm = ConflictViewModel("c1", inbox, FakeNetworkMonitor())
        advanceUntilIdle()

        vm.trySendAction(ConflictAction.AskUseServer)
        advanceUntilIdle()
        assertTrue(vm.stateFlow.value.confirmUseServer)
        assertTrue(inbox.resolved.isEmpty())

        vm.trySendAction(ConflictAction.ConfirmUseServer)
        advanceUntilIdle()
        assertEquals(listOf("c1" to ConflictResolution.ACCEPT_SERVER), inbox.resolved)
        assertNull(vm.stateFlow.value.entry)
    }

    @Test
    fun keepMineResolvesRetryLocalOnlyWhenOnline() = runTest {
        val inbox = FakeConflictInbox(listOf(conflict("c1")))
        val network = FakeNetworkMonitor(online = false)
        val vm = ConflictViewModel("c1", inbox, network)
        advanceUntilIdle()

        vm.trySendAction(ConflictAction.KeepMine)
        advanceUntilIdle()
        assertTrue(inbox.resolved.isEmpty())

        network.online.value = true
        advanceUntilIdle()
        vm.trySendAction(ConflictAction.KeepMine)
        advanceUntilIdle()
        assertEquals(listOf("c1" to ConflictResolution.RETRY_LOCAL), inbox.resolved)
    }
}
