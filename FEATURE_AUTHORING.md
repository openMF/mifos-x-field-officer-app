# Authoring a feature end-to-end (keyed by `store_archetype`)

This is the in-template consumption contract: how to build a feature by composing the `core/**`
modules, from remote/local source all the way to the Compose screen. Pick the **row** that matches
your data behaviour (the `store_archetype`), then follow that module chain — each stage links the
module's own `CONSUMPTION.md`.

> **Before you write anything:** [`docs/architecture/CAPABILITIES.md`](docs/architecture/CAPABILITIES.md)
> lists every capability the template already provides — key-value prefs, secure storage, share,
> toast, background work, analytics, tabs — with the demo that proves each one. A feature CONSUMES
> these through `core/data` + `core/store`; `feature-layer-boundary.sh` fails one that re-implements them.

> **Registering** the feature (its routes, DI, tab, home body, startup hooks) is a separate, one-file
> step per surface — see the white-label extension seams in
> [`cmp-navigation/.../registry/README.md`](cmp-navigation/src/commonMain/kotlin/cmp/navigation/registry/README.md).
> This document is about a feature's *data flow*; that one is about *wiring it into the app shell*.

> **Source of truth.** The full archetype decision matrix + framework-API taxonomy is
> `training-layer/instructions/stream-first/latest/CORE_STORE.md` (consumed by `/kmp-implement`).
> This document is the always-present, syncable in-repo summary of *what to call*. `/kmp-implement`
> drift-detects this doc against the module source + corpus and updates it (draft PR) on change.

## The universal read path

Every read screen is the SAME shape; the archetype only changes which **store factory** and which
**source(s)** you wire:

```
DTO (core/network) ──▶ core/network (Ktorfit API + config)
                          │
                          ▼
core/database (Room @Entity/@Dao, the SourceOfTruth)  ──▶ core/store (StoreFactory.create* → Store<Key, Domain>)
                                                              │  emits core/model domain types
                                                              ▼
core/data (Repository → store.asScreenStream → ScreenDataStream<T>)
                                                              │  the stream: state + freshness + refresh/retry
                                                              ▼
ViewModel (BaseViewModel, EXPOSES the ScreenDataStream — derives with mapContent / combineContent /
           emptyIfContent / loadOnce / combineScreenStreams / switchScreenStream ON the stream;
           `S = Unit` when the stream owns the state — never `stream.state…stateIn(…)`)
                                                              │
                                                              ▼
Compose screen: ScreenContent(stream = viewModel.items) { data, freshness -> ... } inside KptScaffold
```

The ViewModel rule is enforced by `scripts/product-health/checks/vm-stream-idiom.sh` (VS-1..VS-4):
re-wrapping a stream in a `StateFlow<ScreenState<…>>`, `stateIn`-ing its `state`/`freshness`, or copying
its state into ViewModel state fails the build. A screen that needs the value outside the content slot
(a header `FreshnessIndicator`, a stateless preview seam) collects `stream.state` / `stream.freshness`
itself with an initial value — the collection lives in the screen, never in the ViewModel.

Writes add `core/domain` (pure calc on inputs) and, for offline/remote writes, a `SubmitHandler` /
`MutationScreenContent` (`core-base/store` + `core-base/ui`).

## Archetype → module chain

