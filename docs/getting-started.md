# Create a New App from the Template

The starting point for turning `kmp-project-template` into your own branded Kotlin
Multiplatform app across **Android, iOS, Desktop and Web**. This page gives the fastest
path and links the authoritative deep guides; it does not re-derive their steps.

> **In short:** use the template → fill `app-profile/` and run `syncForkConfig` → build and
> run → author your features → periodically sync upstream improvements.

---

## Prerequisites

- **JDK 17+** and a recent **Android Studio** or **IntelliJ IDEA**.
- **Xcode** (only for the iOS / macOS targets, on macOS).
- **Git**.

## 1. Get the template

On GitHub, click **Use this template** on `openMF/kmp-project-template` to create your own
repository (or fork it), then clone:

```bash
git clone https://github.com/<you>/<your-app>.git
cd <your-app>
```

## 2. Brand it — `app-profile/` is the single source of truth

Every brand-touching value — app id, display name, version, org details, endpoints, icons —
is single-sourced from **`app-profile/`** (`app.yaml` + `platforms/**/*.yaml`), which is
fork-owned. You never hand-edit the generated platform files.

1. Edit `app-profile/app.yaml` (identity, endpoints, demo creds) and `app-profile/platforms/**`.
2. Drop any fork icons into `app-profile/icons/` (see `app-profile/icons/README.md` for the
   per-platform name mapping).
3. Propagate everything to every platform:

```bash
./gradlew syncForkConfig
```

`syncForkConfig` regenerates the derived build bridge and writes the Android `applicationId`,
iOS bundle id, display name, Firebase config, `fastlane/Appfile`, icons, and more — from
`app-profile/` outward. Edit `app-profile/` again and re-run it at any time.

For the field-by-field walkthrough (with rationale and gotchas), see the
[Fork Quickstart](architecture/tree/app-profile/fork-quickstart.md). The convenience script
`scripts/white-label/fork-init.sh` bootstraps identity in one command — the quickstart covers it.

## 3. (Optional) Keep, rebrand, or remove the demo

The bundled demo features (loan tracker, bill reminders, interest-rate watcher, calculators,
macro indicators) exist to **showcase the 8 Store5 archetypes** end-to-end. You can keep them,
swap their per-feature branding, or remove the ones you don't need — the Fork Quickstart shows
the customizer command for stripping the demo down to a clean, branded, compiling shell.

## 4. Build and run

```bash
./gradlew assembleDebug build     # build all platforms (debug)
./gradlew test                    # run the tests
```

Then run the target you want:

- **Android** — run the `cmp-android` app from your IDE (release: `./gradlew :cmp-android:assembleRelease`).
- **Desktop** — `./gradlew packageReleaseDistributionForCurrentOS`.
- **Web** — `./gradlew $(bash deployment/_shared/scripts/web-target.sh task)` (task resolved from `app-profile#web.target`; default `compatibility` = Kotlin/Wasm + Kotlin/JS fallback).
- **iOS** — open `cmp-ios/iosApp.xcodeproj` in Xcode and run on a simulator or device (the
  shared Compose framework is wired via `cmp-ios/Package.swift` + the embed Run-Script phase).

## 5. Build your app

- Author features and **declare each feature's `store_archetype`** (one of the 8 Store5
  archetypes) in its `feature_profile`; code generation emits the matching `core/store` data
  layer and registers it — there is no DI module to edit.
- Brand screen states (loading / empty / error / content) in `core/store` via
  `ForkScreenStateDefaults`; do **not** modify `core-base/store` or `core-base/ui` (they're
  framework-shared and upgrade cleanly).
- The bundled `feature/{home,profile,settings}` starters are yours to replace.

The authoritative end-to-end loop — fork → `syncForkConfig` → declare archetype → codegen →
build → sync — is the **Canonical consumer walkthrough** in the
[Consumer App Migration Guide](architecture/cross-cutting/consumer-app-migration-guide.md).

## 6. Keep up with template improvements

Periodically pull upstream white-label improvements without losing your fork's work by running
the framework's `kmp-project-template-sync` command (engine: `scripts/white-label/sync-dirs.sh`).
Your fork-owned files (`app-profile/`, the starters, your `Fork*` code) are never overwritten —
see [Customization Surface](architecture/cross-cutting/customization-surface.md) for exactly
what you own versus what the template supplies.

---

## Where to go deeper

| Guide | Covers |
|---|---|
| [Fork Quickstart](architecture/tree/app-profile/fork-quickstart.md) | Long-form day-1 checklist — every identity field, demo removal, platform flow |
| [Consumer App Migration Guide](architecture/cross-cutting/consumer-app-migration-guide.md) | The canonical white-label loop + adopting Room 3 / Store 5 / Security |
| [Customization Surface](architecture/cross-cutting/customization-surface.md) | What you own vs. what the template supplies (so syncs never clobber your code) |
| [Architecture Overview](architecture/ARCHITECTURE.md) | How the layers (`core-base`, `core`, `feature`, `cmp-*`) fit together |
| [Deployment Bootstrap](../deployment/BOOTSTRAP.md) | Shipping to the app stores — the 18 deployment targets |
| [Onboarding](onboarding.md) | Contributing to the template itself (for maintainers) |
