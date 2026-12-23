/*
 * Copyright 2025 Mifos Initiative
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
import androidx.navigation.NavHostController
import cmp.navigation.authenticatednavbar.AuthenticatedNavBarTabItem
import kpt.core.model.access.Access
import kpt.core.ui.navigation.NavigationItem
import kpt.feature.center.navigation.navigateToCenterDetail
import kpt.feature.center.navigation.navigateToCreateCenter
import kpt.feature.checkerinbox.navigation.InboxTab
import kpt.feature.checkerinbox.navigation.inboxTabGraph
import kpt.feature.client.navigation.ClientTab
import kpt.feature.client.navigation.clientTabGraph
import kpt.feature.collectionsheet.navigation.CollectTab
import kpt.feature.collectionsheet.navigation.collectTabGraph
import kpt.feature.groups.navigation.navigateToCreateGroup
import kpt.feature.groups.navigation.navigateToGroupsDetail
import kpt.feature.report.navigation.ReportsTab
import kpt.feature.report.navigation.reportsTabGraph

/**
 * ForkTabRegistry — the FORK-OWNED white-label seam for the authenticated bottom-nav tabs.
 *
 * The template navbar (`AuthenticatedNavbarNavigationScreenContent`) reads [tabs] and renders them
 * generically, so adding/removing a tab is a ONE-file edit here — no longer a scattered change across a
 * sealed-class + item list + click `when` + NavHost. The backbone Home + Profile tabs are always present
 * (they are the app shell); a fork appends its own via [extraTabs]. Ownership: `owner: fork` in
 * customization-surface.yaml (S6 heal, epic pure-white-label-store5-network T7).
 */
object ForkTabRegistry {
    /** Fork tabs appended after the backbone Home/Profile tabs. Template default = none. */
    /**
     * Feature-contributed bottom-nav tabs, DERIVED from `@FeatureTab`.
     *
     * `:cmp-navigation:generateFeatureTabs` collects every `@FeatureTab` object across the feature
     * modules into [GeneratedFeatureTabs], so a feature declares its own tab rather than the fork
     * editing this file. Empty until some feature annotates one.
     *
     * An INLINE tab still has to register its top screen on the inner NavHost via
     * [extraInlineTabDestinations] — this list puts the tab in the bar, not its destination.
     */
    val extraTabs: List<NavigationItem> = GeneratedFeatureTabs

    /**
     * Fork registration of INLINE extra-tab TOP destinations into the navbar's INNER NavHost.
     *
     * Any extra tab whose [NavigationItem.inlineTab] is `true` (the default) MUST register its start
     * destination here, so that tapping the tab swaps content WITHIN the scaffold — the bottom bar stays
     * visible and the tab keeps its own back stack, exactly like the backbone Home/Profile tabs. Without
     * an inline registration an `inlineTab = true` tab would have nothing to render inline.
     *
     * The lambda runs with a [NavGraphBuilder] receiver (register destinations here) and receives:
     *  - `innerNav`  — the navbar's inner [NavHostController]; use it for tab-local navigation such as
     *                  returning to the Home tab (`innerNav.navigate(HomeRoute) { … }`).
     *  - `outerNav`  — the OUTER authenticated-graph [NavController]; use it for DRILL-DOWN navigation to
     *                  full-screen feature routes (`outerNav.navigateToItemDetail(id)`), which correctly
     *                  push above the scaffold and hide the bar — the standard drill-down affordance.
     *
     * Registering a tab's top screen here does NOT conflict with also registering it (or its drill-downs)
     * on the outer graph via `ForkFeatureRegistry.featureDestinations` — the two NavHosts are independent, so
     * a screen reachable both as a tab (inline) and as a push from another feature (full-screen) is fine.
     *
     * Template default = no-op (the template ships no inline extra tabs). `owner: fork`.
     */
    val extraInlineTabDestinations: NavGraphBuilder.(innerNav: NavHostController, outerNav: NavController) -> Unit =
        { _, outerNav ->
            // Each tab's own graph. `outerNav` (not innerNav) is handed to every one of them so a
            // DETAIL drill-down pushes on the authenticated graph and covers the bottom bar, while
            // the list stays inline and the bar persists.
            clientTabGraph(
                outerNav,
                onOpenSearch = { tab -> outerNav.navigateToSearch(tab.toSearchType()) },
                onOpenGroup = AppFlow.OPEN_GROUP.gate { outerNav.navigateToGroupsDetail(it) },
                onOpenCenter = AppFlow.OPEN_CENTER.gate { outerNav.navigateToCenterDetail(it) },
                // The directory draws its own toolbar, so the shell's avatar no longer sits over it —
                // hand it the SAME avatar + account menu Home opens, authored in the fork seam.
                avatarInitials = { rememberSignedInInitials() },
                accountOverlay = { expanded, onDismiss ->
                    DirectoryAccountOverlay(outerNav, expanded, onDismiss)
                },
                // The Groups/Centres tabs' Create FABs — clientTabGraph gates each by its CREATE permission.
                onCreateGroup = { outerNav.navigateToCreateGroup() },
                onCreateCenter = { outerNav.navigateToCreateCenter() },
            )
            collectTabGraph(outerNav)
            inboxTabGraph(checkerInboxLinks(outerNav))
            reportsTabGraph(outerNav)
        }

