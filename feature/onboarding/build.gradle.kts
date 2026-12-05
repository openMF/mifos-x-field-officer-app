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
            // UserDataRepository (setAnalyticsConsent / setCrashReportingConsent / setFirstTimeState) —
            // the feature's only inbound seam. AppPrivacyConfig (the hosted policy URL) is core/model.
            implementation(projects.core.data)
            implementation(projects.core.model)
            // System back steps to the previous page (androidx.navigationevent.compose.NavigationBackHandler).
            implementation(libs.jb.navigationevent.compose)
            implementation(libs.jb.compose.ui)
            implementation(libs.jb.compose.foundation)
            implementation(libs.jb.compose.material3)
            implementation(libs.jb.compose.componentsResources)
            implementation(libs.jb.compose.uiToolingPreview)
        }
        commonTest.dependencies {
            implementation(projects.core.store)
        }
    }
}

compose {
    resources {
        packageOfResClass = "kpt.feature.onboarding.generated.resources"
    }
}
