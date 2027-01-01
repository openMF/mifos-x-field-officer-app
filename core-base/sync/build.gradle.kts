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
    alias(libs.plugins.kmp.core.base.library.convention)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // worker-kmp core — CoroutineWorker / WorkManager / WorkInfo / request builders. MUST be
            // `api`: WorkScheduler + the public NotificationWorker expose these types, AND cmp-shared's
            // `@WorkerKmpWorkers` KSP must resolve NotificationWorker's `CoroutineWorker` supertype
            // transitively (an `implementation` dep would not leak and KSP would fail supertype resolution).
            api(libs.worker.kmp)

            // worker-kmp app annotations — carries @WorkerKmp (io.github.mobilebytelabs.worker.app).
            // NotificationWorker self-annotates @WorkerKmp HERE; the worker-app Gradle plugin (applied on
            // cmp-shared) scans this module's commonMain cross-module and aggregates it into the single
            // WorkerRegistry — worker-kmp 4.0.15, no central @WorkerKmpWorker manifest. `implementation`:
            // the annotation is source-retained metadata read by the scan, not part of this module's API.
            implementation(libs.worker.app.annotations)

            // worker-kmp v4 single-API — UniqueWorkObserver backs DefaultSyncManager.isSyncing; its Koin
            // binding ships in SyncObserverKoinModule (included by this module's SyncModule).
            implementation(libs.worker.sync)

            // DispatcherManager.appScope is the app-lifetime scope the SyncManager binding launches
            // requestSync() on. (Koin-core comes from the core-base library convention.)
            implementation(projects.coreBase.common)

            // KMPNotifier 2.0.2 local (Firebase-free) — NotificationWorker renders via
            // KMPNotifier.localNotifier; the per-platform syncNotifierConfiguration() actuals supply setup.
            implementation(libs.kmpnotifier.local)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
