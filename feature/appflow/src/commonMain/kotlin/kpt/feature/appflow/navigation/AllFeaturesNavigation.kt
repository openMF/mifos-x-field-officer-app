/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.appflow.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.base.ui.nav.popBackStackSafely
import kpt.core.model.access.AppFeature
import kpt.core.model.access.GatedLink
import kpt.feature.appflow.ui.AllFeaturesScreen

/** The All features screen. */
@Serializable
data object AllFeaturesRoute

/**
 * The screens All features can open, by feature — each an `AppFlow` gated link, so a row offers
 * Open only when the user may use that entry. Features never depend on each other: the shell's
 * registry builds these from the target features' own `navigateTo…`.
 */
data class AppFlowLinks(
    /** A feature's own screen, where it has one outside the tabs. */
    val opens: Map<AppFeature, GatedLink<() -> Unit>> = emptyMap(),
)

/** Opens All features. */
fun NavController.navigateToAllFeatures() = navigate(AllFeaturesRoute)

/** All features, opening other features only through [links]. */
fun NavGraphBuilder.allFeaturesDestination(navController: NavController, links: AppFlowLinks) {
    composableWithPushTransitions<AllFeaturesRoute> {
        AllFeaturesScreen(links = links, onBack = { navController.popBackStackSafely() })
    }
}
