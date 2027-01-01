# `core-base/sync`

> **Layer:** core-base — framework-shared; generators CONSUME, never write
> **Corpus surface:** `CORE_BASE_SYNC.md`
> **Measured:** 24 Kotlin files, 4 test files

## Principal types

`DefaultDraftSyncManager`, `DefaultNotifier`, `DefaultSyncManager`, `DefaultWorkScheduler`, `DraftSyncManager`, `NotificationContent`, `NotificationWorker`, `Notifier`, `PeriodicSpec`, `SyncManager`, `UniqueWorkPolicy`, `WorkConstraints`, `WorkHandle`, `WorkMode`  …and 5 more

<!-- scaffold:end -->
## Contract

**No codegen contract.** Nothing in this module is declared by annotation, so
there is no aggregate to generate and no propagation target. The emission idiom
lives in the corpus surface `CORE_BASE_SYNC.md`, which is the authoritative instruction for
generators writing here.

## Instruction surface

`CORE_BASE_SYNC.md` in `training-layer/instructions/stream-first/latest/` is the generator-facing
instruction for this module. This guide is the architecture SoT; that surface is how
it reaches codegen. They are kept in step by `/kmp-project-template-retrain`
(STEP CONTRACT-SCAN).

<!-- api-docs:begin module=core-base/sync sha=b0df644a4dd2a84dd254170c0692d3477e77f1a7 -->
## API reference

_Generated from `core-base/sync` at tree `b0df644a4dd2` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

