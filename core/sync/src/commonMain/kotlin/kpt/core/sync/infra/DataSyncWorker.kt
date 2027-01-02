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

package kpt.core.sync.infra

import io.github.mobilebytelabs.worker.CoroutineWorker
import io.github.mobilebytelabs.worker.WorkResult
import io.github.mobilebytelabs.worker.WorkerContext
import io.github.mobilebytelabs.worker.app.WorkerKmp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kpt.core.base.data.infra.Syncable
import kpt.core.base.data.infra.Synchronizer
import kpt.core.base.datastore.infra.ChangeListVersions
import kpt.core.base.datastore.infra.SyncStatePersister
import kpt.core.base.sync.SYNC_TAG
import org.koin.mp.KoinPlatform

/**
 * The template's single data-sync worker — template-owned and **empty of any concrete repository**.
 * It implements [Synchronizer] so each [Syncable] it runs can read + write [ChangeListVersions]
 * through `this` without an extra abstraction.
 *
 * **Auto-wiring, zero strip markers.** The worker holds NO per-repository logic: it resolves EVERY
 * [Syncable] bound in Koin — `KoinPlatform.getKoin().getAll<Syncable>()` — and runs each against `this`.
 * This is the exact runtime-discovery shape [kpt.core.sync.infra.DraftDrainWorker] uses for
 * `OfflineSubmitSyncer`, so the two template workers are symmetric. A repository joins the data-sync
 * group by binding itself as a `Syncable` — `@RepositoryBinding(binds = X::class, alsoBinds = [Syncable::class])`
 * on its impl (the `data-ksp` generator emits the Koin `.binds(Syncable::class)`), or a hand-written
 * `single { … } bind Syncable::class`. **A fork makes a new repository background-sync by implementing
 * `Syncable` + adding `alsoBinds = [Syncable::class]` — no edit to this worker and no white-label strip.**
 * The demo's `CurrencyRepository` + `MacroIndicatorsRepository` are discovered that way, so stripping the
 * demo packages simply leaves `getAll<Syncable>()` empty.
 *
 * The `awaitAll` shape means partial failure is full failure — if one `Syncable` throws, the entire sync
 * is `WorkResult.retry()`. With NO `Syncable` bound (the stripped demo) the run is a no-op
 * [WorkResult.success], mirroring `DraftDrainWorker`'s empty case.
 *
 * Self-registers into the single `WorkerRegistry` via [WorkerKmp] in THIS module (worker-kmp 4.0.15
 * cross-module aggregation) — `tags = [SYNC_TAG]` joins the `sync` group that `SyncManager` drives
 * (`isAnyWorkActiveByTag("sync")` / `enqueueAllByTag("sync")`). No central `@WorkerKmpWorker` manifest
 * edit in `cmp-shared`; the worker-app Gradle plugin scans the dependency-closure commonMain, resolves
 * the `SYNC_TAG` const, and reads the primary-constructor param types for Koin autowiring.
 */
@WorkerKmp(tags = [SYNC_TAG])
public class DataSyncWorker(
    context: WorkerContext,
    private val persister: SyncStatePersister,
) : CoroutineWorker(context), Synchronizer {

    // Synchronizer's in-memory state for THIS worker invocation. Read at start
    // from the persister; written back at end.
    private var workingVersions: ChangeListVersions = ChangeListVersions()

    override suspend fun getChangeListVersions(): ChangeListVersions = workingVersions

    override suspend fun updateChangeListVersions(update: ChangeListVersions.() -> ChangeListVersions) {
        workingVersions = workingVersions.update()
    }

    override suspend fun doWork(): WorkResult {
        workingVersions = persister.read()
        val syncables = KoinPlatform.getKoin().getAll<Syncable>()
        val ok = runCatching {
            coroutineScope {
                syncables.map { syncable -> async { syncable.syncWith(this@DataSyncWorker) } }
                    .awaitAll().all { it }
            }
        }.getOrDefault(false)
        if (!ok) return WorkResult.retry()
        persister.write(workingVersions)
        return WorkResult.success()
    }
}
