/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
// Top-level build file where you can add configuration options common to all sub-projects/modules.
// No manual R8 override: AGP 9.3.x bundles a matched R8 (9.3+/9.4 line) that
// reads this repo's Kotlin 2.4 class metadata natively. Pinning an older R8 under a
// newer AGP only risks a version-skew failure. Let AGP own R8.
plugins {
    // SKIE — declared on the root classpath (apply false) so cmp-shared can apply it for the
    // Swift-enhanced XCFramework export. This build is SwiftPM end to end: no alternative
    // iOS package manager is wired anywhere, and no catalog alias exists to re-add one.
    alias(libs.plugins.skie) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.parcelize) apply false
    alias(libs.plugins.dependencyGuard) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless) apply false
    // Formats build-logic/ + the root *.kts — what no module's Spotless can see (see configureSpotless).
    alias(libs.plugins.spotless.convention)
    alias(libs.plugins.moduleGraph) apply true
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.firebase.perf) apply false
    alias(libs.plugins.gms) apply false
    alias(libs.plugins.roborazzi) apply false
    // Multiplatform plugins
    alias(libs.plugins.jetbrainsCompose) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.wire) apply false
    alias(libs.plugins.ktrofit) apply false

    alias(libs.plugins.room) apply false

    // Kover — root-level aggregation.
    //
    // Per-module kover application happens via `org.convention.kover.plugin`
    // chained from base convention plugins (AndroidApplication / KMPLibrary /
    // KMPCoreBaseLibrary). cmp-desktop applies it directly.
    //
    // Aggregation list (below) is auto-discovered from `subprojects` — any new
    // module under :feature:*, :core:*, or :core-base:* is picked up with zero
    // manual maintenance.
    //
    // Filter/verify config (further below) stays inline at root because moving
    // it into a build-logic convention plugin would require kover-gradle-plugin
    // on build-logic's runtime classpath, which transitively conflicts with
    // AGP's kotlin-gradle-plugin (kover issue #135, confirmed by trial). Kover's
    // own multi-module KMP guide recommends root-level config for the same
    // reason: https://kotlin.github.io/kotlinx-kover/gradle-plugin/#multi-module-kotlin-multiplatform-project
    //
    // Tasks: ./gradlew koverHtmlReport | koverXmlReport | koverVerify
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.kover.convention)
    id("org.convention.fork.sync-config")
}

object DynamicVersion {
    fun setDynamicVersion(file: File, version: String) {
        val cleanedVersion = version.split('+')[0]
        file.writeText(cleanedVersion)
    }
}

tasks.register("versionFile") {
    val file = File(projectDir, "version.txt")

    DynamicVersion.setDynamicVersion(file, project.version.toString())
}

// Task to print all the module paths in the project e.g. :core:data
// Used by module graph generator script
tasks.register("printModulePaths") {
    subprojects {
        if (subprojects.isEmpty()) {
            println(this.path)
        }
    }
}

// Force consistent versions across all subprojects to fix KLIB resolver duplicate warnings
// The conflict is between org.jetbrains.androidx.* (CMP) and androidx.* (Google) transitive deps
subprojects {
    configurations.all {
        resolutionStrategy.eachDependency {
            // Replace Google androidx.lifecycle with JetBrains fork for non-Android targets.
            // Pin to the lifecycle version paired WITH the Compose Multiplatform release in use
            // (catalog `composeLifecycle`; 2.11.0 for Compose 1.13) — Compose's emitted IR symbols
            // (LocalViewModelStoreOwner etc.) require it. Without the pin Gradle can mix in an older
            // 2.9.x pulled transitively and produce 'IrPropertySymbolImpl is already bound' on
            // Kotlin/JS compile. Read from the catalog so a Compose upgrade cannot leave it behind.
            if (requested.group == "org.jetbrains.androidx.lifecycle") {
                useVersion(libs.versions.composeLifecycle.get())
                because("Compose Multiplatform is paired with this lifecycle version")
            }
            if (requested.group == "org.jetbrains.androidx.savedstate") {
                useVersion("1.3.6")
            }
        }
    }

    // coil 3.6.3 (its latest release) is built against Skiko 0.150.1 while Compose Multiplatform 1.13
    // ships 0.156.1, so Compose's runtime-compatibility check warns in every module. coil is verified
    // on the newer Skiko by core/designsystem's CoilSkikoDecodeTest (it decodes a real image on
    // desktop); exclude coil from the check rather than hold Compose back. Remove once coil ships a
    // release built on Compose 1.13.
    plugins.withId("org.jetbrains.compose") {
        val compose = extensions.getByName("compose") as ExtensionAware
        compose.extensions.configure<org.jetbrains.compose.DependencyCompatibilityExtension>("dependencyCompatibility") {
            exclude("io.coil-kt.coil3")
        }
    }

    // Gradle 9+ defaults Test.failOnNoDiscoveredTests to true. AGP unit-test
    // tasks (testDemoDebugUnitTest, testProdReleaseUnitTest, etc.) then fail
    // on KMP `androidUnitTest` source sets that contain expect/actual TEST
    // HELPERS but no @Test classes — those test classes legitimately live in
    // `commonTest` or `desktopTest`. Disabling per-task unblocks the kover
    // coverage gate without weakening real-test signal.
    tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
        failOnNoDiscoveredTests = false

        // A CI test failure must arrive DIAGNOSABLE. Gradle's default console output prints two
        // frames and drops the exception message, which turned two real failures on this repo into
        // `AssertionError at SomeTest.kt:99` and `IllegalArgumentException at Preconditions.kt:26` —
        // neither of which says what was expected, what arrived, or which library raised it. Both
        // reproduced only on a loaded CI runner, so the console output was the ONLY evidence
        // available, and in both cases it was insufficient to diagnose from. One was then
        // mis-diagnosed twice in a row as a timeout and "fixed" by widening timeouts.
        //
        // FULL exception format costs nothing on a green run (no failures, no output) and makes the
        // red run self-explanatory.
        testLogging {
            events("failed")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            showExceptions = true
            showCauses = true
            showStackTraces = true
        }
    }
}

// Configuration for CMP module dependency graph
moduleGraphAssert {
    configurations += setOf("commonMainImplementation", "commonMainApi")
    configurations += setOf("androidMainImplementation", "androidMainApi")
    configurations += setOf("desktopMainImplementation", "desktopMainApi")
    configurations += setOf("jsMainImplementation", "jsMainApi")
    configurations += setOf("nativeMainImplementation", "nativeMainApi")
    configurations += setOf("wasmJsMainImplementation", "wasmJsMainApi")
}
