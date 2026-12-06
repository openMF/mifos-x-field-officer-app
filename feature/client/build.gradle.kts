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
            // For `PostClientAddressRequest`, which the add-address form must construct.
            // That DTO is the ODD ONE OUT: its sibling command payloads (`AssignStaffRequest`,
            // `IdentifierPayload`) live in core/model, which is why no other client screen needs
            // this dependency. `ClientCommandRepository.createClientAddress` therefore exposes a
            // core/network type in a core/data contract, and every caller inherits the leak.
            // `feature/{activate,note,signin}` already carry the same dependency for the same
            // reason. Moving the two address DTOs to core/model is the real fix — 11 references
            // across 6 files — and is tracked as `address-dtos-live-in-core-network`.
            // NavigationItem + @FeatureTab + toObjectNavigationRoute — the tab declaration seam.
            implementation(projects.core.ui)
            implementation(libs.koin.compose.navigation)
            implementation(libs.jb.compose.ui)
            implementation(libs.jb.compose.foundation)
            implementation(libs.jb.compose.material3)
            implementation(libs.jb.compose.materialIconsExtended)
            implementation(libs.jb.compose.componentsResources)
            implementation(libs.jb.compose.uiToolingPreview)
            // Signature screen: the file picker that supplies an image to crop. krop itself comes
            // through core/ui's `api` dependency, because AppImageCropperDialog's signature
            // names its types.
            implementation(libs.filekit.compose)
            implementation(libs.filekit.core)
        }
        commonTest.dependencies {
            // screenDataStreamForTesting — the sanctioned test factory, so the fake repository hands
            // back real ScreenDataStreams rather than a parallel fake of the state machine.
            implementation(projects.core.store)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

compose {
    resources {
        packageOfResClass = "kpt.feature.client.generated.resources"
    }
}
