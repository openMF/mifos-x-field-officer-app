/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.registry

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.SearchType
import kpt.feature.center.navigation.navigateToCenterDetail
import kpt.feature.client.navigation.navigateToClientProfile
import kpt.feature.groups.navigation.navigateToGroupsDetail
import kpt.feature.home.search.SearchScreen
import kpt.feature.loan.navigation.navigateToLoanSummary
import kpt.feature.savings.navigation.navigateToSavingsSummary

/**
 * Global search (D5, MIFOSAC-861) as a destination — for the shell's top-bar magnifier. Home and the sections open
 * the same search as an overlay instead (`GlobalSearchOverlay`). In the tab shell a tablet or a wide window keeps
 * the rail or drawer beside it (`ScaffoldNavigationData.keepsSideNavigation`); also on the outer graph.
 */
@Serializable
data object SearchRoute

/** Opens global search. */
fun NavController.navigateToSearch() = navigate(SearchRoute)

internal fun NavGraphBuilder.searchDestination(
    onBack: () -> Unit,
    onOpen: (SearchType, Long) -> Unit,
    onOpenRecent: (RecentRecord) -> Unit,
) {
    composableWithPushTransitions<SearchRoute> {
        SearchScreen(onBack = onBack, onOpen = onOpen, onOpenRecent = onOpenRecent)
    }
}

/**
 * A found record's own screen. The shell owns this mapping because it is the only layer that may know more than
 * one feature. A loan or savings account opens its summary, as search always has.
 */
internal fun NavController.navigateToSearchResult(type: SearchType, id: Long) {
    when (type) {
        SearchType.CLIENT -> navigateToClientProfile(id.toInt())
        SearchType.GROUP -> navigateToGroupsDetail(id.toInt())
        SearchType.CENTRE -> navigateToCenterDetail(id.toInt())
        SearchType.LOAN -> navigateToLoanSummary(id.toInt())
        // The hit carries no deposit type, so this is the plain-savings summary (see SavingsSummary).
        SearchType.SAVINGS -> navigateToSavingsSummary(id.toInt())
    }
}

/** A recently opened record, from search's Recently opened. */
internal fun NavController.navigateToRecentRecord(record: RecentRecord) = navigateToRecent(record.kind, record.id)
