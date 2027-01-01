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

package kpt.core.base.sync

import io.github.mobilebytelabs.worker.CoroutineWorker
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration

/**
 * Koin-injectable façade over worker-kmp's `WorkManager` — the generic scheduling API every consumer
 * module (feature/loans, feature/bills, …) uses to schedule workers + notifications. Consumers reach it
 * via `core/sync` (which re-exports this `core-base/sync` type) and NEVER import
 * `io.github.mobilebytelabs.worker.*` directly: when worker-kmp's `WorkManager` API evolves, only
 * `DefaultWorkScheduler` (the impl) changes — call sites stay stable.
 *
 * This interface schedules a SPECIFIC worker by type. For the global "sync everything / is anything
 * syncing" affordance over the `SYNC_TAG` worker group, use `SyncManager` instead.
 *
 * Example (cross-module use from `feature/loans`):
 * ```kotlin
 * class LoanReminderUseCase(private val scheduler: WorkScheduler) {
 *     fun scheduleDueDateReminder(loan: Loan) {
 *         scheduler.scheduleNotification(
 *             NotificationContent("Loan payment due", "Loan #${loan.id}"),
 *             delay = (loan.dueAt - now()) - 1.days,
 *             mode = WorkMode.Foreground,
 *         )
 *     }
 *     // Schedule a specific worker by type (unique-named so re-invocations don't pile up):
 *     suspend fun refreshLoans() = scheduler.enqueueUniqueData<LoanSyncWorker>(uniqueName = "loan-sync")
 * }
 * ```
 */
public interface WorkScheduler {
    /**
     * Schedule a one-shot notification. The [NotificationWorker] posts the notification via the
     * multiplatform KMPNotifier `localNotifier` (see `SyncNotifier.kt`).
     *
     * @param delay non-negative; pass [Duration.ZERO] for immediate. Backed by
     *   `OneTimeWorkRequest.initialDelay`.
     * @param uniqueName when non-null the request is enqueued as unique work with REPLACE — a later
     *   schedule under the same name replaces the pending one (e.g. re-scheduling a bill after an edit).
     *   Null = fire-and-forget (no de-duplication).
     * @param tags extra tags added to the request (beyond the framework notification tag) so callers
     *   can cancel a logical group via [cancelWorkByTag] (e.g. one tag per bill + one shared tag).
     */
    public suspend fun scheduleNotification(
        content: NotificationContent,
        delay: Duration = Duration.ZERO,
        mode: WorkMode = WorkMode.Background,
        uniqueName: String? = null,
        tags: List<String> = emptyList(),
    ): WorkHandle

    /**
     * A notification that repeats every [interval] (a daily reminder, a weekly digest) until cancelled.
     * One-shot notifications forced callers to pre-schedule N of them and re-schedule on every launch,
     * so reminders stopped when the app was not opened for N days.
     *
     * @param uniqueName required: re-scheduling under the same name UPDATES the existing periodic work
     *   (keeps its timing, takes the new content) instead of stacking a second one on every app start.
     * @param initialDelay before the first delivery, e.g. to align a daily reminder to a time of day.
     *
     * The default falls back to a single one-shot delivery, so an existing implementation (a test fake)
     * keeps compiling; [kpt.core.base.sync.infra.DefaultWorkScheduler] schedules real periodic work.
     */
    public suspend fun schedulePeriodicNotification(
        content: NotificationContent,
        interval: Duration,
        uniqueName: String,
        initialDelay: Duration = Duration.ZERO,
        tags: List<String> = emptyList(),
    ): WorkHandle = scheduleNotification(content, initialDelay, WorkMode.Background, uniqueName, tags)

    /**
     * Observe a previously-enqueued work unit. Emits a [WorkStatus] every time
     * the underlying `WorkInfo` transitions.
     */
    public fun observeWork(handle: WorkHandle): Flow<WorkStatus>

    /** Cancel a previously-enqueued work unit by handle. */
    public suspend fun cancelWork(handle: WorkHandle)

    /** Cancel every enqueued work unit carrying [tag] (e.g. all bill-reminder notifications). */
    public suspend fun cancelWorkByTag(tag: String)

    /**
     * Enqueue a one-shot UNIQUE data-sync worker — [workerClassName] is a `CoroutineWorker`
     * subclass's simple name, the identifier worker-kmp resolves a worker by. Prefer the reified
     * [enqueueUniqueData] overload, which fills it from the type.
     *
     * [uniqueName] is also added as a tag, so [cancelWorkByTag] cancels this work; [policy] decides
     * what happens when work under [uniqueName] is already pending (default [UniqueWorkPolicy.KEEP] —
     * the running job drains the new work itself).
     */
    public suspend fun enqueueUniqueData(
        workerClassName: String,
        uniqueName: String,
        constraints: WorkConstraints = WorkConstraints(),
        input: Map<String, Any?> = emptyMap(),
        policy: UniqueWorkPolicy = UniqueWorkPolicy.KEEP,
        tags: List<String> = emptyList(),
    ): WorkHandle

    /**
     * Schedule a UNIQUE PERIODIC data-sync worker [workerClassName] every [interval], UPDATE-ing the
     * existing schedule in place — so calling this on every app start neither resets the period nor
     * stacks duplicates. [uniqueName] is added as a tag → [cancelWorkByTag] cancels it. Prefer the
     * reified [schedulePeriodicData] overload.
     */
    public suspend fun schedulePeriodicData(
        workerClassName: String,
        uniqueName: String,
        interval: Duration,
        constraints: WorkConstraints = WorkConstraints(),
        input: Map<String, Any?> = emptyMap(),
        tags: List<String> = emptyList(),
    ): WorkHandle
}

/**
 * Reified [WorkScheduler.enqueueUniqueData]: fills `workerClassName` from [T]'s simple name (the
 * identifier worker-kmp resolves a worker by), so a consumer schedules its own worker type-safely
 * without naming the string or importing worker-kmp's scheduling API.
 */
public suspend inline fun <reified T : CoroutineWorker> WorkScheduler.enqueueUniqueData(
    uniqueName: String,
    constraints: WorkConstraints = WorkConstraints(),
    input: Map<String, Any?> = emptyMap(),
    policy: UniqueWorkPolicy = UniqueWorkPolicy.KEEP,
    tags: List<String> = emptyList(),
): WorkHandle = enqueueUniqueData(
    workerClassName = T::class.simpleName ?: "Unknown",
    uniqueName = uniqueName,
    constraints = constraints,
    input = input,
    policy = policy,
    tags = tags,
)

/**
 * Reified [WorkScheduler.schedulePeriodicData]: fills `workerClassName` from [T]'s simple name, so a
 * consumer schedules its own periodic worker type-safely without naming the string.
 */
public suspend inline fun <reified T : CoroutineWorker> WorkScheduler.schedulePeriodicData(
    uniqueName: String,
    interval: Duration,
    constraints: WorkConstraints = WorkConstraints(),
    input: Map<String, Any?> = emptyMap(),
    tags: List<String> = emptyList(),
): WorkHandle = schedulePeriodicData(
    workerClassName = T::class.simpleName ?: "Unknown",
    uniqueName = uniqueName,
    interval = interval,
    constraints = constraints,
    input = input,
    tags = tags,
)
