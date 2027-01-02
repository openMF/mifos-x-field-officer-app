/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.sync.infra

import io.github.mobilebytelabs.worker.WorkManager
import io.github.mobilebytelabs.worker.enqueueAllByTag
import io.github.mobilebytelabs.worker.isAnyWorkActiveByTag
import io.github.mobilebytelabs.worker.registry.WorkerRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kpt.core.base.sync.SYNC_TAG

/**
 * The one commonMain [SyncManager] — a thin template-owned façade over worker-kmp's tag API, bound once
 * in [kpt.core.base.sync.di.SyncModule]. No per-platform actuals, and — crucially — **plural**: it knows
 * nothing about any specific worker. It operates on the group of workers carrying the [SYNC_TAG] tag, so a
 * fork can have ANY NUMBER of sync workers (each registered with `tags = [SYNC_TAG]`) and this one façade
 * covers them all.
 *
 * - [isSyncing] = [WorkManager.isAnyWorkActiveByTag] for [SYNC_TAG] — true while ANY `sync`-tagged worker is
 *   enqueued/running, so the global "Refreshing…" affordance reflects every sync at once.
 * - [requestSync] = [WorkManager.enqueueAllByTag] for [SYNC_TAG] — enqueues EVERY registered `sync`-tagged
 *   worker (each under its own unique name), launched on [scope] since the interface method is advisory and
 *   non-suspending while `enqueueAllByTag` is a suspend call. [registry] is the single `WorkerRegistry`
 *   worker-kmp loads into Koin.
 */
public class DefaultSyncManager(
    private val workManager: WorkManager,
    private val registry: WorkerRegistry,
    private val scope: CoroutineScope,
) : SyncManager {

    override val isSyncing: Flow<Boolean> = workManager.isAnyWorkActiveByTag(SYNC_TAG)

    override fun requestSync() {
        scope.launch { workManager.enqueueAllByTag(SYNC_TAG, registry) }
    }
}
