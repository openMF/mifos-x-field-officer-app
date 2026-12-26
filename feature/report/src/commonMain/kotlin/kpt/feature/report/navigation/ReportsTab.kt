/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.report.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithStayTransitions
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.access.AppFeature
import kpt.core.model.access.UserAction
import kpt.core.ui.access.isAllowed
import kpt.core.ui.navigation.FeatureTab
import kpt.core.ui.navigation.NavigationItem
import kpt.core.ui.navigation.toObjectNavigationRoute
import kpt.feature.report.generated.resources.Res
import kpt.feature.report.generated.resources.feature_report_tab
import kpt.feature.report.ui.list.ReportListScreen
import org.jetbrains.compose.resources.StringResource

/** The Reports tab's graph — the tab lands here so it keeps its own back stack (D4 shell, MIFOSAC-860). */
@Serializable
data object ReportsDestination

/** The Reports navigation tab (READ_REPORT permission-gated in ForkTabRegistry.tabAccess). */
@FeatureTab
object ReportsTab : NavigationItem {
    override val selectedIcon: ImageVector get() = AppIcons.BarChartFilled
    override val icon: ImageVector get() = AppIcons.BarChartOutlined
    override val labelRes: StringResource get() = Res.string.feature_report_tab
    override val contentDescriptionRes: StringResource get() = Res.string.feature_report_tab
    override val graphRoute: String get() = ReportsDestination.toObjectNavigationRoute()
    override val startDestinationRoute: String get() = ReportListRoute.toObjectNavigationRoute()
    override val testTag: String get() = "ReportsTab"
}

/**
 * The tab copy of the Reports screen, on the navbar's inner host: no back arrow, and everything it opens
 * pushes on [outerNav] so a drill-down covers the navigation bar.
 */
fun NavGraphBuilder.reportsTabGraph(outerNav: NavController) {
    navigation<ReportsDestination>(startDestination = ReportListRoute) {
        composableWithStayTransitions<ReportListRoute> {
            val openCashier = if (isAllowed(AppFeature.TELLER, UserAction.READ)) {
                { outerNav.navigateToCashierSummary() }
            } else {
                null
            }
            ReportListScreen(
                onNavigateBack = null,
                onOpenReport = { outerNav.navigate(ReportRunRoute(it)) },
                onOpenCashierSummary = openCashier,
            )
        }
    }
}
