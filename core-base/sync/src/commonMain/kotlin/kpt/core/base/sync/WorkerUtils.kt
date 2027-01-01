/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.sync

import io.github.mobilebytelabs.worker.CoroutineWorker
import kotlinx.coroutines.launch
import kpt.core.base.common.manager.DispatcherManager
import kpt.core.base.sync.infra.DraftSyncManager
import kpt.core.base.sync.infra.Notifier
import kpt.core.base.sync.infra.SyncManager
import org.koin.mp.KoinPlatform

/**
 * One-liner, inject-nothing utilities for firing a worker from ANYWHERE — a ViewModel, a use-case, a click
 * handler, a platform callback. The "call a one-time worker wherever you want" half of the streamlined worker
 * system, the counterpart to [WorkerBootstrap]'s declarative periodic scheduling.
 *
 * These resolve their collaborators from the already-started global Koin (`KoinPlatform.getKoin()`), so a
 * caller needs no constructor parameter and no `koinInject()` — exactly like calling a top-level function:
 *
 * ```kotlin
 * enqueueWorkerNow<ReceiptUploadWorker>()                       // fire a one-off worker, de-duped by class name
 * enqueueWorkerNow<ReportWorker>(uniqueName = "report-$month")  // custom unique slot
 * requestSync()                                                 // kick the whole SYNC_TAG group
 * ```
 *
 * This is a deliberate, scoped service-locator convenience for FIRE-AND-FORGET scheduling only — it does not
 * return a handle or a result (use the injected [WorkScheduler] façade directly when you need to observe or
 * cancel). It is safe to call after `initKoin()` has run (i.e. anywhere in app code); calling it before Koin
 * starts throws the usual Koin "no started application" error, which only a mis-wired test can hit.
 */

/** Enqueue a one-shot run of worker [W] now — de-duplicated by [uniqueName] (defaults to `W`'s class name). */
public inline fun <reified W : CoroutineWorker> enqueueWorkerNow(
    uniqueName: String? = null,
    constraints: WorkConstraints = WorkConstraints(),
    input: Map<String, Any?> = emptyMap(),
    policy: UniqueWorkPolicy = UniqueWorkPolicy.KEEP,
    tags: List<String> = emptyList(),
): Unit = enqueueWorkerNowByName(
    workerClassName = W::class.simpleName ?: "Unknown",
    uniqueName = uniqueName,
    constraints = constraints,
    input = input,
    policy = policy,
    tags = tags,
)

/**
 * Non-inline worker of [enqueueWorkerNow] — holds the Koin + coroutine machinery so the public inline wrapper
 * leaks only the worker class name into call sites (not `DispatcherManager` / `KoinPlatform`). Resolves the
 * app scope + [WorkScheduler] from Koin and launches the (suspend) unique enqueue fire-and-forget.
 */
@PublishedApi
internal fun enqueueWorkerNowByName(
    workerClassName: String,
    uniqueName: String?,
    constraints: WorkConstraints,
    input: Map<String, Any?>,
    policy: UniqueWorkPolicy,
    tags: List<String>,
) {
    val koin = KoinPlatform.getKoin()
    koin.get<DispatcherManager>().appScope.launch {
        koin.get<WorkScheduler>().enqueueUniqueData(
            workerClassName = workerClassName,
            uniqueName = uniqueName ?: workerClassName,
            constraints = constraints,
            input = input,
            policy = policy,
            tags = tags,
        )
    }
}

/**
 * Kick a sync of the whole [SYNC_TAG] worker group — the inject-nothing shortcut to [SyncManager.requestSync].
 * Advisory: the manager coalesces it with any sync already running.
 */
public fun requestSync(): Unit = KoinPlatform.getKoin().get<SyncManager>().requestSync()

/**
 * Drain every `draft`-tagged worker now — the inject-nothing shortcut to [DraftSyncManager.drainNow]. Advisory:
 * the platform coalesces with any drain already active. (Outbox-based `OfflineSubmitSyncer` drafts drain on the
 * reconnect edge on their own; this covers worker-based draft drains.)
 */
public fun drainDrafts(): Unit = KoinPlatform.getKoin().get<DraftSyncManager>().drainNow()

/**
 * Post a local notification NOW from anywhere — the inject-nothing shortcut to [Notifier.notifyNow]. Hand
 * it the title + body; it resolves the [Notifier] from the started Koin and launches the enqueue on the app
 * scope, fire-and-forget. Pass a [uniqueName] to claim a replaceable, cancellable slot. For a scheduled or
 * repeating notification, inject [Notifier] and call [Notifier.scheduleAfter] / [Notifier.schedulePeriodic]
 * (those return a handle this shortcut deliberately does not).
 */
public fun notifyNow(
    title: String,
    body: String,
    channelId: String? = null,
    uniqueName: String? = null,
    tags: List<String> = emptyList(),
) {
    val koin = KoinPlatform.getKoin()
    koin.get<DispatcherManager>().appScope.launch {
        koin.get<Notifier>().notifyNow(
            title = title,
            body = body,
            channelId = channelId,
            uniqueName = uniqueName,
            tags = tags,
        )
    }
}
