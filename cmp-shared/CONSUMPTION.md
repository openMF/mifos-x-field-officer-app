# Consuming `cmp-shared` in a fork

`cmp-shared` is the aggregator every platform entry point calls into: `initKoin()` for DI startup
and `SharedApp` for the root UI. It is where per-platform app classes (`AndroidApp`, `main.kt`,
`Application.kt`/`Main.kt`, `ViewController.kt`) converge into one commonMain call each.

## What's here

- **`SharedApp`** (`SharedApp.kt`) — the `@Composable` every platform renders. Wraps
  `cmp-navigation`'s `ComposeApp` in `LocalManagerProvider` + `LocalImageLoaderProvider`. Takes the
  platform callbacks (`updateScreenCapture`, `handleRecreate`, `handleThemeMode`,
  `handleAppLocale`, `onSplashScreenRemoved`) and forwards them.
- **`initKoin()`** (`utils/KoinExt.kt`) — the single per-platform DI entrypoint. Starts Koin with
  `KoinModules.allModules`, then runs `WorkerKmpAuto.install()` (worker-kmp codegen shim —
  wires every cross-module `@WorkerKmp` worker on every platform from this one commonMain call),
  `initSyncNotifier()` (KMPNotifier local-notification setup), and
  `ForkInitializers.runAll()` (the fork's registered startup hooks).
- **(no central manifest)** — the base workers self-annotate `@WorkerKmp` in their own modules
  (`DataSyncWorker` + `DraftDrainWorker` in `core/sync`, `NotificationWorker` in `core-base/sync`);
  worker-kmp 4.0.16 synthesizes the registration-only codegen model from the cross-module scan when
  KSP emits none, so `cmp-shared` carries no worker-app annotation of its own.
- **`ForkWorkerDeclarations.kt`** — the fork-owned (`owner: fork`) seam; the worker-app plugin scans
  commonMain for any `@WorkerKmpWorker` here and aggregates it alongside the self-annotated set. Ships
  as a no-op anchor (`forkWorkerDeclarations()`) — a fork's primary path is to annotate `@WorkerKmp` in
  the worker's own module; this seam stays for the explicit central-listing path.
- **`nativeMain/ViewController.kt`** — the iOS export point `cmp-ios/ContentView.swift` calls
  (`ViewControllerKt.viewController()`).

## What a fork touches

- **Background workers** — annotate the worker class `@WorkerKmp(tags = [...])` in its OWN module
  (primary path); or, to list one centrally, annotate `forkWorkerDeclarations()` in
  `ForkWorkerDeclarations.kt` with `@WorkerKmpWorker(MyWorker::class, tags = [...])`.
- **Startup hooks, features, tabs, dashboard** — these are NOT wired here; they go through
  `cmp-navigation`'s registries (`ForkInitializers`, `ForkFeatureRegistry`, `ForkBackboneRegistry`,
  `ForkTabRegistry`), which `initKoin()`/`ComposeApp` read from.

## What to leave to sync

`SharedApp` and `initKoin()` are template infrastructure — a template sync full-copies them while
`ForkWorkerDeclarations.kt` survives untouched.

Symbols: SharedApp, initKoin, koinConfiguration, forkWorkerDeclarations
