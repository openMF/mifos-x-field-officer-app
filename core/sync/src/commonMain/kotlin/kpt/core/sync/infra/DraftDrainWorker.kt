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
import kpt.core.base.store.submit.DrainResult
import kpt.core.base.store.submit.OfflineSubmitSyncer
import kpt.core.base.sync.WorkerTags
import org.koin.mp.KoinPlatform

/**
 * The template's default, always-registered OFFLINE-DRAFT drain worker — the SCHEDULED counterpart to the
 * connectivity-edge [OfflineSubmitSyncer] coroutine. Self-registers via `@WorkerKmp` on the class below with
 * `tags = [DRAFT_TAG, "every:15m", "net:connected"]`, so `WorkerBootstrap` auto-schedules it at app start:
 * roughly every 15 minutes on a connected network the platform wakes the process — **even if the app was
 * killed** — and drains every pending draft. That dead-process case is exactly the gap the live
 * [OfflineSubmitSyncer.start] loop cannot cover (it only runs while the app is alive), so the two mechanisms
 * compose: the coroutine drains instantly on the reconnect edge while the app is open, this worker catches up
 * in the background otherwise.
 *
 * It holds NO per-form logic: it resolves EVERY [OfflineSubmitSyncer] bound in Koin — one per feature's
 * `@DataProvider(createdAtStart = true)` syncer — and drains each once. So a fork makes a new form's drafts
 * background-syncable by adding that one `@DataProvider` syncer next to its repository; this worker covers it
 * automatically, with no new worker and no edit here. With no syncers bound (the stripped demo), the run is a
 * no-op success.
 *
 * Returns [WorkResult.retry] when any outbox could not be fully drained (e.g. the connection dropped
 * mid-run, [DrainResult.Incomplete]) so the platform reschedules; [WorkResult.success] once every outbox is
 * drained. Delivery is at-least-once (the outbox contract) — an overlap with the live loop at worst re-sends
 * a draft the next drain would have sent anyway.
 *
 * Self-registers via [WorkerKmp] in THIS module (worker-kmp 4.0.15 cross-module aggregation): the
 * `WorkerTags.DRAFT_TAG` joins the `DraftSyncManager` group and the `every:`/`net:` convention tags make
 * `WorkerBootstrap` auto-schedule it at app start — no central `@WorkerKmpWorker` manifest edit. The
 * worker-app Gradle plugin resolves the `WorkerTags.DRAFT_TAG` const (qualified ref) over the scanned
 * dependency-closure commonMain; the `"every:15m"`/`"net:connected"` literals pass through verbatim.
 */
@WorkerKmp(tags = [WorkerTags.DRAFT_TAG, "every:15m", "net:connected"])
public class DraftDrainWorker(
    context: WorkerContext,
) : CoroutineWorker(context) {

    override suspend fun doWork(): WorkResult {
        val syncers = KoinPlatform.getKoin().getAll<OfflineSubmitSyncer<*, *>>()
        return runCatching {
            // Drain every outbox (don't short-circuit — one Incomplete must not skip the rest).
            val results = syncers.map { it.drainOnce() }
            if (results.all { it == DrainResult.Drained }) WorkResult.success() else WorkResult.retry()
        }.getOrElse { WorkResult.retry() }
    }
}
