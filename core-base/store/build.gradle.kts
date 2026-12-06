/*
 * Copyright 2025 Mifos Initiative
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
    // Store5 marks its write/offline APIs (MutableStore, Bookkeeper, Updater…) @ExperimentalStoreApi, and this
    // module — and the store-ksp/data-ksp bindings generated into it — is built on them. Opt in once for every
    // source set, so neither hand-written nor generated code needs a file-level @OptIn (and KGP's hierarchy
    // consistency check passes: androidMain etc. carry the same opt-in as commonMain).
    sourceSets.configureEach {
        languageSettings.optIn("org.mobilenativefoundation.store.core5.ExperimentalStoreApi")
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.store5)
            api(libs.store5.cache)
            api(libs.cmp.network.monitor)
            api(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
            // RoomSubmitOutbox (infra/impl) serializes offline draft payloads via KSerializer/Json.
            implementation(libs.kotlinx.serialization.json)
            implementation(project(":core-base:common"))
            implementation(project(":core-base:observability"))
            // StoreCacheManagerImpl (infra) clears Draft/Bookkeeper rows via the framework DAOs.
            implementation(project(":core-base:database"))
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}
