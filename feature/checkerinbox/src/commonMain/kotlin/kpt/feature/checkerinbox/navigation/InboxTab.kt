/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.checkerinbox.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithStayTransitions
import kpt.core.designsystem.icon.AppIcons
import kpt.core.ui.access.ifAllowed
import kpt.core.ui.navigation.FeatureTab
import kpt.core.ui.navigation.NavigationItem
import kpt.core.ui.navigation.toObjectNavigationRoute
import kpt.feature.checkerinbox.generated.resources.Res
import kpt.feature.checkerinbox.generated.resources.feature_checkerinbox_tab
import kpt.feature.checkerinbox.ui.CheckerInboxScreen
import org.jetbrains.compose.resources.StringResource

/** The Inbox tab's graph — the tab lands here so it keeps its own back stack (D4 shell, MIFOSAC-860). */
@Serializable
data object InboxDestination

/**
 * The Inbox tab's own start screen. Argument-free on purpose: the shell draws the bar only on a tab root, matched by
 * route, and [CheckerInboxRoute]'s `reschedules` argument made its route never match (device-found 2026-12-09).
 */
@Serializable
data object InboxRoute

/** The Inbox navigation tab (checker rights, gated in ForkTabRegistry.tabAccess). */
@FeatureTab
object InboxTab : NavigationItem {
    override val selectedIcon: ImageVector get() = AppIcons.InboxFilled
    override val icon: ImageVector get() = AppIcons.InboxOutlined
    override val labelRes: StringResource get() = Res.string.feature_checkerinbox_tab
    override val contentDescriptionRes: StringResource get() = Res.string.feature_checkerinbox_tab
    override val graphRoute: String get() = InboxDestination.toObjectNavigationRoute()
    override val startDestinationRoute: String get() = InboxRoute.toObjectNavigationRoute()
    override val testTag: String get() = "InboxTab"
}

/**
 * The tab copy of the checker inbox, on the navbar's inner host: no back arrow. [links] are the same
 * callbacks the full-screen copy gets, so a loan's reschedules still open on the outer graph.
 */
fun NavGraphBuilder.inboxTabGraph(links: CheckerInboxLinks) {
    navigation<InboxDestination>(startDestination = InboxRoute) {
        composableWithStayTransitions<InboxRoute> {
            CheckerInboxScreen(
                startOnReschedules = false,
                onNavigateBack = null,
                onOpenLoanReschedules = links.openLoanReschedules.ifAllowed(),
            )
        }
    }
}
