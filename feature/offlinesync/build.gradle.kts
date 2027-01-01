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
            implementation(projects.core.data)
            implementation(projects.core.model)
            // sync/ — the WorkScheduler façade. DefaultOfflineSyncScheduler schedules OfflineSyncWorker
            // through it (never raw worker-kmp). sync/ sits above core/data, so this lands here, not there.
            implementation(projects.coreBase.sync)
            // The first-run screen's brand band (BrandBand / BrandPane, shared with sign-in and the app lock).
            implementation(projects.core.ui)
            implementation(libs.koin.compose.navigation)
            implementation(libs.jb.compose.ui)
            implementation(libs.jb.compose.foundation)
            implementation(libs.jb.compose.material3)
            // D6 sync surfaces: cloud / sync / storage icons (as feature/home).
            implementation(libs.jb.compose.materialIconsExtended)
            implementation(libs.jb.compose.componentsResources)
            implementation(libs.jb.compose.uiToolingPreview)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

compose {
    resources {
        packageOfResClass = "kpt.feature.offlinesync.generated.resources"
    }
}
