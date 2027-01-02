/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kmp.core.base.library.convention)
}

kotlin {
    js {
        useEsModules()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        useEsModules()
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.room.runtime)
            // Koin + coroutines: the template-owned platformDatabaseModule<T> builder lives here so a
            // fork's core/database never re-authors the platform driver/dispatcher/fallback boilerplate.
            api(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
            // WipeTarget: the database registers its files with the security wipe.
            implementation(project(":core-base:common"))
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }

        desktopMain.dependencies {
            api(libs.androidx.sqlite.bundled)
            // SQLCipher-encrypted driver, selected when a DatabaseKeyProvider is bound (KMPPT-107 F1).
            implementation(libs.sealite)
        }
        nativeMain.dependencies {
            api(libs.androidx.sqlite.bundled)
            // SQLCipher-encrypted driver, selected when a DatabaseKeyProvider is bound (KMPPT-107 F1).
            implementation(libs.sealite)
        }
        androidMain.dependencies {
            api(libs.androidx.sqlite.bundled)
            // platformDatabaseModule (android) resolves the Application via androidApplication().
            implementation(libs.koin.android)
            // SQLCipher-encrypted driver, selected when a DatabaseKeyProvider is bound (KMPPT-107 F1).
            implementation(libs.sealite)
        }

        jsMain.dependencies {
            api(libs.androidx.sqlite.web)
            // KGP 2.5: NPM deps are declared by calling npm(...) directly, not wrapped in a dependency scope.
            npm("sqlite-wasm-worker", layout.projectDirectory.dir("sqlite-wasm-worker").asFile)
            npm("sql-js-worker", layout.projectDirectory.dir("sql-js-worker").asFile)
        }
        wasmJsMain.dependencies {
            api(libs.androidx.sqlite.web)
            api(libs.kotlinx.browser)
            npm("sqlite-wasm-worker", layout.projectDirectory.dir("sqlite-wasm-worker").asFile)
            npm("sql-js-worker", layout.projectDirectory.dir("sql-js-worker").asFile)
        }
    }
}

// The Android database wipe calls Context.deleteDatabase, which only a device or emulator can run.
// Run: ./gradlew :core-base:database:connectedAndroidDeviceTest
extensions.configure<com.android.build.api.variant.KotlinMultiplatformAndroidComponentsExtension> {
    finalizeDsl { android ->
        android.withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
}

// The source set only exists once the Android DSL is finalized, so attach its dependencies lazily.
kotlin.sourceSets.matching { it.name == "androidDeviceTest" }.configureEach {
    dependencies {
        implementation("androidx.test:runner:1.6.2")
        implementation(libs.androidx.test.ext.junit)
        implementation(libs.kotlin.test)
        implementation(project(":core-base:common"))
        implementation(libs.koin.android)
    }
}
