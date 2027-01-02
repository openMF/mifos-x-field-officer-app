/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(ExperimentalUuidApi::class, ExperimentalCoroutinesApi::class)

package kpt.core.base.sync.infra

import io.github.mobilebytelabs.worker.ExistingPeriodicWorkPolicy
import io.github.mobilebytelabs.worker.ExistingWorkPolicy
import io.github.mobilebytelabs.worker.OneTimeWorkRequest
import io.github.mobilebytelabs.worker.PeriodicWorkRequest
import io.github.mobilebytelabs.worker.WorkInfo
import io.github.mobilebytelabs.worker.WorkManager
import io.github.mobilebytelabs.worker.registry.workerRegistry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kpt.core.base.sync.SYNC_TAG
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * `DefaultSyncManager` is a thin façade over worker-kmp's tag API, and it is PLURAL — it operates on the
 * whole `SYNC_TAG` worker group, never a single worker. These tests pin the two delegations: `isSyncing`
 * observes active work under [SYNC_TAG], and `requestSync()` enqueues every worker the registry carries
 * under [SYNC_TAG].
 */
class DefaultSyncManagerTest {

    /** Records the tag `isSyncing` observes + the unique names `requestSync` enqueues. */
    private class FakeWorkManager(private val activeByTag: List<WorkInfo>) : WorkManager {
        var observedTag: String? = null
        val enqueuedUniqueNames = mutableListOf<String>()
        private val fixedId = Uuid.random()

        override fun getWorkInfosByTag(tag: String): Flow<List<WorkInfo>> {
            observedTag = tag
            return flowOf(activeByTag)
        }

        override suspend fun enqueueUniqueWork(
            uniqueWorkName: String,
            existingWorkPolicy: ExistingWorkPolicy,
            request: OneTimeWorkRequest,
        ): Uuid {
            enqueuedUniqueNames += uniqueWorkName
            return fixedId
        }

        override suspend fun enqueue(request: OneTimeWorkRequest): Uuid = fixedId
        override suspend fun enqueueUniquePeriodicWork(
            uniqueWorkName: String,
            existingPeriodicWorkPolicy: ExistingPeriodicWorkPolicy,
            request: PeriodicWorkRequest,
        ): Uuid = fixedId
        override suspend fun cancelWorkById(id: Uuid) = Unit
        override suspend fun cancelAllWorkByTag(tag: String) = Unit
        override fun getWorkInfosForUniqueWorkFlow(uniqueWorkName: String): Flow<List<WorkInfo>> = flowOf(emptyList())
        override suspend fun getWorkInfoById(id: Uuid): WorkInfo? = null
    }

    private fun workInfo(state: WorkInfo.State) =
        WorkInfo(id = Uuid.random(), state = state, tags = setOf(SYNC_TAG), runAttemptCount = 0)

    @Test
    fun isSyncing_reflects_active_work_under_the_sync_tag() = runTest {
        val wm = FakeWorkManager(activeByTag = listOf(workInfo(WorkInfo.State.RUNNING)))
        val manager = DefaultSyncManager(wm, workerRegistry { }, this)

        val syncing = manager.isSyncing.first()

        assertTrue(syncing, "isSyncing must be true while a SYNC_TAG worker is active")
        assertEquals(SYNC_TAG, wm.observedTag, "isSyncing must observe the SYNC_TAG group, not some other tag")
    }

    @Test
    fun requestSync_enqueues_every_worker_registered_under_the_sync_tag() = runTest {
        val wm = FakeWorkManager(activeByTag = emptyList())
        // Two sync workers + one unrelated — requestSync must enqueue ONLY the two tagged "sync".
        val registry = workerRegistry {
            registerTags("CurrencySyncWorker", setOf(SYNC_TAG))
            registerTags("MacroSyncWorker", setOf(SYNC_TAG))
            registerTags("NotificationWorker", setOf("notification"))
        }
        val manager = DefaultSyncManager(wm, registry, this)

        manager.requestSync()
        advanceUntilIdle()

        assertEquals(
            listOf("CurrencySyncWorker", "MacroSyncWorker"),
            wm.enqueuedUniqueNames.sorted(),
            "requestSync must enqueue exactly the SYNC_TAG-tagged workers (plural), not untagged ones",
        )
    }
}
