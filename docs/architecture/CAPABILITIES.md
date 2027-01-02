# Capabilities — look here FIRST

Before writing anything, find the need below. If it is here, the template already provides it:
read the **entry**, then the **showcase** (a demo that uses it end to end), then its module's
`CONSUMPTION.md`. Build on it. Do not re-implement it inside a feature module —
`scripts/product-health/checks/feature-layer-boundary.sh` fails the build when a feature imports
or constructs infrastructure the core layers already own.

The machine-readable source of truth is [`core/CAPABILITIES.yaml`](../../core/CAPABILITIES.yaml);
`scripts/product-health/checks/capability-coverage.sh` verifies every row against the source (entry
declares the symbol, every showcase still calls it, every `core/*` module is claimed, every public
`core-base` source file is claimed by a row or declared plumbing, every `api-only` row names the story
that gives it a showcase) and that every id below is listed here. This page is the readable twin —
same ids, same order. `scripts/product-health/checks/core-base-utilization.sh` then asks the question
from the other side: for every public `core-base` type, does anything outside its module call it? A
type nothing calls must be an owned gap (`api-only` + `planned_in`) or declared plumbing.

**Status** · `showcased` a demo exercises it top to bottom · `api-only` provided and tested, with a
stated reason no demo calls it and the Jira story (`planned_in`) that will — or `structural` when the
template cannot show it · `seam` a fork-owned extension point the template ships empty on purpose.

Rows marked **api-only → KMPPT-nnn** are the backlog of the core-base full-utilization epic
(KMPPT-122): each becomes `showcased` when its Money Toolkit feature lands.

## The one shape every feature follows

```
core/network (API)  ─┐
core/database (SoT) ─┼─▶ core/store (archetype) ─▶ core/data (Repository → ScreenDataStream)
core/datastore ──────┘                                      │
                                       ViewModel EXPOSES the stream (derives on it; never stateIn)
                                                            │
                                   Screen: ScreenContent / MutationScreenContent / PagingScreenContent
```

A feature module depends on `core/data`, `core/store`, `core/model`, `core/domain`, `core/ui`,
`core/common` (and `core/sync`, `core/firebase`, `core/platform` when it needs them) — never on
`core/network`, `core/database`, `core/datastore` or any `core-base/*` infrastructure directly.

## Reading data

| id | need | module · entry | status |
|---|---|---|---|
| `offline-first-read-stream` | show data with loading / empty / error / offline decided for you | `core-base/store` · `ScreenDataStream` | showcased — `LoanRepository`, `PersonalLoansListViewModel` |
| `stream-operators` | derive / combine / filter streams WITHOUT leaving the stream | `core-base/store` · `ScreenDataStreamOperators.kt` | showcased — `HomeViewModel` |
| `dynamic-key-stream` | a read whose key changes at runtime (selected country) | `core-base/store` · `switchScreenStream` | showcased — `CountryMacroViewModel` |
| `store-archetypes` | cache + fetch policy per source (8 archetypes) | `core-base/store` · `StoreFactory` | showcased — `CoinMarketsStore`, `UserDataStore` |
| `store-provider-codegen` | register a store — qualifier, TTL, keys, DI, logout purge generated | `core-base/store` · `@StoreProvider` | showcased — `UserDataStore` |
| `fork-screen-state-visuals` | brand loading / empty / error visuals once | `core/store` · `ForkScreenStateDefaults` | showcased — `KptScreenStateDefaults` |
| `paging-stream` | infinite-scroll list from a paged API | `core-base/store` · `PagingScreenStream` | showcased — `CryptoRepository` |

## Writing data

