/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(ExperimentalUuidApi::class)

package kpt.feature.offlinesync.sync

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kpt.core.base.sync.NotificationContent
import kpt.core.base.sync.UniqueWorkPolicy
import kpt.core.base.sync.WorkConstraints
import kpt.core.base.sync.WorkHandle
import kpt.core.base.sync.WorkMode
import kpt.core.base.sync.WorkNetwork
import kpt.core.base.sync.WorkScheduler
import kpt.core.base.sync.WorkStatus
import kpt.core.data.offline.work.OfflineSyncWorker
import kpt.core.model.offline.RefreshMode
import kpt.core.model.offline.RefreshSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * `DefaultOfflineSyncScheduler` must route every Settings → Offline sync action through the `sync/`
 * [WorkScheduler] façade (never worker-kmp directly), targeting the OfflineSyncWorker with the right
 * unique names, KEEP/UPDATE policy, network + charging constraints, and the refresh-all input.
 */
class DefaultOfflineSyncSchedulerTest {

    private data class UniqueData(
        val workerClassName: String,
        val uniqueName: String,
        val constraints: WorkConstraints,
        val input: Map<String, Any?>,
        val policy: UniqueWorkPolicy,
    )

    private data class PeriodicData(
        val workerClassName: String,
        val uniqueName: String,
        val interval: Duration,
        val constraints: WorkConstraints,
        val input: Map<String, Any?>,
    )

    /** Captures every façade call the scheduler makes. */
    private class FakeWorkScheduler : WorkScheduler {
        val uniqueData = mutableListOf<UniqueData>()
        val periodicData = mutableListOf<PeriodicData>()
        val cancelledTags = mutableListOf<String>()
        private val handle = WorkHandle(id = Uuid.random(), uniqueName = null)

        override suspend fun enqueueUniqueData(
            workerClassName: String,
            uniqueName: String,
            constraints: WorkConstraints,
            input: Map<String, Any?>,
            policy: UniqueWorkPolicy,
            tags: List<String>,
        ): WorkHandle {
            uniqueData += UniqueData(workerClassName, uniqueName, constraints, input, policy)
            return handle
        }

        override suspend fun schedulePeriodicData(
            workerClassName: String,
            uniqueName: String,
            interval: Duration,
            constraints: WorkConstraints,
            input: Map<String, Any?>,
            tags: List<String>,
        ): WorkHandle {
            periodicData += PeriodicData(workerClassName, uniqueName, interval, constraints, input)
            return handle
        }

        override suspend fun cancelWorkByTag(tag: String) {
            cancelledTags += tag
        }

        // Unused by the offline scheduler — the façade's notification + generic-cancel surface.
        override suspend fun enqueueDataSync(mode: WorkMode): WorkHandle = handle
        override suspend fun scheduleNotification(
            content: NotificationContent,
            delay: Duration,
            mode: WorkMode,
            uniqueName: String?,
            tags: List<String>,
        ): WorkHandle = handle
        override fun observeWork(handle: WorkHandle): Flow<WorkStatus> = flowOf(WorkStatus.Pending)
        override suspend fun cancelWork(handle: WorkHandle) = Unit
    }

    @Test
    fun runNow_enqueues_a_unique_keep_connected_run_of_the_offline_worker() = runTest {
        val fake = FakeWorkScheduler()

        DefaultOfflineSyncScheduler(fake).runNow()

        assertEquals(1, fake.uniqueData.size)
        val call = fake.uniqueData.single()
        // the reified overload resolves the worker by its simple name
        assertEquals("OfflineSyncWorker", call.workerClassName)
        assertEquals("kpt.offline-sync", call.uniqueName)
        assertEquals(UniqueWorkPolicy.KEEP, call.policy, "a run in flight drains new work itself")
        assertEquals(WorkNetwork.CONNECTED, call.constraints.network)
    }

    @Test
    fun cancelRun_cancels_the_run_work_by_its_tag() = runTest {
        val fake = FakeWorkScheduler()

        DefaultOfflineSyncScheduler(fake).cancelRun()

        assertEquals(listOf("kpt.offline-sync"), fake.cancelledTags)
    }

    @Test
    fun schedule_manual_cancels_the_periodic_job_and_schedules_nothing() = runTest {
        val fake = FakeWorkScheduler()

        DefaultOfflineSyncScheduler(fake).schedule(RefreshSettings(mode = RefreshMode.MANUAL))

        assertEquals(listOf("kpt.offline-refresh"), fake.cancelledTags)
        assertTrue(fake.periodicData.isEmpty(), "manual refresh schedules no periodic work")
    }

    @Test
    fun schedule_automatic_wifi_and_charging_schedules_an_unmetered_charging_refresh_all() = runTest {
        val fake = FakeWorkScheduler()

        DefaultOfflineSyncScheduler(fake).schedule(
            RefreshSettings(
                mode = RefreshMode.AUTOMATIC,
                intervalHours = 6,
                wifiOnly = true,
                chargingOnly = true,
            ),
        )

        assertEquals(1, fake.periodicData.size)
        val call = fake.periodicData.single()
        assertEquals("OfflineSyncWorker", call.workerClassName)
        assertEquals("kpt.offline-refresh", call.uniqueName)
        assertEquals(6.hours, call.interval)
        assertEquals(WorkNetwork.UNMETERED, call.constraints.network, "wifiOnly maps to UNMETERED")
        assertEquals(true, call.constraints.requiresCharging)
        // the periodic run marks every record for re-download
        assertEquals(true, call.input[OfflineSyncWorker.KEY_REFRESH_ALL])
    }

    @Test
    fun schedule_automatic_without_wifi_only_uses_any_connected_network() = runTest {
        val fake = FakeWorkScheduler()

        DefaultOfflineSyncScheduler(fake).schedule(
            RefreshSettings(mode = RefreshMode.AUTOMATIC, wifiOnly = false),
        )

        assertEquals(WorkNetwork.CONNECTED, fake.periodicData.single().constraints.network)
    }
}
