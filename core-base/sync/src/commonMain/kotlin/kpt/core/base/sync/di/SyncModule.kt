/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.sync.di

import io.github.mobilebytelabs.worker.WorkManager
import io.github.mobilebytelabs.worker.registry.WorkerRegistry
import kpt.core.base.common.manager.DispatcherManager
import kpt.core.base.sync.WorkScheduler
import kpt.core.base.sync.infra.DefaultDraftSyncManager
import kpt.core.base.sync.infra.DefaultNotifier
import kpt.core.base.sync.infra.DefaultSyncManager
import kpt.core.base.sync.infra.DefaultWorkScheduler
import kpt.core.base.sync.infra.DraftSyncManager
import kpt.core.base.sync.infra.Notifier
import kpt.core.base.sync.infra.SyncManager
import kpt.core.base.sync.infra.WorkerBootstrap
import org.koin.dsl.module

/**
 * Framework Koin module for `core-base/sync` — the demo-agnostic, plural scheduling layer.
 *
 *  - `WorkScheduler` → [DefaultWorkScheduler]: the generic scheduling surface (`enqueueUniqueData<T>` /
 *    `schedulePeriodicData<T>` / notifications / observe / cancel). It references no concrete worker.
 *  - `SyncManager` → [DefaultSyncManager]: the global sync affordance over the `SYNC_TAG` worker GROUP —
 *    `isSyncing` = `WorkManager.isAnyWorkActiveByTag("sync")`, `requestSync()` = `WorkManager.enqueueAllByTag`.
 *    It takes the single `WorkerRegistry` worker-kmp loads into Koin, and `DispatcherManager.appScope` for
 *    the advisory (non-suspending) `requestSync`. No per-platform actuals, no per-worker binding — any
 *    number of `sync`-tagged workers participate.
 *
 * Requires the host app to have wired `WorkManager` + the `WorkerRegistry` via `WorkerKmpAuto.install()`
 * (codegen from the `@WorkerKmpWorker` sites in `cmp-shared`), and `DispatcherManager` from
 * `core-base/common`'s `CommonModule` — all already in `KoinModules.allModules`.
 */
public val SyncModule = module {
    single<WorkScheduler> { DefaultWorkScheduler(workManager = get<WorkManager>()) }
    // The discoverable local-notification façade over WorkScheduler (notifyNow / scheduleAfter /
    // schedulePeriodic / cancel). Backed by the same NotificationWorker + KMPNotifier path.
    single<Notifier> { DefaultNotifier(scheduler = get<WorkScheduler>()) }
    single<SyncManager> {
        DefaultSyncManager(
            workManager = get<WorkManager>(),
            registry = get<WorkerRegistry>(),
            scope = get<DispatcherManager>().appScope,
        )
    }
    single<DraftSyncManager> {
        DefaultDraftSyncManager(
            workManager = get<WorkManager>(),
            registry = get<WorkerRegistry>(),
            scope = get<DispatcherManager>().appScope,
        )
    }
    // Auto-schedules every worker carrying an `every:<dur>` tag at app start (declarative periodic). Started
    // from cmp-shared's initKoin() right after WorkerKmpAuto.install(), so the registry is populated first.
    single<WorkerBootstrap> {
        WorkerBootstrap(
            registry = get<WorkerRegistry>(),
            scheduler = get<WorkScheduler>(),
            scope = get<DispatcherManager>().appScope,
        )
    }
}