| id | need | module · entry | status |
|---|---|---|---|
| `submit-handler` | a simple mutation with Submitting / Submitted / Failed | `core-base/store` · `SubmitHandler` | showcased — `LoanDetailViewModel` |
| `draft-submit` | a form that survives process death and offline | `core-base/store` · `DraftSubmitHandler` | showcased — `EditLoanViewModel` |
| `offline-submit-replay` | replay pending drafts when online | `core-base/store` · `OfflineSubmitSyncer` | showcased — `EditLoanViewModel` |
| `mutation-gateway` | may this write run now? (offline, blocked, confirm) with the reason | `core-base/store` · `MutationGateway` | showcased — `CloudTodoScreen` |
| `conflict-inbox` | keep sync conflicts and let the user resolve them | `core-base/store` · `ConflictInbox` | showcased — `ConflictInboxViewModel` |
| `batch-submit` | N payloads as one action — all-or-nothing or independent | `core-base/store` · `BatchSubmitHandler` | showcased — `BillRemindersListViewModel` (mark N bills paid, Independent mode) |
| `form-draft-resume` | leave a form half-filled, come back to it | `core-base/store` · `FormDraftRepository` | showcased — `EditLoanViewModel` (add mode: "Save & exit" keeps a resume-only draft via `FormDraftSlot`; Resume / Discard; cleared on save) |
| `idempotent-submit` | retry a create without duplicating it | `core-base/store` · `IdempotencyKey` | showcased — `CloudTodoStore` + `CloudTodoIdempotency` (every PUT carries one `Idempotency-Key` per intent, reused on the Bookkeeper replay, rotated once landed) |
| `delete-sync` | delete now, propagate when online, reconcile | `core-base/store` · `DeleteSync` | showcased — `CloudTodoRepositoryImpl.delete` over a `DeleteSync` built in `CloudTodoDataProviders` (own delete-tombstone bookkeeper; `CloudTodoSyncOrchestrator` replays `retry` on reconnect; Deleted · synced / queued outcomes in `CloudTodoScreen`) |
| `push-store` | realtime channel → store (insert / merge / delete) | `core-base/store` · `PushStoreAdapter` | api-only → KMPPT-136 |
| `owner-scoped-store` | partition cached records by the signed-in owner | `core-base/store` · `OwnerScopedStore` | showcased — `provideCloudTodoListStore` (`@StoreProvider(scope = Owner)`, store-ksp wraps it in `OwnerScopedStore`) + `provideCurrentOwner` over the Profile tab's `DemoAccountStore`; switching the demo account re-streams Cloud Todo's "My todos" |
| `freshness-bands` | fresh / aging / stale, rolled up to the worst | `core-base/store` · `FreshnessBand` | showcased — `RateHistoryScreen` |
| `mutation-stream` | one stream carrying the list and its in-flight mutation | `core-base/store` · `ScreenWithMutationStream` | showcased — `WatchlistViewModel` (`createScreenWithMutation(readStream = …)` over the local list; inline remove renders as a per-row progress star or a failure banner from the same `CombinedState`) |
| `mutable-store-bookkeeping` | write-through store with conflict bookkeeping | `core-base/database` · `BookkeeperDao` | showcased — `CloudTodoStore` |

## Persistence

| id | need | module · entry | status |
|---|---|---|---|
| `room-source-of-truth` | persist entities locally | `core/database` · `LoanDao` | showcased — `LoansStore` |
| `schema-migrations` | evolve the schema without losing data | `core/database` · `MigrationSpec8to10` | showcased — `app-profile/migration-ledger.yaml` |
| `key-value-preferences` | remember a flag / choice / token — NOT a table, NOT a store | `core/datastore` · `UserPreferencesRepository` | showcased — `UserDataRepositoryImpl` |
| `fork-preferences` | add YOUR preferences beside the framework's | `core/datastore` · `ForkPreferencesRepository` | seam |
| `device-scoped-state` | state that belongs to the device, not the user | `core/datastore` · `AppLockStore` | showcased — `AppLockController` |
| `database-schema-codegen` | declare entity / DAO / converter; database, naming and key wired | `core-base/database` · `@DbEntity` | showcased — `CoinDetailEntity` |
| `raw-sql` | a statement Room cannot express | `core-base/database` · `RawSqlConnection` | `core/data` `RoomDatabaseMaintenance` → Settings → Developer tools (PRAGMA health + optimize) |
| `secure-settings` | encrypted key-value store + JSON helper | `core-base/datastore` · `SecureSettingsFactory` | showcased — `cmp-web` `Main` |
| `sync-state-persistence` | remember when a sync last ran | `core-base/datastore` · `SyncStatePersister` | showcased — `DataSyncWorker` |