| `store_archetype` | store factory (`core/store`) | recipe (module chain) |
|---|---|---|
| **NETWORK_WITH_CACHE** | `StoreFactory.createStore(fetcher, sourceOfTruth)` | DTO → [core/network](core/network/CONSUMPTION.md) (Ktorfit `Fetcher`) → [core/database](core/database/CONSUMPTION.md) (Room SoT) → [core/store](core/store/CONSUMPTION.md) `createStore` → [core/data](core/data/CONSUMPTION.md) `store.asScreenStream` → ViewModel (exposes the stream) → `ScreenContent` ([core/ui](core/ui/CONSUMPTION.md)) |
| **MUTABLE** | `StoreFactory.createMutableStore(fetcher, sourceOfTruth, updater, bookkeeper)` | DTO → [core/network](core/network/CONSUMPTION.md) (writable API + `Updater`) → [core/database](core/database/CONSUMPTION.md) (SoT + `BookkeeperDao`) → [core/store](core/store/CONSUMPTION.md) `createMutableStore` → [core/data](core/data/CONSUMPTION.md) (`store.write` + read stream) → `SubmitHandler` ([core/domain](core/domain/CONSUMPTION.md) for input calc) → ViewModel → `MutationScreenContent` |
| **OFFLINE_LOCAL_ONLY** | `StoreFactory.createOfflineStore(sourceOfTruth)` | [core/model](core/model/CONSUMPTION.md) → [core/database](core/database/CONSUMPTION.md) (Room `@Dao`, no fetcher) → [core/store](core/store/CONSUMPTION.md) `createOfflineStore` → [core/data](core/data/CONSUMPTION.md) (`asScreenStream` + `dao.upsert`) → ViewModel → `ScreenContent` ([core/ui](core/ui/CONSUMPTION.md)) |
| **NETWORK_ONLY** | `StoreFactory.createStore(...)` + `FetchPolicy` (skip SoT) | DTO → [core/network](core/network/CONSUMPTION.md) (`Fetcher`) → [core/store](core/store/CONSUMPTION.md) `createStore` (no persisted SoT / fetch-always policy) → [core/data](core/data/CONSUMPTION.md) `asScreenStream` → ViewModel → `ScreenContent` ([core/ui](core/ui/CONSUMPTION.md)) |
| **CACHE_ONLY** | `StoreFactory.createStore(...)` reading SoT only | [core/database](core/database/CONSUMPTION.md) (Room SoT) → [core/store](core/store/CONSUMPTION.md) `createStore` (`FetchPolicy` cache-only, no network) → [core/data](core/data/CONSUMPTION.md) `asScreenStream` → ViewModel → `ScreenContent` ([core/ui](core/ui/CONSUMPTION.md)) |
| **PERIODIC** | `StoreFactory.createStore(...)` + `@StoreProvider(ttl = …)` | DTO → [core/network](core/network/CONSUMPTION.md) (`Fetcher`) → [core/database](core/database/CONSUMPTION.md) (SoT + `FetchedAtDao` for TTL) → [core/store](core/store/CONSUMPTION.md) `createStore` (registry TTL drives refresh) → [core/data](core/data/CONSUMPTION.md) `asScreenStream` → ViewModel → `ScreenContent` ([core/ui](core/ui/CONSUMPTION.md)) |
| **MEMORY_ONLY** | `StoreFactory.createMemoryStore(fetcher)` | DTO → [core/network](core/network/CONSUMPTION.md) (`Fetcher`) → [core/store](core/store/CONSUMPTION.md) `createMemoryStore` (in-memory, no SoT) → [core/data](core/data/CONSUMPTION.md) `asScreenStream` → ViewModel → `ScreenContent` ([core/ui](core/ui/CONSUMPTION.md)) |
| **LOAD_ONCE** | `StoreFactory.createStore(...)` + `asLoadOnceStream` | [core/model](core/model/CONSUMPTION.md) / DTO → [core/network](core/network/CONSUMPTION.md) or [core/domain](core/domain/CONSUMPTION.md) → [core/store](core/store/CONSUMPTION.md) `createStore` → [core/data](core/data/CONSUMPTION.md) `store.asLoadOnceStream(...)` (fetch once, no live refresh) → ViewModel → `ScreenContent` ([core/ui](core/ui/CONSUMPTION.md)) |

## Cross-cutting recipes (beyond the read path)

Patterns that span the module chain, each with the framework symbol that owns it and the shipped demo
that proves it. Compose these onto the read path above — do not re-implement them
(`feature-layer-boundary.sh` fails a feature that does).

