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

import io.github.mobilebytelabs.worker.registry.WorkerRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kpt.core.base.sync.PeriodicSpec
import kpt.core.base.sync.WorkScheduler

/**
 * Auto-schedules every PERIODIC worker at app start — the "periodic is injected, you write no scheduling
 * code" half of the streamlined worker system.
 *
 * worker-kmp's codegen already DISCOVERS and REGISTERS every worker (from `@WorkerKmp` / `@WorkerKmpWorker`)
 * into the single [WorkerRegistry], with its intrinsic tags. What the registry does NOT do is *schedule* —
 * enqueuing periodic work is a runtime call. Before this, a fork that wanted a worker to run every N minutes
 * had to find the DI graph and hand-write a `schedulePeriodicData<T>(...)` call somewhere that runs once at
 * startup. [WorkerBootstrap] closes that gap declaratively: it walks the registry, and for each worker whose
 * tags parse to a [PeriodicSpec] (i.e. it carries an `every:<dur>` tag — see `WorkerTags`) it schedules the
 * periodic work. So a fork makes a worker periodic by ADDING A TAG and nothing else:
 *
 * ```kotlin
 * @WorkerKmp(tags = [SYNC_TAG, "every:6h", "net:connected"])
 * class MyFeatureSyncWorker(...) : CoroutineWorker(...)   // ← auto-scheduled, zero wiring
 * ```
 *
 * A worker with no `every:` tag is skipped (one-shot / tag-group driven only) — so the template's own
 * [DataSyncWorker]-style read sync is UNAFFECTED unless it opts in.
 *
 * ## Wiring (template-owned, done once)
 * Bound as a `single` in [kpt.core.base.sync.di.SyncModule] and [start]ed from `cmp-shared`'s `initKoin()`
 * right after `WorkerKmpAuto.install()` — the same place `PrivacyConsentApplier.start()` runs. Because
 * worker scheduling under `UPDATE` policy is idempotent (re-scheduling the same unique name keeps the running
 * schedule, takes the new interval), calling [start] on every app launch neither resets a period nor stacks
 * duplicates. [uniqueName] is the worker's class name, so one worker owns exactly one periodic slot.
 *
 * @param registry the single worker-kmp registry (every registered worker + its intrinsic tags).
 * @param scheduler the template scheduling façade — `schedulePeriodicData` does the actual enqueue.
 * @param scope the app-lifetime scope the (suspend) scheduling runs on (`DispatcherManager.appScope`).
 */
public class WorkerBootstrap(
    private val registry: WorkerRegistry,
    private val scheduler: WorkScheduler,
    private val scope: CoroutineScope,
) {

    /**
     * Schedule every periodic worker the registry knows about. Fire-and-forget on [scope]; idempotent, so
     * safe to call on every app start. Workers without an `every:` tag are left alone.
     */
    public fun start() {
        scope.launch {
            registry.registeredClassNames().forEach { className ->
                val spec = PeriodicSpec.fromTags(registry.tagsFor(className)) ?: return@forEach
                scheduler.schedulePeriodicData(
                    workerClassName = className,
                    uniqueName = className,
                    interval = spec.interval,
                    constraints = spec.constraints,
                )
            }
        }
    }
}