## Network

| id | need | module · entry | status |
|---|---|---|---|
| `api-binding-codegen` | call a REST endpoint — client, base URL, headers, DI generated | `core-base/network` · `@ApiBinding` | showcased — `WorldBankApi` |
| `network-access-points` | declare an endpoint once in app-profile, read it typed | `core/network` · `AppAccessPoints` | showcased — `NetworkModule` |
| `network-auth-header-showcase` | an API with a declared + runtime auth header | `core/network` · `FineractApi` | `core/data` `SandboxFineractSession` → Settings → Developer tools sandbox sign-in |
| `app-server-config` | resolve the backend instance a user talks to | `core/network` · `ServerInstanceApi` | api-only |
| `access-point-registry` | the typed registry behind app-profile's access points | `core-base/network` · `AccessPointRegistry` | showcased — `NetworkModule` |
| `auth-token-bridge` | stored credential → Authorization header; react to 401 | `core-base/network` · `AuthTokenSource` | showcased — `AuthTokenBridge` |
| `dynamic-base-url` | re-point an origin at runtime | `core-base/network` · `DynamicBaseUrlPlugin` | showcased — `NetworkModule` |
| `runtime-network-config` | user / developer server picker, persisted overrides | `core-base/network` · `NetworkConfigRepository` | `core/data` `NetworkConfigServerSwitcher` → Settings → Developer tools server picker |
| `network-monitor` | know whether the device is online | `core-base/data` · `NetworkMonitorContract` | showcased — `CurrencyRatesViewModel` |

## Domain

| id | need | module · entry | status |
|---|---|---|---|
| `domain-model` | the app's own shapes | `core/model` · `Loan` | showcased — `LoanRepository` |
| `pure-calculation` | a computation with no I/O | `core/domain` · `computeEmi` | showcased — `LoanCalcWizardViewModel` |
| `repository-binding-codegen` | compose a repository, DI generated | `core-base/data` · `@RepositoryBinding` | showcased — `CryptoRepositoryImpl` |
| `formatting` | money / dates / durations, locale-aware | `core/common` · `formatGrouped` | showcased — `HomeDashboard` |
| `parcelize` | wizard state across process death, one annotation | `core-base/common` · `@Parcelize` | api-only → KMPPT-134 |
| `dispatchers` | a dispatcher without naming `Dispatchers.IO` | `core-base/common` · `DispatcherManager` | showcased — `UserLogoutManagerImpl` |

## Security

