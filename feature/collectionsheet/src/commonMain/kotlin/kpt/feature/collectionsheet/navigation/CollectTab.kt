/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithStayTransitions
import kpt.core.designsystem.icon.AppIcons
import kpt.core.ui.navigation.FeatureTab
import kpt.core.ui.navigation.NavigationItem
import kpt.core.ui.navigation.toObjectNavigationRoute
import kpt.feature.collectionsheet.generated.resources.Res
import kpt.feature.collectionsheet.generated.resources.feature_collectionsheet_tab
import kpt.feature.collectionsheet.ui.newsheet.NewCollectionSheetScreen
import org.jetbrains.compose.resources.StringResource

/** The Collect tab's graph — the tab lands here so it keeps its own back stack (D4 shell, MIFOSAC-860). */
@Serializable
data object CollectDestination

/** The Collect navigation tab (READ_COLLECTIONSHEET permission-gated in ForkTabRegistry.tabAccess). */
@FeatureTab
object CollectTab : NavigationItem {
    override val selectedIcon: ImageVector get() = AppIcons.Payments
    override val icon: ImageVector get() = AppIcons.MakeRepayment
    override val labelRes: StringResource get() = Res.string.feature_collectionsheet_tab
    override val contentDescriptionRes: StringResource get() = Res.string.feature_collectionsheet_tab
    override val graphRoute: String get() = CollectDestination.toObjectNavigationRoute()
    override val startDestinationRoute: String get() = IndividualCollectionSheetRoute.toObjectNavigationRoute()
    override val testTag: String get() = "CollectTab"
}

/**
 * The tab copy of the Collect screen, on the navbar's inner host: no back arrow, and everything it opens
 * pushes on [outerNav] so a drill-down covers the navigation bar.
 */
fun NavGraphBuilder.collectTabGraph(outerNav: NavController) {
    navigation<CollectDestination>(startDestination = IndividualCollectionSheetRoute) {
        composableWithStayTransitions<IndividualCollectionSheetRoute> {
            NewCollectionSheetScreen(
                onNavigateBack = null,
                onOpenSheet = { officeId, staffId, date ->
                    outerNav.navigate(CollectionSheetDetailsRoute(officeId, staffId, date))
                },
            )
        }
    }
}
