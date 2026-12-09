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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.testing.ExperimentalDataTestingApi
import kpt.core.data.testing.FakeClientRepository
import kpt.core.data.testing.FakeNetworkMonitor
import kpt.core.data.testing.FakeOfflineSyncRepository
import kpt.core.data.testing.FakeSessionRepository
import kpt.core.model.client.Client
import kpt.core.model.objects.users.User
import kpt.core.model.offline.RecordKind
import kpt.core.model.offline.SyncJob
import kpt.core.model.offline.SyncJobStatus
import kpt.core.model.offline.SyncTarget
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** offlineSync first_run (D2, FR-OFF-09/10): the offer, the download and the pause. */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalDataTestingApi::class)
class FirstRunViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val roster = MutableStateFlow<ScreenState<List<Client>>>(ScreenState.Loading)
    private val offline = FakeOfflineSyncRepository()
    private val network = FakeNetworkMonitor(online = true)
    private val officer = User(username = "fieldofficer", isAuthenticated = true, officeName = "CENTRAL")

    private fun TestScope.model() = FirstRunViewModel(
        session = FakeSessionRepository(officer),
        clients = FakeClientRepository(clients = roster),
        offline = offline,
        network = network,
    ).also { runCurrent() }

    private fun clients(n: Int) = (1..n).map { Client(id = it, displayName = "Client $it") }

    @Test
    fun theOfferNamesTheOfficeAndCountsTheRosterOnceItLoads() = runTest(dispatcher) {
        val model = model()
        assertNull(model.stateFlow.value.clientCount, "still loading")
        assertFalse(model.stateFlow.value.canDownload)

        roster.value = ScreenState.Content(clients(312))
        runCurrent()
        val state = model.stateFlow.value
        assertEquals("CENTRAL", state.office)
        assertEquals(312, state.clientCount)
        assertTrue(state.canDownload)
        assertEquals(FirstRunStep.Offer, state.step)
    }

    @Test
    fun downloadNowQueuesEveryClientAsOneBackgroundJob() = runTest(dispatcher) {
        val model = model()
        roster.value = ScreenState.Content(clients(3))
        runCurrent()
        model.trySendAction(FirstRunAction.Download)
        runCurrent()
        assertEquals(listOf("download:CLIENT:1", "download:CLIENT:2", "download:CLIENT:3"), offline.calls)
        assertEquals(FirstRunStep.Downloading, model.stateFlow.value.step)
    }

    @Test
    fun theJobsProgressIsShownAndNoNetworkPausesIt() = runTest(dispatcher) {
        val model = model()
        roster.value = ScreenState.Content(clients(312))
        runCurrent()
        model.trySendAction(FirstRunAction.Download)
        offline.latestJob.value = job(done = 131, total = 312)
        runCurrent()
        assertEquals(131, model.stateFlow.value.done)
        assertEquals(312, model.stateFlow.value.total)
        assertFalse(model.stateFlow.value.paused)

        network.online.value = false
        runCurrent()
        assertTrue(model.stateFlow.value.paused)
    }

    @Test
    fun laterAndContinueBothMoveOnWithoutWaiting() = runTest(dispatcher) {
        val model = model()
        val events = mutableListOf<FirstRunEvent>()
        backgroundScope.launchCollect(model, events)
        model.trySendAction(FirstRunAction.Later)
        runCurrent()
        model.trySendAction(FirstRunAction.Continue)
        runCurrent()
        assertEquals(listOf<FirstRunEvent>(FirstRunEvent.Done, FirstRunEvent.Done), events)
    }

    @Test
    fun theSizeIsAnEstimateFromTheRoster() {
        assertEquals("24 MB", formatMegabytes(estimatedBytes(312)))
        assertEquals("10 MB", formatMegabytes(estimatedBytes(312) * 131 / 312))
        // Device-found 2026-12-09: "0 of 100 clients · 1 MB of 8 MB" before anything had downloaded.
        assertEquals("0 MB", formatMegabytes(estimatedBytes(0)))
        assertEquals("0.2 MB", formatMegabytes(estimatedBytes(3)))
        assertEquals("8 MB", formatMegabytes(estimatedBytes(100)))
    }

    private fun job(done: Int, total: Int) = SyncJob(
        id = 1,
        status = SyncJobStatus.RUNNING,
        targets = (1..total).map { SyncTarget(RecordKind.CLIENT, it, "Client $it") },
        done = done,
        total = total,
        startedAtMs = 0,
    )

    private fun CoroutineScope.launchCollect(model: FirstRunViewModel, into: MutableList<FirstRunEvent>) =
        launch { model.eventFlow.collect { into += it } }
}