| id | need | module · entry | status |
|---|---|---|---|
| `secure-vault` | a secret on device in platform-secure storage | `core-base/security` · `SecureVault` | showcased — `AppLockStore`, `UserPreferencesRepositoryImpl` |
| `biometrics` | Face ID / fingerprint unlock | `core-base/security` · `BiometricAuthenticator` | showcased — `AppLockWiringModule` |
| `app-lock-gate` | lock the app on return to foreground | `core/data` · `AppLockGate` | showcased — `AppLockViewModel`, `AppLockGateImpl` |
| `session` | the signed-in session and its expiry | `core-base/security` · `SessionManager` | showcased — `AppLockGate` |
| `security-gate` | gate the UI on lock state; deep-link validation, secure nav, certificate pins | `core-base/security` · `SecurityGate` | showcased — `AppLockGate` |
| `passcode-lockout` | passcode hash, failed attempts, lockout countdown, wipe after N | `core-base/security` · `FailedAttemptTracker` | `core/data` `AppLockController` (ladder + SecureAuthManager + SensitiveString) · `feature/applock` lock-screen countdown |
| `tamper-detection` | rooted / debugger notice | `core-base/security` · `TamperDetector` | `core/data` `TamperDeviceIntegrity` → `feature/settings` Privacy sheet notice |
| `secure-wipe` | erase every local trace and prove it | `core-base/security` · `SecureWiper` | `core/data` `AppLockController` (wipe after N wrong passcodes; credential buffers scrubbed) |
| `release-build-flag` | is this a release build? | `core-base/security` · `declareReleaseBuild` | showcased — `KoinExt` |
| `field-encryption` | encrypt one column at rest | `core-base/crypto` · `FieldEncryptor` | showcased — `ChargeTypeConverters` |
| `logout-purge` | wipe caches and drafts on sign-out | `core-base/store` · `StoreCacheManager` | showcased — `UserLogoutManagerImpl` |

## Background work

| id | need | module · entry | status |
|---|---|---|---|
| `background-work` | work that outlives the screen | `core-base/sync` · `WorkScheduler` | showcased — `BillNotificationGateway`, `LoanReminderUseCase` |
| `local-notifications` | post a local notification | `core-base/sync` · `NotificationWorker` | showcased — `ForkWorkerDeclarations` |
| `sync-manager` | sync now, is one running, drain drafts | `core-base/sync` · `SyncManager` | showcased — `LoansModule` |
| `notifier` | notify now / after / periodically from common code | `core-base/sync` · `Notifier` | `feature/bills` `BillNotificationGateway` schedules + cancels each reminder through the façade |
| `data-sync-worker` | refresh every Syncable repository in the background | `core/sync` · `DataSyncWorker` | showcased — `KoinExt` |
| `syncable-repository` | take part in the background sync | `core-base/data` · `Syncable` | showcased — `CurrencyRepository` |

## Observability

| id | need | module · entry | status |
|---|---|---|---|
| `analytics-per-feature` | record what users do, banded, through one tracker per feature | `core/firebase` · `LoansAnalyticsTracker` | showcased — `PersonalLoansListViewModel`, `EditLoanViewModel` |
| `analytics-cross-cutting` | login / session / sync / performance events | `core/firebase` · `KptAnalyticsTracker` | api-only |
| `firebase-bootstrap` | Firebase initialised once from app-profile | `core-base/firebase` · `firebaseModule` | showcased — `KoinModules` |
| `crash-reporting` | record a non-fatal with context | `core-base/observability` · `CrashReporter` | showcased — `CloudTodoSyncOrchestrator` |

## Platform

| id | need | module · entry | status |
|---|---|---|---|
| `share` | share text / URL / file / image | `core-base/platform` · `ShareManager` | `feature/loans` detail → Share icon hands the loan summary to the OS share sheet (`shareText`) |
| `open-url` | open web / mail / phone / maps | `core-base/platform` · `UrlLauncher` | showcased — `PrivacySheet` |
| `system-intents` | app settings, create document, pick file | `core-base/platform` · `IntentManager` | Settings → Privacy "Open system settings" (`openAppSettings`); pickers await a fork Activity |
| `app-review` | ask for a store review | `core-base/platform` · `AppReviewManager` | showcased — `AppViewModel` |
| `in-app-update` | prompt for / apply an update | `core-base/platform` · `AppUpdateManager` | showcased — `AppViewModel` |
| `fork-platform-config` | tune a platform capability per fork | `core/platform` · `AppReviewConfig` | showcased — `AppViewModel` |
| `platform-context` | provide every platform manager to the composition once, from the expect/actual app context | `core-base/platform` · `LocalManagerProvider` | showcased — `SharedApp` |
| `memory-pressure` | release caches on memory pressure | `core-base/platform` · `GarbageCollectionManager` | showcased — `AppViewModel` |

