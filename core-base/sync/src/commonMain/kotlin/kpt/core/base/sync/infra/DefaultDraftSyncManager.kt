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
import kpt.core.base.sync.WorkerTags

/**
 * The one commonMain [DraftSyncManager] — the write-side twin of [DefaultSyncManager], a thin template-owned
 * façade over worker-kmp's tag API, bound once in [kpt.core.base.sync.di.SyncModule]. No per-platform actuals
 * and — like its sibling — **plural**: it knows nothing about any specific worker, operating on the group of
 * workers carrying [WorkerTags.DRAFT_TAG]. A fork can have ANY NUMBER of draft-drain workers (each
 * `@WorkerKmp(tags = [DRAFT_TAG, …])`) and this one façade covers them all.
 *
 * - [isDraining] = [WorkManager.isAnyWorkActiveByTag] for [WorkerTags.DRAFT_TAG].
 * - [drainNow] = [WorkManager.enqueueAllByTag] for [WorkerTags.DRAFT_TAG] — launched on [scope] since the
 *   interface method is advisory + non-suspending while `enqueueAllByTag` suspends. [registry] is the single
 *   `WorkerRegistry` worker-kmp loads into Koin.
 */
public class DefaultDraftSyncManager(
    private val workManager: WorkManager,
    private val registry: WorkerRegistry,
    private val scope: CoroutineScope,
) : DraftSyncManager {

    override val isDraining: Flow<Boolean> = workManager.isAnyWorkActiveByTag(WorkerTags.DRAFT_TAG)

    override fun drainNow() {
        scope.launch { workManager.enqueueAllByTag(WorkerTags.DRAFT_TAG, registry) }
    }
}
