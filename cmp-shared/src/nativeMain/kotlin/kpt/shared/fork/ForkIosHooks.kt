/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.shared.fork

import io.github.mobilebytelabs.worker.config.IosWorkerConfig
import io.github.mobilebytelabs.worker.config.WorkerConfig
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSBundle

/**
 * iOS background-sync configuration for worker-kmp. Loaded by `viewController(platformBridges:)` BEFORE
 * worker-kmp's `installWorkerKmpIos()` runs, so the generated installer reads THIS `WorkerConfig` single
 * from Koin instead of falling back to an empty one (which left `enableBackgroundTasks = false` → iOS
 * workers never scheduled). Declared in nativeMain because worker-kmp's `config` package resolves in the
 * iOS source set but NOT in the commonMain metadata klib.
 *
 * The BGTask identifiers are DERIVED from the app's bundle id (`NSBundle.mainBundle.bundleIdentifier`) +
 * the framework convention suffixes, so they auto-namespace per fork and need no per-fork config. They
 * match `cmp-ios/iosApp/Info.plist` → `BGTaskSchedulerPermittedIdentifiers`, which uses the same source
 * via `$(PRODUCT_BUNDLE_IDENTIFIER).{sync,fetch,continued}` — one source, no drift.
 * OfflineSyncWorker / NotificationWorker on Android/Desktop/Web self-configure.
 */
fun forkIosKoinModules(): List<Module> = listOf(
    module {
        single {
            val bundleId = NSBundle.mainBundle.bundleIdentifier ?: ""
            WorkerConfig(
                iosConfig = IosWorkerConfig(
                    enableBackgroundTasks = true,
                    bgProcessingTaskIdentifier = "$bundleId.sync",
                    appRefreshTaskIdentifier = "$bundleId.fetch",
                    continuedProcessingTaskIdentifier = "$bundleId.continued",
                ),
            )
        }
    },
)

/**
 * The fork's iOS startup hook — FORK-OWNED (customization-surface.yaml). A template sync seeds this file
 * once and never touches it again.
 *
 * `viewController(platformBridges:)` calls this right after Koin starts, with whatever objects the Swift
 * app passed (`ContentView.swift`). Swift-implemented Kotlin interfaces — a StoreKit 2 shim, a native
 * ads bridge — can only be created in Swift, so this is where a fork picks them out and loads the Koin
 * modules that use them, e.g.
 *
 *     filterIsInstance<StoreKit2Bridge>().firstOrNull()
 *         ?.let { loadKoinModules(paycraftStoreKit2BillingModule(it)) }
 *
 * The template passes no bridges and does nothing.
 */
fun List<Any>.onForkIosConfigure() = Unit
