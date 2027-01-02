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

import kotlinx.coroutines.flow.Flow

/**
 * Observer surface for the in-flight sync state. NiA-port.
 *
 * Single binary signal — `isSyncing` — collected by composables that want to surface "Refreshing…"
 * indicators globally (top app bar, home dashboard hero, …). `requestSync()` lets any caller kick off a
 * sync without depending on worker-kmp directly.
 *
 * **One commonMain implementation, every platform, PLURAL.** The implementation is
 * [kpt.core.base.sync.infra.DefaultSyncManager], bound once in `kpt.core.base.sync.di.SyncModule` — no
 * per-platform actuals. It operates on the whole group of workers tagged [kpt.core.base.sync.SYNC_TAG], so
 * it covers ANY NUMBER of sync workers without naming one:
 *  - `isSyncing` ← `WorkManager.isAnyWorkActiveByTag("sync")` — true while ANY `sync`-tagged worker is
 *    active, on Android / iOS / Desktop / Web alike (web incl. wasmJs).
 *  - `requestSync()` ← `WorkManager.enqueueAllByTag("sync", registry)` — enqueues EVERY `sync`-tagged worker.
 *
 * Keeping this template-owned façade (rather than exposing the worker-kmp `WorkManager` tag API directly)
 * gives consumers a stable, intention-revealing `isSyncing`/`requestSync()` API — the same decoupling
 * rationale as `WorkScheduler` over `WorkManager`.
 */
interface SyncManager {
    /** Whether a sync is in flight — drives the refreshing affordance without each screen tracking it. */
    val isSyncing: Flow<Boolean>

    /** Requests a sync. Advisory: the manager may coalesce it with one already running. */
    fun requestSync()
}
