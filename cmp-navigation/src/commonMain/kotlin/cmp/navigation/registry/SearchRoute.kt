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
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.SearchType
import kpt.feature.center.navigation.navigateToCenterDetail
import kpt.feature.client.directory.DirectoryTab
import kpt.feature.client.navigation.navigateToClientProfile
import kpt.feature.groups.navigation.navigateToGroupsDetail
import kpt.feature.home.search.SearchScreen
import kpt.feature.loan.navigation.navigateToLoanProfile
import kpt.feature.savings.navigation.navigateToSavingsSummary

/**
 * Global search (D5, MIFOSAC-861) as a destination — for the shell's top-bar magnifier. Home and the sections open
 * the same search as an overlay instead (`GlobalSearchOverlay`). In the tab shell a tablet or a wide window keeps
 * the rail or drawer beside it (`ScaffoldNavigationData.keepsSideNavigation`); also on the outer graph.
 */
/**
 * @property preselect the record kind to pre-filter to (the [SearchType] name), or null to open on all
 *   kinds. Carried as a String so it is a plain optional nav argument — the magnifier opens with none, a
 *   Home action (e.g. Add note → CLIENT, Repayment → LOAN) opens with the kind it acts on.
 */
@Serializable
data class SearchRoute(
    val preselect: String? = null,
)

/** Opens global search, optionally pre-filtered to [preselect]. */
fun NavController.navigateToSearch(preselect: SearchType? = null) = navigate(SearchRoute(preselect?.name))

/** The global-search scope the directory's search bar pre-selects for a scope tab. */
internal fun DirectoryTab.toSearchType(): SearchType = when (this) {
    DirectoryTab.Clients -> SearchType.CLIENT
    DirectoryTab.Groups -> SearchType.GROUP
    DirectoryTab.Centres -> SearchType.CENTRE
}

internal fun NavGraphBuilder.searchDestination(
    onBack: () -> Unit,
    onOpen: (SearchType, Long) -> Unit,
    onOpenRecent: (RecentRecord) -> Unit,
) {
    composableWithPushTransitions<SearchRoute> { entry ->
        val preselect = entry.toRoute<SearchRoute>().preselect
            ?.let { name -> SearchType.entries.firstOrNull { it.name == name } }
        SearchScreen(onBack = onBack, onOpen = onOpen, onOpenRecent = onOpenRecent, preselect = preselect)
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
        SearchType.LOAN -> navigateToLoanProfile(id.toInt())
        // The hit carries no deposit type, so this is the plain-savings summary (see SavingsSummary).
        SearchType.SAVINGS -> navigateToSavingsSummary(id.toInt())
    }
}

/** A recently opened record, from search's Recently opened. */
internal fun NavController.navigateToRecentRecord(record: RecentRecord) = navigateToRecent(record.kind, record.id)