## UI

| id | need | module · entry | status |
|---|---|---|---|
| `screen-content` | render a read stream with framework-owned states + retry | `core-base/ui` · `ScreenContent` | showcased — `LoanDetailScreen` |
| `mutation-screen` | read stream + submit state in one wrapper | `core-base/ui` · `MutationScreenContent` | showcased — `AddOrEditLoanScreen` |
| `paging-screen` | infinite-scroll list UI | `core-base/ui` · `PagingScreenContent` | showcased — `CoinMarketsScreen` |
| `dashboard-cards` | N independent cards, one progress rollup | `core-base/ui` · `IndependentCardLayout` | showcased — `CountryMacroScreen` |
| `freshness-indicator` | how stale cached data is | `core-base/ui` · `FreshnessIndicator` | showcased — `HomeDashboard` |
| `app-scaffold` | screen frame with top bar, pull-to-refresh, toast host | `core/ui` · `KptScaffold` | showcased — `SyncAndDraftsScreen` |
| `toast` | a transient message: ViewModel emits a one-shot event, the screen localizes + dispatches, the shell renders | `core-base/designsystem` · `ToastDispatcher` | showcased — `PersonalLoansListScreen` (event from `PersonalLoansListViewModel`) |
| `design-primitives` | cards, hero blocks, chips | `core-base/designsystem` · `AppCard` | showcased — `LoanDetailScreen` |
| `brand-theme` | brand colours, type, spacing as tokens | `core/designsystem` · `KptTheme` | showcased — `ComposeApp` |
| `localized-strings` | every string in composeResources, 20 locales | `feature/*/composeResources` | showcased — `feature/loans` |
| `refreshable-screen` | pull to refresh a read stream, banner while cached content stays | `core-base/ui` · `RefreshableScreenContent` | `feature/currency-rates` rates list |
| `screen-state-cta` | an empty / error state that offers a next step | `core-base/ui` · `ScreenStateCta` | `feature/macro` per-card empty slot ("Pick another country") |
| `data-freshness-indicator` | "updated 2 m ago · stale" chip bound to a freshness band | `core-base/ui` · `DataFreshnessIndicator` | `feature/rates` aggregate refreshing banner |
| `submit-button` | the one SubmitState-driven submit button | `core-base/ui` · `SubmitButton` | `feature/loans` · `feature/bills` · `feature/alerts` form submits |
| `form-draft-banner` | resume / discard banner for a saved form draft | `core-base/ui` · `FormDraftBanner` | showcased — `AddOrEditLoanScreen` (add mode, above the fields; PENDING drafts stay with `DraftResolutionPrompt`) |
| `draft-picker` | list pending drafts; open, retry or discard | `core-base/ui` · `DraftPickerList` | showcased — `SyncAndDraftsPreview` |
| `base-viewmodel` | ViewModel base: one-shot events, background bus, lifecycle effects | `core-base/ui` · `BaseViewModel` | showcased — `LoanDetailViewModel` |
| `connectivity-banner` | offline banner inside the affected screen | `core-base/ui` · `KptConnectivityBanner` | showcased — `RootNavScreen` |
| `gestures` | long-press / double-tap / multi-tap modifiers | `core-base/ui` · `detectLongPressGesture` | showcased — `BillRemindersListScreen` (long-press a row enters selection) |
| `app-info` | version, build, app name for About | `core-base/ui` · `AppInfo` | showcased — `SettingsScreen` |
| `image-loading` | one Coil image loader, provided once | `core-base/ui` · `LocalImageLoaderProvider` | showcased — `SharedApp` |
| `performance-signals` | first-draw + scroll-jank reporting | `core-base/ui` · `TrackScrollJank` | showcased — `JankStatsExtensions` (androidMain) |
| `shared-element` | shared-element transition list ↔ detail | `core-base/ui` · `sharedElementModifier` | `feature/loans` row title → detail title |
| `top-app-bars` | small / centered / medium / large / search / profile / settings bars | `core-base/designsystem` · `KptTopAppBar` | showcased — `KptForkScaffold` |
| `theme-tokens` | the token contract a brand theme fills | `core-base/designsystem` · `KptTheme` (core-base) | showcased — `core/designsystem` `KptTheme` |
| `motion` | named motion specs + bounce / reveal / stagger animations | `core-base/designsystem` · `KptAnimationSpecs` | `feature/bills` summary hero bounce · `feature/loans` detail-pane reveal |
| `charts` | bar / donut / sparkline geometry | `core-base/designsystem` · `BarGeometry` | showcased — `KptBarChart` |
| `adaptive-layout` | window width class → compact / medium / expanded | `core-base/designsystem` · `WindowWidth` | showcased — `SecurityContent` (applock) |
| `adaptive-panes` | list + detail side by side; supporting pane | `core-base/designsystem` · `AdaptiveListDetailPaneScaffold` | `feature/loans` `PersonalLoansListScreen` |
| `adaptive-navigation-suite` | bar / rail / drawer by width | `core-base/designsystem` · `AdaptiveNavigationSuiteScaffold` | `cmp-navigation` `KptRootScaffold` |
| `grid-layouts` | grid, masonry, flow row / column, stack | `core-base/designsystem` · `KptGrid` | `feature/home` tools grid · `feature/calculators` scenario grid (+ `KptFlowRow` chips in bills, rate history) |
| `component-dsl` | component contract + registry-driven renderer | `core-base/designsystem` · `KptComponent` | seam — kept for forks (contract: CONSUMPTION §5; registry/renderer: config-driven UI), no template demo by design |

