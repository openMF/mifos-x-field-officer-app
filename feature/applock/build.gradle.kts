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
    alias(libs.plugins.cmp.feature.convention)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The app lock's seam over the template-managed vault (core/data/applock → core-base/security).
            implementation(projects.core.data)
            // Only for SensitiveString: the typed digits live in a wipeable buffer, never a String (KMPPT-127).
            implementation(projects.coreBase.security)
            implementation(projects.core.model)
            // BrandBand / BrandPane + PoweredByMifos (white-label brand surfaces).
            implementation(projects.core.ui)
            implementation(libs.koin.compose.navigation)
            implementation(libs.jb.compose.ui)
            implementation(libs.jb.compose.foundation)
            implementation(libs.jb.compose.material3)
            implementation(libs.jb.compose.componentsResources)
            implementation(libs.jb.compose.uiToolingPreview)
            implementation(libs.jb.navigationevent.compose)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose {
    resources {
        packageOfResClass = "kpt.feature.applock.generated.resources"
    }
}
