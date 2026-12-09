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
            implementation(projects.core.domain)
            implementation(projects.core.model)
            // AppProgressIndicatorOverlay — the modal submit overlay the v1 screen rendered
            // (ui.yaml#components.progress_overlay, RE-EXTRACT D4) and the stitch mockup's
            // #progress_overlay. Lives in core/ui, which the module did not previously depend on,
            // which is part of why the port shipped an inline spinner instead.
            implementation(projects.core.ui)
            implementation(libs.koin.compose.navigation)
            implementation(libs.jb.compose.ui)
            implementation(libs.jb.compose.foundation)
            implementation(libs.jb.compose.material3)
            implementation(libs.jb.compose.componentsResources)
            implementation(libs.jb.compose.uiToolingPreview)
        }
        commonTest.dependencies {
            implementation(projects.core.common)
            implementation(projects.core.store)
            implementation(libs.multiplatform.settings.test)
        }
    }
}

compose {
    resources {
        packageOfResClass = "kpt.feature.signin.generated.resources"
    }
}