| Recipe | API (module · symbol) | Shipped demo |
|---|---|---|
| **Submit a mutation** (optimistic write, retry) | [core-base/store](core-base/store/CONSUMPTION.md) · `SubmitHandler` + `MutationScreenContent` | `feature/loans` detail (`LoanDetailViewModel`) |
| **Offline-resilient form** (part-filled draft survives process death, resumes anywhere) | [core-base/store](core-base/store/CONSUMPTION.md) · `DraftSubmitHandler` | `feature/loans` edit (`EditLoanViewModel`) · `feature/calculators` wizard (`LoanCalcWizardViewModel`) |
| **Batch submit** (one action drains many pending drafts) | [core-base/store](core-base/store/CONSUMPTION.md) · `BatchSubmitHandler` | `feature/bills` list (`BillRemindersListViewModel`) |
| **Sync conflicts** (server-vs-local, a resolve inbox) | [core-base/store](core-base/store/CONSUMPTION.md) · `ConflictInbox` | `feature/settings` Sync & drafts (`ConflictInboxViewModel`) |
| **Owner-scoped cache** (partition cached rows by signed-in owner; logout / profile-switch purges only that owner) | [core-base/store](core-base/store/CONSUMPTION.md) · `OwnerScopedStore` | `core/data` owner providers (`DemoCurrentOwnerProviders`) |
| **Realtime push into a store** (WebSocket / SSE / FCM-data merge) | [core-base/store](core-base/store/CONSUMPTION.md) · `PushStoreAdapter` | pending — `push-store` is `api-only` (KMPPT-136, no live source yet); the API is ready for a fork |
| **Adaptive list-detail panes** (one pane < 840dp, two from 840dp) | [core-base/designsystem](core-base/designsystem/CONSUMPTION.md) · `AdaptiveListDetailPaneScaffold` | `feature/loans` (`PersonalLoansListScreen`) |
| **On-device security / app lock** (passcode lockout ladder, biometric unlock, secure wipe, tamper notice) | [core-base/security](core-base/security/CONSUMPTION.md) · `SecureVault` + `FailedAttemptTracker` + `SecureAuthManager` + `SecureWiper` | `feature/applock` (`AppLockController` in `core/data`) · Settings → Privacy device-security notice (`DeviceIntegrity`) |

## Pure-compute features (no store)

A calculator/tool feature with no persisted or remote data skips the store chain entirely:

```
User input → ViewModel → core/domain (EmiCalculator / AffordabilityCalculator / CalculateEmiUseCase)
           → fold result into UiState → ScreenContent (core/ui)
```

See [core/domain/CONSUMPTION.md](core/domain/CONSUMPTION.md) (canonical: feature/emi-calculator, feature/calculators).

## Wiring checklist (every archetype)

1. Domain type in [core/model](core/model/CONSUMPTION.md); DTO in [core/network](core/network/CONSUMPTION.md); `@Entity`/`@Dao` in [core/database](core/database/CONSUMPTION.md) when it persists.
2. `provide<Name>Store` annotated `@StoreProvider(id = …, logout = …)` — the qualifier, TTL, cache keys,
   Koin binding and logout registration are all GENERATED from it; there is no wiring step ([core/store](core/store/CONSUMPTION.md)).
3. Repository interface + `Impl` annotated `@RepositoryBinding` (the Koin binding is GENERATED — never a hand-written `single<XRepository>`), exposing a `ScreenDataStream<T>` and NO raw `Flow<…>` read beside it ([core/data](core/data/CONSUMPTION.md)).
4. `BaseViewModel` EXPOSING the `ScreenDataStream<UiState>` — derived on the stream with `mapContent` / `combineContent` / `emptyIfContent`; `S = Unit` when the stream owns the state; never `stream.state…stateIn(…)`, never an `init { stream.state…launchIn(…) }` side-collector — a one-shot reaction (analytics, prefetch) is `.onFirstContent { … }` on the stream (`vm-stream-idiom.sh` VS-1..VS-5).
5. Screen renders via `ScreenContent(stream = viewModel.<name>)` inside `KptScaffold`, nav entries as `NavigationItem` ([core/ui](core/ui/CONSUMPTION.md)).
6. Preferences (settings/session flags) go through [core/datastore](core/datastore/CONSUMPTION.md), NOT the store/database chain.
