/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.appflow.ui

import androidx.compose.runtime.Composable
import kpt.core.base.designsystem.layout.AdaptivePreview
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.access.Access
import kpt.core.model.access.AppFeature
import kpt.core.model.access.PermissionCatalogue
import kpt.core.model.access.UserAction
import kpt.feature.appflow.AppFlowMap
import org.jetbrains.compose.ui.tooling.preview.Preview

/*
 * @Preview siblings for the device-free render tier, one per window width: the list fills a phone
 * and stays a readable column on a tablet, desktop or web window. The role is named through the
 * catalogue — never by raw permission code.
 */

private val previewRole = AppFlowMap.visibleTo(
    Access(
        listOf(
            AppFeature.CLIENT to UserAction.READ,
            AppFeature.CLIENT to UserAction.CREATE,
            AppFeature.CLIENTNOTE to UserAction.CREATE,
            AppFeature.GUARANTOR to UserAction.CREATE,
            AppFeature.GLACCOUNT to UserAction.READ,
        ).mapNotNull { (feature, action) -> PermissionCatalogue.find(feature, action)?.code }.toSet(),
    ),
)

@Composable
private fun AllFeatures(width: WindowWidth) {
    AdaptivePreview(width) {
        KptTheme { AllFeaturesContent(features = previewRole, opens = emptyMap(), onBack = {}) }
    }
}

@Preview
@Composable
internal fun AllFeaturesCompactPreview() = AllFeatures(WindowWidth.Compact)

@Preview
@Composable
internal fun AllFeaturesMediumPreview() = AllFeatures(WindowWidth.Medium)

@Preview
@Composable
internal fun AllFeaturesExpandedPreview() = AllFeatures(WindowWidth.Expanded)
