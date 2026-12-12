/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(io.github.mobilebytelabs.worker.ExperimentalWorkerApi::class)

package kpt.core.data.offline.work

import io.github.mobilebytelabs.worker.CoroutineWorker
import io.github.mobilebytelabs.worker.WorkResult
import io.github.mobilebytelabs.worker.WorkerContext
import kpt.core.data.offline.OfflineSyncRepository

/**
 * The background body of Settings → Offline sync. It survives leaving the screen and process death
 * (the platform re-runs it), and it drains every chosen record waiting for a download — so a record
 * chosen WHILE a job runs is picked up by the same run rather than lost to the KEEP policy.
 *
 * Registered in `cmp-shared/ForkWorkerDeclarations.kt`; its constructor params are Koin-autowired by
 * the worker-kmp codegen, so they stay public types. It is SCHEDULED through the `sync/`
 * `WorkScheduler` façade by `kpt.feature.offlinesync.sync.DefaultOfflineSyncScheduler` — this module
 * only DEFINES the worker; it never touches worker-kmp's `WorkManager` (sync/ already depends on
 * core/data, so core/data cannot depend on sync/).
 */
public class OfflineSyncWorker(
    context: WorkerContext,
    private val repository: OfflineSyncRepository,
) : CoroutineWorker(context) {

    override suspend fun doWork(): WorkResult {
        repository.runPending(refreshAll = inputData.getBoolean(KEY_REFRESH_ALL, false))
        return WorkResult.success()
    }

    /** Input keys of the sync work — public so the scheduler (feature/offlinesync) can set them. */
    public companion object {
        /** When true, the run first marks every chosen record for re-download (the periodic run). */
        public const val KEY_REFRESH_ALL: String = "offline_sync.refresh_all"
    }
}
