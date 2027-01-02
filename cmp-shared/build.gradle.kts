/*
 * Copyright 2024 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */

import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType
import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    alias(libs.plugins.kmp.library.convention)
    alias(libs.plugins.cmp.feature.convention)
    // SKIE — Swift-friendly export of the ComposeApp framework (sealed classes,
    // suspend → async/await, Flow → AsyncSequence, default arguments). Applies to
    // the KMP `binaries.framework { }` export below; the XCFramework the iOS app
    // consumes therefore ships the SKIE-enhanced Swift API. See 07-ios-swiftpm.md.
    alias(libs.plugins.skie)
    // worker-kmp — applies the worker-app codegen pipeline on this app-shell module. As of 4.0.15 the
    // plugin AGGREGATES CROSS-MODULE: it scans the dependency-closure commonMain for every @WorkerKmp
    // self-annotated worker (DataSyncWorker + DraftDrainWorker in core/sync, NotificationWorker in
    // core-base/sync) AND any @WorkerKmpWorker in this module's own seam (ForkWorkerDeclarations.kt), then
    // emits per-platform installWorkerKmp{Platform} files + the commonMain WorkerKmpAuto.kt shim into
    // build/generated/worker-kmp-app/. There is NO central per-worker manifest and NO worker-app annotation
    // in this module's own source: worker-kmp 4.0.16 synthesizes the registration-only codegen model from
    // the cross-module scan when KSP emits none, so the scan alone drives WorkerKmpAuto generation.
    // No `version` since the plugin is already on the buildscript classpath via the
    // composite-build substitution from build-logic/convention — adding `version` would
    // cause Gradle's "plugin is already on the classpath with an unknown version" error.
    id("io.github.mobilebytelabs.worker-app")
}

// SKIE (Swift-ergonomic API bridging) is wired but DISABLED by default: the current SKIE release
// does not yet support Kotlin 2.4.0 (SKIE gates the compiler version and fails the whole build on a
// mismatch). Flip to `true` once a Kotlin-2.4.0-compatible SKIE version is pinned in libs.versions.toml.
skie {
    isEnabled = false
}

