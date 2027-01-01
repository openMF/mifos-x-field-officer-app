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
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core-base:common"))
            api(project(":core-base:crypto"))
            implementation(libs.kotlinx.coroutines.core)
            api(libs.koin.core)
            implementation(libs.jb.composeRuntime)
            implementation(libs.jb.compose.foundation)
            implementation(libs.jb.lifecycle.compose)
            implementation(libs.koin.compose)
            // The vault keeps its record and attempt ledger in the encrypted `secure` Settings (SettingsVaultStore).
            implementation(libs.multiplatform.settings)
        }

        androidMain.dependencies {
            implementation(libs.androidx.security.crypto)
            // The system fingerprint / face prompt (BiometricAuthenticator's Android actual).
            implementation(libs.androidx.biometric)
        }

        desktopMain.dependencies {
            implementation(libs.bouncycastle)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
