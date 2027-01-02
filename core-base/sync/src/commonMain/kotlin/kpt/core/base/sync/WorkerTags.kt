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

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The worker tag TAXONOMY — the single vocabulary the whole scheduling layer keys on.
 *
 * worker-kmp's `WorkerRegistry` records a set of intrinsic string tags per worker (from a class-level
 * `@WorkerKmp(tags = […])` or an aggregation-site `@WorkerKmpWorker(W::class, tags = […])`). Those tags are
 * a GENERIC grouping mechanism — nothing in worker-kmp is sync-specific. This object + [SYNC_TAG] pin the
 * three groups the template understands, so a worker joins a behavior by carrying its tag and NOTHING ELSE
 * needs editing — the same "annotate and it auto-assembles" ergonomic as `@FeatureDestination` for navigation.
 *
 * Three group tags:
 *  - [SYNC_TAG] `"sync"` (declared in `SyncTypes.kt`) — a read-side DATA SYNC. `SyncManager` drives the group:
 *    `isSyncing` / `requestSync()` cover every `sync`-tagged worker at once.
 *  - [DRAFT_TAG] `"draft"` — a write-side OFFLINE-DRAFT drain (an outbox / bookkeeper that replays to a server
 *    when connectivity returns). `DraftSyncManager` drives this group.
 *  - [NOTIFY_TAG] `"notify"` — a NOTIFICATION worker. Notifications are scheduled with per-call content, so the
 *    tag is for observe/cancel-group semantics, not a content-free "enqueue all".
 *
 * ## Periodic schedule convention (no manual `schedulePeriodicData` call)
 *
 * A worker that should run on a repeating schedule declares it declaratively, by adding convention tags
 * alongside its group tag. `WorkerBootstrap` reads these at startup and auto-schedules the worker — a fork
 * writes ZERO scheduling code:
 *
 * ```kotlin
 * // Fork module — runs every 6h on any connected network, auto-scheduled at app start:
 * @WorkerKmp(tags = [SYNC_TAG, "every:6h", "net:connected"])
 * class MyFeatureSyncWorker(ctx: WorkerContext, repo: MyRepository) : CoroutineWorker(ctx) { ... }
 * ```
 *
 *  - [EVERY_TAG_PREFIX] `"every:<dur>"` — REQUIRED to make a worker periodic. `<dur>` is a whole number + a
 *    unit suffix: `s` seconds, `m` minutes, `h` hours, `d` days (e.g. `every:15m`, `every:6h`, `every:1d`).
 *    A worker with no `every:` tag is never auto-scheduled (it is one-shot / tag-group driven only).
 *  - [NET_TAG_PREFIX] `"net:<kind>"` — the network precondition: `any` / `connected` / `unmetered`. Optional;
 *    defaults to `connected` (the common case — don't burn battery/data syncing offline).
 *  - [CHARGING_TAG] `"charge"` — present ⟹ hold the periodic run until the device is charging. Optional.
 *
 * Parsed by [PeriodicSpec.fromTags]. Platform floors still apply (e.g. Android's 15-minute minimum period).
 */
public object WorkerTags {
    /** Write-side offline-draft drain group. See [DraftSyncManager]. Mirrors [SYNC_TAG]'s role for the read side. */
    public const val DRAFT_TAG: String = "draft"

    /** Notification-worker group — observe/cancel semantics (notifications carry per-call content). */
    public const val NOTIFY_TAG: String = "notify"

    /** Prefix of the periodic-interval tag, e.g. `every:15m`; the sole marker that makes a worker periodic. */
    public const val EVERY_TAG_PREFIX: String = "every:"

    /** Prefix of the network-precondition convention tag, e.g. `net:connected`. Defaults to `connected` when absent. */
    public const val NET_TAG_PREFIX: String = "net:"

    /** Convention tag: hold a periodic run until the device is charging. Present ⟹ `requiresCharging = true`. */
    public const val CHARGING_TAG: String = "charge"
}

/**
 * The declarative periodic schedule parsed from a worker's intrinsic tag set — see the convention in
 * [WorkerTags]. `null` means the worker declared no `every:` tag, so it is NOT auto-scheduled.
 *
 * @property interval the repeat period (e.g. `15.minutes`). Whole-number + unit suffix in the tag.
 * @property constraints the preconditions the platform must meet before each run (network + charging).
 */
public data class PeriodicSpec(
    val interval: Duration,
    val constraints: WorkConstraints,
) {
    /** Parses a [PeriodicSpec] out of a worker's intrinsic tag set. */
    public companion object {
        /**
         * Build a [PeriodicSpec] from a worker's intrinsic [tags], or `null` when there is no
         * [WorkerTags.EVERY_TAG_PREFIX] tag (⟹ the worker is not periodic). An `every:` tag with an
         * unparseable duration also yields `null` — a malformed tag never silently schedules a wrong period.
         */
        public fun fromTags(tags: Set<String>): PeriodicSpec? {
            val interval = tags.firstOrNull { it.startsWith(WorkerTags.EVERY_TAG_PREFIX) }
                ?.removePrefix(WorkerTags.EVERY_TAG_PREFIX)
                ?.let(::parseDuration)
                ?: return null
            val network = tags.firstOrNull { it.startsWith(WorkerTags.NET_TAG_PREFIX) }
                ?.removePrefix(WorkerTags.NET_TAG_PREFIX)
                ?.let(::parseNetwork)
                ?: WorkNetwork.CONNECTED
            return PeriodicSpec(
                interval = interval,
                constraints = WorkConstraints(
                    network = network,
                    requiresCharging = WorkerTags.CHARGING_TAG in tags,
                ),
            )
        }

        /** `"15m"` → `15.minutes`, `"6h"` → `6.hours`, `"1d"` → `1.days`, `"30s"` → `30.seconds`; else `null`. */
        private fun parseDuration(spec: String): Duration? {
            val value = spec.dropLast(1).toLongOrNull()?.takeIf { it > 0 } ?: return null
            return when (spec.lastOrNull()) {
                's' -> value.seconds
                'm' -> value.minutes
                'h' -> value.hours
                'd' -> value.days
                else -> null
            }
        }

        private fun parseNetwork(kind: String): WorkNetwork? = when (kind.lowercase()) {
            "any" -> WorkNetwork.ANY
            "connected" -> WorkNetwork.CONNECTED
            "unmetered" -> WorkNetwork.UNMETERED
            else -> null
        }
    }
}
