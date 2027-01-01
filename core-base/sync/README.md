# core-base/sync

Background scheduling + notification + global sync affordance for `openMF/kmp-project-template`, powered by
[worker-kmp](https://github.com/MobileByteLabs/worker-kmp).

This is the **template-owned, demo-agnostic scheduling layer**. It references no concrete worker. Consumers
(forks + feature modules) depend on **`core/sync`**, which re-exports this module (`api`) and adds the demo
`DataSyncWorker` — they never depend on `core-base/sync` directly and never import
`io.github.mobilebytelabs.worker.*`. Two Koin-injectable surfaces: [`WorkScheduler`](src/commonMain/kotlin/kpt/core/base/sync/WorkScheduler.kt)
(schedule a SPECIFIC worker by type) and `SyncManager` (the global sync group — see below).

## What ships

| Surface | File | Purpose |
|---------|------|---------|
| `WorkScheduler` + `DefaultWorkScheduler` | `WorkScheduler.kt`, `infra/DefaultWorkScheduler.kt` | Generic façade over worker-kmp's `WorkManager`: `enqueueUniqueData<T>` / `schedulePeriodicData<T>` (schedule a specific worker), `scheduleNotification` / `schedulePeriodicNotification`, `observeWork`, `cancelWork` / `cancelWorkByTag`. No concrete worker is referenced. |
| `SyncManager` + `DefaultSyncManager` | `infra/SyncManager.kt`, `infra/DefaultSyncManager.kt` | The **plural** global affordance over the `SYNC_TAG` group: `isSyncing` = `WorkManager.isAnyWorkActiveByTag("sync")`, `requestSync()` = `WorkManager.enqueueAllByTag("sync", registry)`. Covers ANY NUMBER of `sync`-tagged workers; names none. |
| `NotificationWorker` | `infra/NotificationWorker.kt` | `CoroutineWorker` rendering a local notification via KMPNotifier's multiplatform `localNotifier` (`SyncNotifier.kt` + per-platform `syncNotifierConfiguration()` actuals). |
| `Notifier` + `DefaultNotifier` | `infra/Notifier.kt`, `infra/DefaultNotifier.kt` | The discoverable local-notification façade over `WorkScheduler`: `notifyNow` (immediate), `scheduleAfter` (one-shot delayed), `schedulePeriodic` (repeating), `cancel`. Hand it title + body; pick when. The inject-nothing `notifyNow(...)` top-level shortcut (`WorkerUtils.kt`) fires one from anywhere. The Android notification CHANNEL is configured once at init by `syncNotifierConfiguration()`. |
| `SyncTypes` | `SyncTypes.kt` | Sync-owned value types so consumers avoid worker-kmp types (`WorkMode`, `WorkHandle`, `WorkStatus`, `WorkConstraints`, `NotificationContent`, …) + **`SYNC_TAG = "sync"`** (the tag SoT). |
| `SyncModule` (Koin) | `di/SyncModule.kt` | Binds `WorkScheduler` + `SyncManager`. Needs `WorkManager` + `WorkerRegistry` (from `WorkerKmpAuto.install()`) + `DispatcherManager` (`core-base/common`). |

The template's `DataSyncWorker` (`CoroutineWorker` + `Synchronizer`) lives in **`core/sync`** (the fork tier).
It is **empty of any concrete repository** — it resolves every `Syncable` bound in Koin via
`getAll<Syncable>()` and fans them out with `awaitAll`, the same runtime-discovery shape `DraftDrainWorker`
uses for `OfflineSubmitSyncer`. The demo's `CurrencyRepository`/`MacroIndicatorsRepository` join by binding
themselves as `Syncable` (`@RepositoryBinding(… alsoBinds = [Syncable::class])`), so there is nothing to strip.

## Registering a sync worker

Registration is tag-driven and cross-module (worker-kmp 4.0.15+). A worker self-annotates `@WorkerKmp` on the
class in its OWN module:
```kotlin
@WorkerKmp(tags = [SYNC_TAG])    // joins the "sync" group
public class DataSyncWorker(ctx: WorkerContext, …) : CoroutineWorker(ctx) { … }

@WorkerKmp                        // registered, NOT a data sync (no tag)
public class NotificationWorker(ctx: WorkerContext, …) : CoroutineWorker(ctx) { … }
```
The worker-app plugin on `cmp-shared` scans the dependency closure, resolves each class cross-module, and
registers it + its tags into the single `WorkerRegistry`; `WorkerKmpAuto.install()` wires the factory +
autowires its constructor from Koin. `cmp-shared` carries no central manifest — worker-kmp 4.0.16 synthesizes
the registration-only codegen model from the scan when KSP emits none. A fork adds a worker the same way
(annotate `@WorkerKmp` in its module), or, to list one centrally, with one
`@WorkerKmpWorker(MyWorker::class, tags = ["sync"])` line in `ForkWorkerDeclarations.kt`. No DI binding to
edit; the `"sync"` tag puts it under `SyncManager` automatically.

## Sync flow

```
{platform} entry → initKoin { }                              // commonMain — cmp-shared/utils/KoinExt.kt
  → startKoin { modules(KoinModules.allModules) }
  → WorkerKmpAuto.install()                                  // ONE commonMain call, EVERY platform:
                                                             //   builds WorkManager + WorkerRegistry from the
                                                             //   @WorkerKmpWorker sites, loads the work Koin module.
  → SyncManager.requestSync()                                // → WorkManager.enqueueAllByTag("sync", registry)
      → each sync-tagged worker enqueued unique → DataSyncWorker.doWork()
          → persister.read() → awaitAll { currencyRepo.syncWith; macroRepo.syncWith } → persister.write()
  → SyncManager.isSyncing                                    // WorkManager.isAnyWorkActiveByTag("sync") → Boolean
```

## The forced-refresh seam

The `Syncable` adopters force the Store5 cache to re-fetch via `store.stream(StoreReadRequest.fresh(key))`,
collecting the first terminal (`Data`/`Error`) emission — `fresh` bypasses cache, hits the network fetcher,
writes through `SourceOfTruth`, and a cold `stream(fresh)` COMPLETES on that first terminal, so the worker
returns promptly. (Not `asScreenStream(NETWORK_ONLY)` — that launches perpetual coroutines and never terminates.)
This ships **zero edits to `core-base/store/**`** — the seam already exists at the Store5 library level.

## How to add a Syncable adopter (picked up by `DataSyncWorker` automatically)

1. `: Syncable` on the repository interface; implement `syncWith(synchronizer)` calling
   `synchronizer.snapshotSync("…") { store.stream(StoreReadRequest.fresh(key)).first { terminal } }`.
2. Bind the impl as a `Syncable`: `@RepositoryBinding(binds = MyRepository::class, alsoBinds =
   [Syncable::class])` (the `data-ksp` generator emits the Koin `.binds(Syncable::class)`). `DataSyncWorker`
   discovers it through `getAll<Syncable>()` at runtime — **no edit to the worker**, no constructor param,
   no central list. Deleting the package removes its binding, so a stripped demo simply syncs fewer things.

## Offline-submit drafts (a separate subsystem)

Reconnect retry of offline FORM submits is `core-base/store`'s `OfflineSubmitSyncer` + `SubmitOutbox` +
`DraftInventory` (the Settings "Sync & Drafts" screen). Each draft type's reconnect watch is a
`@DataProvider(createdAtStart = true)` `OfflineSubmitSyncer<P,P>(...).start()` (see `core/data` banking/alerts
providers), started at app launch by `createEagerInstances()`. That is distinct from the `WorkScheduler`/`SyncManager`
worker layer here.

## Related

- [worker-kmp](https://github.com/MobileByteLabs/worker-kmp) — the underlying library.
- [`build-logic/.../WorkerComposeConventionPlugin.kt`](../../build-logic/convention/src/main/kotlin/WorkerComposeConventionPlugin.kt) — applied by `cmp-shared` to wire worker-kmp's app plugin + the `worker-compose-all` bundle.
- [`core-base/data/.../infra/Synchronizer.kt`](../data/src/commonMain/kotlin/kpt/core/base/data/infra/Synchronizer.kt) — the `Synchronizer` / `Syncable` / `changeListSync` / `snapshotSync` contracts.
- [`core/sync`](../../core/sync) — the fork tier: re-exports this module + holds `DataSyncWorker`.
