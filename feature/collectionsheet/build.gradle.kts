/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING
import org.convention.forkProp

plugins {
    alias(libs.plugins.cmp.feature.convention)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.buildkonfig)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // ApiDateFormatter lives in core/model; core/common for kotlinx-datetime.
            implementation(projects.core.common)
            implementation(projects.core.data)
            implementation(projects.core.model)
            implementation(projects.core.ui)
            implementation(libs.koin.compose.navigation)
            implementation(libs.jb.compose.ui)
            implementation(libs.jb.compose.foundation)
            implementation(libs.jb.compose.material3)
            implementation(libs.jb.compose.componentsResources)
            implementation(libs.jb.compose.uiToolingPreview)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            // screenDataStreamForTesting, behind the core/data fakes.
            implementation(projects.core.store)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

compose {
    resources {
        packageOfResClass = "kpt.feature.collectionsheet.generated.resources"
    }
}

// The collection receipt's header: the organisation from app-profile (`./gradlew syncForkConfig` → fork.properties),
// so a rebrand is an app-profile edit — the same fields About reads.
buildkonfig {
    packageName = "kpt.feature.collectionsheet"
    defaultConfigs {
        buildConfigField(STRING, "ORG_NAME", forkProp("org.name", ""))
        buildConfigField(STRING, "ORG_PHONE", forkProp("org.phone", ""))
        buildConfigField(STRING, "ORG_EMAIL", forkProp("org.email", ""))
    }
}
