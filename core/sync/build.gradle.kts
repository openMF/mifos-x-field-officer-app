/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
plugins {
    alias(libs.plugins.kmp.library.convention)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // worker-kmp core — DataSyncWorker extends CoroutineWorker. MUST be `api`: the generated
            // register<DataSyncWorker>{…} code in cmp-shared resolves the supertype + the worker's public
            // constructor param types, so they must reach cmp-shared's compile classpath transitively.
            api(libs.worker.kmp)

            // worker-kmp app annotations — carries @WorkerKmp (io.github.mobilebytelabs.worker.app).
            // DataSyncWorker + DraftDrainWorker self-annotate @WorkerKmp(tags = […]) HERE and the worker-app
            // Gradle plugin (applied on cmp-shared) scans this module's commonMain cross-module to aggregate
            // them into the single WorkerRegistry — worker-kmp 4.0.15, no central @WorkerKmpWorker manifest.
            // `implementation`: the annotation is source-retained metadata read by the scan, not part of this
            // module's public API.
            implementation(libs.worker.app.annotations)

            // Re-export the template-owned core-base/sync (WorkScheduler, SyncManager, SyncTypes, SYNC_TAG,
            // NotificationWorker). Consumers — forks AND feature modules — depend on core/sync ONLY and
            // reach the whole sync surface through here; core-base/sync is never a direct dependency anywhere
            // else (encapsulation — the same pattern as core/data re-exporting core-base/data).
            api(projects.coreBase.sync)

            // DataSyncWorker no longer injects any concrete repository — it resolves every `Syncable`
            // from Koin at runtime (`getAll<Syncable>()`), so this module has NO compile dependency on
            // core/data. A repository joins the data-sync group by binding itself as `Syncable`
            // (`@RepositoryBinding(alsoBinds = [Syncable::class])`), wired into the app graph by cmp-shared,
            // which depends on core/data directly — not transitively through here. The `Synchronizer` /
            // `Syncable` contracts come from core-base/data (via core-base/datastore + core-base/sync).

            // SyncStatePersister + ChangeListVersions — DataSyncWorker's persister param + sync bookkeeping;
            // `api` so the worker-app KSP in cmp-shared resolves the persister ctor param type.
            api(projects.coreBase.datastore)

            // The Synchronizer / Syncable contracts DataSyncWorker implements + discovers. `api` so the
            // cmp-shared KSP sees the supertype on the public worker class.
            api(projects.coreBase.data)

            // DraftDrainWorker resolves every OfflineSubmitSyncer + its DrainResult from Koin to background-drain
            // offline drafts. `implementation` (not api): the worker's public constructor exposes only
            // WorkerContext, so the KSP in cmp-shared never needs to resolve these types.
            implementation(projects.coreBase.store)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// ── Fork-owned dependency seam (white-label, mirrors every other `core/*` module) ──────────────
// A fork adds its OWN dependencies for this module in `core/sync/module-deps.gradle.kts` — never in
// this file. That lets THIS build file stay `owner: template` and FULL-COPY on a template sync: the
// fork's deps live in a file the sync never touches, so a template plugin/version bump can't drop
// them and no 3-way merge is needed. String `"commonMainImplementation"(...)` notation is used in
// the seam — the type-safe `libs.`/`projects.` accessors are NOT generated for `apply(from = ...)`.
// Guarded: a fork that adopted the template before this seam existed may not have the file yet.
project.file("module-deps.gradle.kts").takeIf { it.exists() }?.let { apply(from = it) }
