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
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kermit.logging)
            implementation(projects.core.data)
            // Utilities (date helpers, constants) — core/common is not a data layer, so it is declared here
            // rather than reached through core/network or core/database as it used to be.
            implementation(projects.core.common)
            implementation(projects.core.model)
            // NavigationItem + @FeatureTab + toObjectNavigationRoute — the tab declaration seam.
            implementation(projects.core.ui)
            implementation(libs.koin.compose.navigation)
            implementation(libs.jb.compose.ui)
            implementation(libs.jb.compose.foundation)
            implementation(libs.jb.compose.material3)
            implementation(libs.jb.compose.materialIconsExtended)
            implementation(libs.jb.compose.componentsResources)
            implementation(libs.jb.compose.uiToolingPreview)
        }
        commonTest.dependencies {
            implementation(projects.core.store)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

compose {
    resources {
        packageOfResClass = "kpt.feature.groups.generated.resources"
    }
}