    /**
     * The bar, in order: Home · Clients · Collect · Inbox · Reports (D4, MIFOSAC-860 — home ui.yaml#navigation,
     * RESEARCH-navigation-ia). Centers and Groups left the bar: Search's type chips reach them.
     *
     * ## Why the order is written out instead of `addAll(extraTabs)`
     *
     * Every tab but Home arrives through `@FeatureTab`, in whatever order `generateFeatureTabs` scanned the
     * modules. Tab order is muscle memory for a field officer, not a code-generation detail, so it is named
     * here; the assertion below makes a NEW `@FeatureTab` fail loudly rather than silently never appear.
     */
    val tabs: List<NavigationItem> = buildList {
        add(AuthenticatedNavBarTabItem.HomeTab)
        add(ClientTab)
        add(CollectTab)
        add(InboxTab)
        add(ReportsTab)
    }.also { ordered ->
        // A feature that declares a @FeatureTab and is not listed above would build, register its
        // Koin module and its destinations, and never appear in the bar — the same silent
        // unreachability `ClientTab` was added to fix. Fail at startup instead.
        val unlisted = extraTabs.filterNot { tab -> ordered.any { it.testTag == tab.testTag } }
        check(unlisted.isEmpty()) {
            "@FeatureTab declared but not placed in ForkTabRegistry.tabs: " +
                unlisted.joinToString { it.testTag } +
                " — add it in the position the bar should show it."
        }
    }

    /**
     * Who may see each fork tab. Home is the backbone and always shown; every other tab MUST have a rule
     * (`AppFlowTest` fails otherwise) — hide, never disable (IA rule 1). Inbox has no single permission:
     * any checker right shows it.
     */
    val tabAccess: Map<String, (Access) -> Boolean> = mapOf(
        ClientTab.testTag to { access -> access.isAllowed(AppFlow.CLIENTS_TAB.entry) },
        CollectTab.testTag to { access -> access.isAllowed(AppFlow.COLLECTION_SHEET.entry) },
        InboxTab.testTag to { access -> access.hasAnyCheckerRight() },
        ReportsTab.testTag to { access -> access.canRunReports() },
    )

    /**
     * Tab roots that still take the shell's dashboard bar (search + notifications + avatar). D4: Home draws its own
     * search bar, and Collect, Inbox and Reports draw their own titled bars, so only Clients keeps it until its
     * own redesign.
     */
    // The Clients root is the D8 directory, which draws its own search toolbar + scope tabs — so the
    // shell no longer draws a bar over it (would be a second bar). Every other tab root draws its own.
    val tabsWithShellTopBar: Set<String> = emptySet()

    /** [tabs] the user may see. */
    fun visibleTabs(access: Access): List<NavigationItem> =
        tabs.filter { tab -> tabAccess[tab.testTag]?.invoke(access) ?: true }
}