This module is **framework-shared and read-only to generators** (D9). Everything below is
something a feature CALLS; re-declaring one of these in `core/**` is the duplicate-the-
framework defect. A change here is a TEMPLATE change and flows upstream as a draft PR
(RULE-TEMPLATE-MODULE-FIX-UPSTREAM-001), never a local fix.

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/SyncTypes.kt`

```kotlin
public enum class WorkMode
```
Whether work runs as foreground (user-visible — notification + expedited quota request) or background (silent). On platforms other than Android the distinction collapses to a single execution mode — see `WorkScheduler` KDoc.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonTest/kotlin/kpt/feature/offlinesync/sync/DefaultOfflineSyncSchedulerTest.kt:95</code></summary>

```kotlin

        // Unused by the offline scheduler — the façade's notification + generic-cancel surface.
        override suspend fun enqueueDataSync(mode: WorkMode): WorkHandle = handle
        override suspend fun scheduleNotification(
            content: NotificationContent,
            delay: Duration,
            mode: WorkMode,
```

</details>

```kotlin
public data class WorkHandle(
```
Reified result handle of a `WorkScheduler` call. Returned by all enqueue + schedule methods. The `uniqueName` is populated for unique-named enqueues (e.g. data sync); null for one-off notification scheduling.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonTest/kotlin/kpt/feature/offlinesync/sync/DefaultOfflineSyncSchedulerTest.kt:64</code></summary>

```kotlin
        val periodicData = mutableListOf<PeriodicData>()
        val cancelledTags = mutableListOf<String>()
        private val handle = WorkHandle(id = Uuid.random(), uniqueName = null)

        override suspend fun enqueueUniqueData(
            workerClassName: String,
            uniqueName: String,
```

</details>

```kotlin
public enum class WorkStatus
```
Observable lifecycle state of an enqueued `WorkRequest`. Mirrors `WorkInfo.State` in worker-kmp; collapsed to the user-meaningful slice the `WorkScheduler.observeWork` caller cares about.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonTest/kotlin/kpt/feature/offlinesync/sync/DefaultOfflineSyncSchedulerTest.kt:103</code></summary>

```kotlin
            tags: List<String>,
        ): WorkHandle = handle
        override fun observeWork(handle: WorkHandle): Flow<WorkStatus> = flowOf(WorkStatus.Pending)
        override suspend fun cancelWork(handle: WorkHandle) = Unit
    }

    @Test
```

</details>

```kotlin
public data class NotificationContent(
```
Content for a one-off notification scheduled via `WorkScheduler.scheduleNotification`.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonTest/kotlin/kpt/feature/offlinesync/sync/DefaultOfflineSyncSchedulerTest.kt:97</code></summary>

```kotlin
        override suspend fun enqueueDataSync(mode: WorkMode): WorkHandle = handle
        override suspend fun scheduleNotification(
            content: NotificationContent,
            delay: Duration,
            mode: WorkMode,
            uniqueName: String?,
            tags: List<String>,
```

</details>

```kotlin
public enum class WorkNetwork
```
The network precondition a scheduled data-work unit must meet before the platform runs it. A sync/-owned enum so consumers never import worker-kmp's `NetworkType` — `kpt.core.base.sync.infra.DefaultWorkScheduler` maps it across.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/DefaultOfflineSyncScheduler.kt:40</code></summary>

```kotlin
        workScheduler.enqueueUniqueData<OfflineSyncWorker>(
            uniqueName = RUN_NAME,
            constraints = WorkConstraints(network = WorkNetwork.CONNECTED),
            policy = UniqueWorkPolicy.KEEP,
        )
    }
```

</details>

```kotlin
public data class WorkConstraints(
```
Preconditions a scheduled data-work unit must meet before the platform runs it.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/DefaultOfflineSyncScheduler.kt:40</code></summary>

```kotlin
        workScheduler.enqueueUniqueData<OfflineSyncWorker>(
            uniqueName = RUN_NAME,
            constraints = WorkConstraints(network = WorkNetwork.CONNECTED),
            policy = UniqueWorkPolicy.KEEP,
        )
    }
```

</details>

```kotlin
public enum class UniqueWorkPolicy
```
What to do when a one-shot UNIQUE data-work is enqueued while one under the same name is pending.

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/DefaultOfflineSyncScheduler.kt:41</code></summary>

```kotlin
            uniqueName = RUN_NAME,
            constraints = WorkConstraints(network = WorkNetwork.CONNECTED),
            policy = UniqueWorkPolicy.KEEP,
        )
    }

    override suspend fun cancelRun() {
```

</details>

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/WorkScheduler.kt`

```kotlin
public interface WorkScheduler
```
Koin-injectable façade over worker-kmp's `WorkManager` — the generic scheduling API every consumer module (feature/loans, feature/bills, …) uses to schedule workers + notifications.

<details><summary>Example</summary>

```kotlin
class LoanReminderUseCase(private val scheduler: WorkScheduler) {
    fun scheduleDueDateReminder(loan: Loan) {
        scheduler.scheduleNotification(
            NotificationContent("Loan payment due", "Loan #${loan.id}"),
            delay = (loan.dueAt - now()) - 1.days,
            mode = WorkMode.Foreground,
        )
    }
    // Schedule a specific worker by type (unique-named so re-invocations don't pile up):
    suspend fun refreshLoans() = scheduler.enqueueUniqueData<LoanSyncWorker>(uniqueName = "loan-sync")
}
```

</details>

<details><summary>Used in the template — <code>feature/offlinesync/src/commonMain/kotlin/kpt/feature/offlinesync/sync/DefaultOfflineSyncScheduler.kt:34</code></summary>

```kotlin
 */
internal class DefaultOfflineSyncScheduler(
    private val workScheduler: WorkScheduler,
) : OfflineSyncScheduler {

    override suspend fun runNow() {
        workScheduler.enqueueUniqueData<OfflineSyncWorker>(
```

</details>

- `public suspend fun scheduleNotification(` — Schedule a one-shot notification. The `NotificationWorker` posts the notification via the multiplatform KMPNotifier `localNotifier` (see `SyncNotifier.kt`).
- `public suspend fun schedulePeriodicNotification(` — A notification that repeats every `interval` (a daily reminder, a weekly digest) until cancelled.
- `public fun observeWork(handle: WorkHandle): Flow<WorkStatus>` — Observe a previously-enqueued work unit. Emits a `WorkStatus` every time the underlying `WorkInfo` transitions.
- `public suspend fun cancelWork(handle: WorkHandle)` — Cancel a previously-enqueued work unit by handle.
- `public suspend fun cancelWorkByTag(tag: String)` — Cancel every enqueued work unit carrying `tag` (e.g. all bill-reminder notifications).
- `public suspend fun enqueueUniqueData(` — Enqueue a one-shot UNIQUE data-sync worker — `workerClassName` is a `CoroutineWorker` subclass's simple name, the identifier worker-kmp resolves a worker by. Prefer the reified `enqueueUniqueData` overload, which fills it from the type.
- `public suspend fun schedulePeriodicData(` — Schedule a UNIQUE PERIODIC data-sync worker `workerClassName` every `interval`, UPDATE-ing the existing schedule in place — so calling this on every app start neither resets the period nor stacks duplicates.

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/WorkerTags.kt`

```kotlin
public object WorkerTags
```
The worker tag TAXONOMY — the single vocabulary the whole scheduling layer keys on.

<details><summary>Example</summary>

```kotlin
// Fork module — runs every 6h on any connected network, auto-scheduled at app start:
@WorkerKmp(tags = [SYNC_TAG, "every:6h", "net:connected"])
class MyFeatureSyncWorker(ctx: WorkerContext, repo: MyRepository) : CoroutineWorker(ctx) { ... }
```

</details>

<details><summary>Used in the template — <code>core/sync/src/commonMain/kotlin/kpt/core/sync/infra/DraftDrainWorker.kt:50</code></summary>

```kotlin
 * dependency-closure commonMain; the `"every:15m"`/`"net:connected"` literals pass through verbatim.
 */
@WorkerKmp(tags = [WorkerTags.DRAFT_TAG, "every:15m", "net:connected"])
public class DraftDrainWorker(
    context: WorkerContext,
) : CoroutineWorker(context) {
```

</details>

- `public const val DRAFT_TAG: String = "draft"` — Write-side offline-draft drain group. See `DraftSyncManager`. Mirrors `SYNC_TAG`'s role for the read side.
- `public const val NOTIFY_TAG: String = "notify"` — Notification-worker group — observe/cancel semantics (notifications carry per-call content).
- `public const val EVERY_TAG_PREFIX: String = "every:"` — Prefix of the periodic-interval tag, e.g. `every:15m`; the sole marker that makes a worker periodic.
- `public const val NET_TAG_PREFIX: String = "net:"` — Prefix of the network-precondition convention tag, e.g. `net:connected`. Defaults to `connected` when absent.
- `public const val CHARGING_TAG: String = "charge"` — Convention tag: hold a periodic run until the device is charging. Present ⟹ `requiresCharging = true`.

```kotlin
public data class PeriodicSpec(
```
The declarative periodic schedule parsed from a worker's intrinsic tag set — see the convention in `WorkerTags`. `null` means the worker declared no `every:` tag, so it is NOT auto-scheduled.

<details><summary>Used in the template — <code>core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/WorkerBootstrap.kt:62</code></summary>

```kotlin
        scope.launch {
            registry.registeredClassNames().forEach { className ->
                val spec = PeriodicSpec.fromTags(registry.tagsFor(className)) ?: return@forEach
                scheduler.schedulePeriodicData(
                    workerClassName = className,
                    uniqueName = className,
                    interval = spec.interval,
```

</details>

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/WorkerUtils.kt`

```kotlin
public fun requestSync(): Unit = KoinPlatform.getKoin().get<SyncManager>().requestSync()
```
Kick a sync of the whole `SYNC_TAG` worker group — the inject-nothing shortcut to `SyncManager.requestSync`. Advisory: the manager coalesces it with any sync already running.

```kotlin
public fun drainDrafts(): Unit = KoinPlatform.getKoin().get<DraftSyncManager>().drainNow()
```
Drain every `draft`-tagged worker now — the inject-nothing shortcut to `DraftSyncManager.drainNow`. Advisory: the platform coalesces with any drain already active.

```kotlin
public fun notifyNow(
```
Post a local notification NOW from anywhere — the inject-nothing shortcut to `Notifier.notifyNow`. Hand it the title + body; it resolves the `Notifier` from the started Koin and launches the enqueue on the app scope, fire-and-forget.

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/di/SyncModule.kt`

```kotlin
public val SyncModule = module
```
Framework Koin module for `core-base/sync` — the demo-agnostic, plural scheduling layer.

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/DefaultDraftSyncManager.kt`

```kotlin
public class DefaultDraftSyncManager(
```
The one commonMain `DraftSyncManager` — the write-side twin of `DefaultSyncManager`, a thin template-owned façade over worker-kmp's tag API, bound once in `kpt.core.base.sync.di.SyncModule`.

<details><summary>Used in the template — <code>core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/di/SyncModule.kt:54</code></summary>

```kotlin
    }
    single<DraftSyncManager> {
        DefaultDraftSyncManager(
            workManager = get<WorkManager>(),
            registry = get<WorkerRegistry>(),
            scope = get<DispatcherManager>().appScope,
        )
```

</details>

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/DefaultSyncManager.kt`

```kotlin
public class DefaultSyncManager(
```
The one commonMain `SyncManager` — a thin template-owned façade over worker-kmp's tag API, bound once in `kpt.core.base.sync.di.SyncModule`.

<details><summary>Used in the template — <code>core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/di/SyncModule.kt:47</code></summary>

```kotlin
    single<Notifier> { DefaultNotifier(scheduler = get<WorkScheduler>()) }
    single<SyncManager> {
        DefaultSyncManager(
            workManager = get<WorkManager>(),
            registry = get<WorkerRegistry>(),
            scope = get<DispatcherManager>().appScope,
        )
```

</details>

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/DefaultWorkScheduler.kt`

```kotlin
public class DefaultWorkScheduler(
```
Default `WorkScheduler` — thin façade over worker-kmp's `WorkManager`.

<details><summary>Used in the template — <code>core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/di/SyncModule.kt:42</code></summary>

```kotlin
 */
public val SyncModule = module {
    single<WorkScheduler> { DefaultWorkScheduler(workManager = get<WorkManager>()) }
    // The discoverable local-notification façade over WorkScheduler (notifyNow / scheduleAfter /
    // schedulePeriodic / cancel). Backed by the same NotificationWorker + KMPNotifier path.
    single<Notifier> { DefaultNotifier(scheduler = get<WorkScheduler>()) }
    single<SyncManager> {
```

</details>

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/DraftSyncManager.kt`

```kotlin
interface DraftSyncManager
```
The global, PLURAL draft-drain affordance — the write-side twin of `SyncManager`.

<details><summary>Used in the template — <code>core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/WorkerUtils.kt:94</code></summary>

```kotlin
 * reconnect edge on their own; this covers worker-based draft drains.)
 */
public fun drainDrafts(): Unit = KoinPlatform.getKoin().get<DraftSyncManager>().drainNow()

/**
 * Post a local notification NOW from anywhere — the inject-nothing shortcut to [Notifier.notifyNow]. Hand
 * it the title + body; it resolves the [Notifier] from the started Koin and launches the enqueue on the app
```

</details>

- `val isDraining: Flow<Boolean>` — Whether any draft drain is in flight — drives a global "Syncing drafts…" affordance.
- `fun drainNow()` — Requests a drain of every `draft`-tagged worker. Advisory: coalesced with any run already active.

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/NotificationWorker.kt`

```kotlin
public class NotificationWorker(
```
One-shot notification worker. Reads `NotificationContent` from `inputData` + posts a local notification via `renderNotification` — backed by the multiplatform KMPNotifier library. See `initSyncNotifier` for the one-time setup.

<details><summary>Used in the template — <code>core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/SyncTypes.kt:23</code></summary>

```kotlin
 * read back on observe), not a reflective lookup.
 */
public const val NOTIFICATION_WORK_NAME_PREFIX: String = "kpt.core.base.sync.infra.NotificationWorker"

/**
 * The worker-kmp tag that marks a worker as a DATA SYNC. Every sync worker is registered with this tag
 * (`@WorkerKmpWorker(..., tags = [SYNC_TAG])` at the aggregation site, or `@WorkerKmp(tags = [SYNC_TAG])`
```

</details>

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/Notifier.kt`

```kotlin
public interface Notifier
```
The single, discoverable local-notification surface — the notification-side façade that `SyncManager` and `DraftSyncManager` are for the sync/draft worker groups.

<details><summary>Used in the template — <code>core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/WorkerUtils.kt:112</code></summary>

```kotlin
    val koin = KoinPlatform.getKoin()
    koin.get<DispatcherManager>().appScope.launch {
        koin.get<Notifier>().notifyNow(
            title = title,
            body = body,
            channelId = channelId,
            uniqueName = uniqueName,
```

</details>

- `public suspend fun notifyNow(` — Post a notification immediately (foreground/user-visible).
- `public suspend fun scheduleAfter(` — Post a notification once, after `delay`. `uniqueName` (when set) claims a replaceable slot — a later schedule under the same name replaces the pending one (e.g.
- `public suspend fun schedulePeriodic(` — Post a notification every `interval`, starting after `initialDelay`, until `cancel`led.
- `public suspend fun cancel(uniqueName: String)` — Cancel every notification carrying `uniqueName` (scheduled with that name, which is also its tag).

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/SyncManager.kt`

```kotlin
interface SyncManager
```
Observer surface for the in-flight sync state. NiA-port. Single binary signal — `isSyncing` — collected by composables that want to surface "Refreshing…" indicators globally (top app bar, home dashboard hero, …).

<details><summary>Used in the template — <code>core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/WorkerUtils.kt:87</code></summary>

```kotlin
 * Advisory: the manager coalesces it with any sync already running.
 */
public fun requestSync(): Unit = KoinPlatform.getKoin().get<SyncManager>().requestSync()

/**
 * Drain every `draft`-tagged worker now — the inject-nothing shortcut to [DraftSyncManager.drainNow]. Advisory:
 * the platform coalesces with any drain already active. (Outbox-based `OfflineSubmitSyncer` drafts drain on the
```

</details>

- `val isSyncing: Flow<Boolean>` — Whether a sync is in flight — drives the refreshing affordance without each screen tracking it.
- `fun requestSync()` — Requests a sync. Advisory: the manager may coalesce it with one already running.

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/SyncNotifier.kt`

```kotlin
public fun initSyncNotifier()
```
Local-notification support for the `sync/` module, backed by `KMPNotifier`(https://github.com/mirzemehdi/KMPNotifier) — a Kotlin Multiplatform notification library covering Android, iOS, Desktop and Web from commonMain.

### `core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/infra/WorkerBootstrap.kt`

```kotlin
public class WorkerBootstrap(
```
Auto-schedules every PERIODIC worker at app start — the "periodic is injected, you write no scheduling code" half of the streamlined worker system.

<details><summary>Example</summary>

```kotlin
@WorkerKmp(tags = [SYNC_TAG, "every:6h", "net:connected"])
class MyFeatureSyncWorker(...) : CoroutineWorker(...)   // ← auto-scheduled, zero wiring
```

</details>

<details><summary>Used in the template — <code>core-base/sync/src/commonMain/kotlin/kpt/core/base/sync/di/SyncModule.kt:62</code></summary>

```kotlin
    // Auto-schedules every worker carrying an `every:<dur>` tag at app start (declarative periodic). Started
    // from cmp-shared's initKoin() right after WorkerKmpAuto.install(), so the registry is populated first.
    single<WorkerBootstrap> {
        WorkerBootstrap(
            registry = get<WorkerRegistry>(),
            scheduler = get<WorkScheduler>(),
            scope = get<DispatcherManager>().appScope,
```

</details>

---

_18 type(s), 25 function(s)/property(ies); 43 carry KDoc at source; 3 authored example(s); 18 live call site(s)._
<!-- api-docs:end -->
