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

import kpt.core.base.sync.UniqueWorkPolicy
import kpt.core.base.sync.WorkConstraints
import kpt.core.base.sync.WorkNetwork
import kpt.core.base.sync.WorkScheduler
import kpt.core.base.sync.enqueueUniqueData
import kpt.core.base.sync.schedulePeriodicData
import kpt.core.data.offline.OfflineSyncScheduler
import kpt.core.data.offline.work.OfflineSyncWorker
import kpt.core.model.offline.RefreshMode
import kpt.core.model.offline.RefreshSettings
import kotlin.time.Duration.Companion.hours

/**
 * [OfflineSyncScheduler] over the `sync/` [WorkScheduler] façade — the ONLY thing that schedules the
 * [OfflineSyncWorker]. It lives in feature/offlinesync (not core/data) because the façade module
 * sits ABOVE core/data (sync/ already `api`s core/data), and it never imports
 * `io.github.mobilebytelabs.worker.*` — the whole point of routing through the façade.
 *
 * ONE unique run at a time (KEEP — the running job drains new work itself), and ONE unique periodic
 * job for Automatic, UPDATE-d in place when the interval or constraints change, cancelled on Manual.
 */
internal class DefaultOfflineSyncScheduler(
    private val workScheduler: WorkScheduler,
) : OfflineSyncScheduler {

    override suspend fun runNow() {
        workScheduler.enqueueUniqueData<OfflineSyncWorker>(
            uniqueName = RUN_NAME,
            constraints = WorkConstraints(network = WorkNetwork.CONNECTED),
            policy = UniqueWorkPolicy.KEEP,
        )
    }

    override suspend fun cancelRun() {
        workScheduler.cancelWorkByTag(RUN_NAME)
    }

    override suspend fun schedule(settings: RefreshSettings) {
        if (settings.mode == RefreshMode.MANUAL) {
            workScheduler.cancelWorkByTag(PERIODIC_NAME)
            return
        }
        workScheduler.schedulePeriodicData<OfflineSyncWorker>(
            uniqueName = PERIODIC_NAME,
            interval = settings.intervalHours.hours,
            constraints = WorkConstraints(
                network = if (settings.wifiOnly) WorkNetwork.UNMETERED else WorkNetwork.CONNECTED,
                requiresCharging = settings.chargingOnly,
            ),
            input = mapOf(OfflineSyncWorker.KEY_REFRESH_ALL to true),
        )
    }

    private companion object {
        const val RUN_NAME = "kpt.offline-sync"
        const val PERIODIC_NAME = "kpt.offline-refresh"
    }
}