## App shell

| id | need | module · entry | status |
|---|---|---|---|
| `feature-destination` | put a feature's screens on the signed-in graph — annotate | `core-base/ui` · `@FeatureDestination` | showcased — `RatesNavigation` |
| `screen-transitions` | push / stay / slide / root-push / shared-axis / fade-through per destination | `core-base/ui` · `composableWithPushTransitions` | showcased — `LoansNavigation` |
| `feature-tab` | give a feature a bottom-nav tab — annotate | `core/ui` · `@FeatureTab` | showcased — `RatesTab` |
| `tabs-seam` | decide which tabs the app has — including none | `cmp-navigation` · `ForkTabRegistry` | showcased — `AuthenticatedNavbarNavigationScreen` |
| `features-seam` | wire cross-feature links | `cmp-navigation` · `ForkFeatureRegistry` | showcased — `AuthenticatedNavigation` |
| `app-root-seam` | theme override, SDK wrap, root replacement, sign-in screen | `cmp-navigation` · `ForkAppShell` | showcased — `ComposeApp` |
| `startup-hooks` | run something once at app start | `cmp-navigation` · `ForkInitializers` | showcased — `KoinExt` |
| `deep-links` | open a screen from a URL / widget / notification | `cmp-navigation` · `ForkDeepLinkRegistry` | seam |

### No bottom bar?

`ForkTabRegistry.tabs` IS the tab design. A single-screen app sets it to one tab; the shell draws no
navigation surface when fewer than two tabs exist (never a one-item bar). Codegen derives the list
from `app-shell.yaml#bottom_navigation` — `enabled: false` yields the single tab.

## Not in the template (yet)

- **Runtime permissions** (camera, location, notifications on Android 13+) — no shared abstraction.
  A fork adds the expect/actual pair under `core/platform` (RULE-KMP-COMMONMAIN-FIRST-001); the
  framework's `kmp-platform-gen` emits it per feature.
- **Authentication / login** — the template ships signed-in with no backend of its own. `ForkAppShell.rootDestinations`
  is where a sign-in screen goes; `SessionManager`, `AuthTokenBridge` and `app-server-config` are the pieces it wires.