kotlin {
    // E6 — SwiftPM/XCFramework export.
    // Assemble a single `ComposeApp.xcframework` from the iOS device + simulator
    // slices; the iOS app consumes it via `cmp-ios/Package.swift` (SwiftPM binary
    // target) + the flavor-aware `cmp-ios/scripts/embed-xcframework.sh` Xcode
    // Run-Script build phase. The `assembleComposeApp{Debug,Release}XCFramework`
    // (and umbrella `assembleComposeAppXCFramework`) Gradle tasks are registered
    // automatically by this `XCFramework(...)` DSL, and the deploy lanes call them.
    val xcf = XCFramework("ComposeApp")
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            // KGP rejects debuggable=true + optimized=true on the same binary
            // (kotlin:kgp:misconfiguration:incompatible-binary-configuration).
            optimized = buildType == NativeBuildType.RELEASE
            xcf.add(this)
        }
    }

    sourceSets {
        commonMain.dependencies {
            // Navigation Modules
            implementation(projects.cmpNavigation)
            implementation(libs.jb.compose.componentsResources)
            implementation(projects.core.ui)
            // core/platform re-exports the core-base/platform surface the app-shell uses.
            implementation(projects.core.platform)
            // initKoin applies the release log level (core-base/common) before anything logs; its
            // default release flag is core-base/security's isReleaseBuild().
            implementation(projects.coreBase.common)
            implementation(projects.coreBase.security)

            implementation(libs.coil.kt.compose)

            // worker-kmp app annotations — carries @WorkerKmpWorker/@WorkerKmpApp for this module's fork
            // seam (ForkWorkerDeclarations.kt). Codegen runs in this module's build/ directory
            // (consumer-side, not in published worker-kmp jars).
            implementation(libs.worker.app.annotations)
            // worker-kmp core — required DIRECTLY here (not just transitively via core/sync) so the
            // worker-app codegen can resolve the aggregated workers' `CoroutineWorker` supertype during
            // commonMain metadata processing. Metadata resolution does not traverse transitive klibs, so a
            // transitive-only dep fails supertype resolution ("must extend CoroutineWorker; found ...").
            implementation(libs.worker.kmp)
            // The codegen emits `Generated_WorkerKmpInit.kt` per platform, which references worker-koin
            // (WorkerKmpHost / loadKoinModules / getKoin) + each platform's WorkManager factory
            // (desktopWorkManagerFactory, androidWorkManagerFactory, …). The `worker-compose-all` umbrella
            // supplies the koin integration + all platform factories the generated code compiles against
            // (same dep the worker-compose convention adds to core/sync).
            implementation(libs.worker.compose.all)
            // The cross-module-aggregated workers live here: DataSyncWorker + DraftDrainWorker (core/sync),
            // NotificationWorker (core-base/sync, transitively via core/sync's api(coreBase.sync)). The
            // generated register<Worker>{…} code compiles against these classes, so core/sync stays a
            // DIRECT dep even though no cmp-shared source references the workers any more.
            implementation(projects.core.sync)
            // core:data carries the demo's `Syncable` repositories (CurrencyRepository,
            // MacroIndicatorsRepository), bound via `@RepositoryBinding(alsoBinds = [Syncable::class])`.
            // DataSyncWorker discovers them at runtime through `getAll<Syncable>()`, so they are no longer
            // worker ctor params — but core:data must still be on the app graph (DIRECT dep) so those
            // generated Syncable bindings exist for the worker to find; a stripped demo drops both the
            // package and its bindings, leaving the discovery empty. core:datastore provides
            // SyncStatePersister (DataSyncWorker's one remaining ctor param); the worker-app codegen reads
            // it off the DIRECT classpath (transitive-via-core/sync klibs are not resolved for metadata).
            implementation(projects.core.data)
            implementation(projects.core.datastore)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        desktopMain.dependencies {
            // Desktop specific dependencies (one artifact carries every desktop OS runtime; packaging drops the rest)
            implementation(libs.jb.compose.desktop)
        }
    }

    // NOTE — the flavor-aware `{flavor}{BuildType}` → Kotlin/Native build-type mapping
    // lives OUTSIDE Gradle, in the Xcode Run-Script build phase
    // `cmp-ios/scripts/embed-xcframework.sh`: it reads `$CONFIGURATION`
    // (`demoDebug` / `prodStaging` / `prodRelease` / …), maps a debuggable variant
    // → Debug and everything else → Release (identical semantics), then invokes the
    // matching `:cmp-shared:embedAndSignAppleFrameworkForXcode` with a canonical
    // Debug/Release `CONFIGURATION` so the KMP embed task selects the right slice.
}

compose.resources {
    publicResClass = true
    generateResClass = always
    packageOfResClass = "cmp.shared.generated.resources"
}

// ── XCFramework output hygiene ────────────────────────────────────────────────────────────────
// `xcodebuild -create-xcframework` REFUSES to write into a slice directory that already exists:
//     "ComposeApp.framework" couldn't be copied to "ios-arm64" because an item with the
//      same name already exists.        (xcodebuild exit 70 → task FAILED)
//
// Observed once on 2026-09-08 while bumping KmpToolkit, when the task re-ran (inputs changed)
// against an XCFramework left by a previous build. It did NOT reproduce afterwards — neither a
// plain re-run nor `--rerun` against a populated output dir failed — so the exact trigger is
// still unknown (most likely an output left behind by an interrupted assemble, which is a state
// the up-to-date check cannot see).
//
// Rather than leave that to chance, clear the slice directory before the task builds it. This is
// a `doFirst`, so it runs ONLY when the task actually executes — an UP-TO-DATE task keeps its
// output untouched and the incremental build stays fast (RULE-BUILD-WARMTH-001). The delete
// target is resolved as a Provider at configuration time, so it is configuration-cache safe.
run {
    val xcfRoot = layout.buildDirectory.dir("XCFrameworks")
    tasks.matching { it.name.matches(Regex("assembleComposeApp(Debug|Release)XCFramework")) }
        .configureEach {
            val slice = name.removePrefix("assembleComposeApp").removeSuffix("XCFramework").lowercase()
            val stale = xcfRoot.map { it.dir(slice).file("ComposeApp.xcframework") }
            doFirst {
                val f = stale.get().asFile
                if (f.exists()) {
                    logger.lifecycle("[xcframework] clearing stale output before -create-xcframework: $f")
                    f.deleteRecursively()
                }
            }
        }
}
