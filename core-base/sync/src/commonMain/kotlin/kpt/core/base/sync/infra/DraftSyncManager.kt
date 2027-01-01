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
 * The global, PLURAL draft-drain affordance — the write-side twin of [SyncManager]. Where [SyncManager]
 * covers the read-side `SYNC_TAG` group (`isSyncing` / `requestSync()`), this covers the write-side
 * `WorkerTags.DRAFT_TAG` group: any number of `draft`-tagged workers that replay a local write backlog
 * (an outbox / bookkeeper) to their server.
 *
 * **One commonMain implementation, every platform, PLURAL.** The implementation is [DefaultDraftSyncManager],
 * bound once in `kpt.core.base.sync.di.SyncModule`. It names no specific worker — it operates on the whole
 * group of workers tagged `WorkerTags.DRAFT_TAG`:
 *  - [isDraining] ← `WorkManager.isAnyWorkActiveByTag("draft")` — true while ANY draft drain is in flight, so
 *    a global "Syncing drafts…" affordance reflects every draft worker at once.
 *  - [drainNow] ← `WorkManager.enqueueAllByTag("draft", registry)` — enqueues EVERY draft-tagged worker (a
 *    manual "sync all drafts now", e.g. a pull-to-refresh or the Sync & Drafts "Retry all").
 *
 * ## When to use a `draft`-tagged WORKER vs. an `OfflineSubmitSyncer`
 * A fork has two mechanisms for offline-draft replay; this manager drives the FIRST:
 *  - **`draft`-tagged worker** (this group): a `CoroutineWorker` annotated `@WorkerKmp(tags = [DRAFT_TAG, …])`
 *    that drains a backlog in `doWork()`. It gets platform constraint-gating (`net:connected`), declarative
 *    periodic scheduling (`every:15m`, via `WorkerBootstrap`), and WorkInfo persistence for free — the right
 *    choice for scheduled/bulk/constraint-bound draining. Observed + manually-drainable here with zero wiring.
 *  - **`OfflineSubmitSyncer`** (`core-base/store/submit`): a connectivity-edge coroutine that retries an
 *    outbox the instant the device reconnects. Lower-latency on reconnect; it is NOT a worker, so it is
 *    observed via `DraftInventory` (the cross-form draft feed), not through this manager. Unchanged.
 *
 * Keeping this template-owned façade (rather than exposing worker-kmp's tag API) gives consumers a stable,
 * intention-revealing `isDraining` / `drainNow()` — the same decoupling rationale as [SyncManager].
 */
interface DraftSyncManager {
    /** Whether any draft drain is in flight — drives a global "Syncing drafts…" affordance. */
    val isDraining: Flow<Boolean>

    /** Requests a drain of every `draft`-tagged worker. Advisory: coalesced with any run already active. */
    fun drainNow()
}
