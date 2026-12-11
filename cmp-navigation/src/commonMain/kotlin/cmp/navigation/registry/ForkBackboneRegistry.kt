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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import kpt.core.base.ui.nav.popBackStackSafely
import kpt.core.model.access.Access
import kpt.core.model.recent.RecentKind
import kpt.feature.about.navigation.navigateToAbout
import kpt.feature.activate.navigation.navigateToActivateClient
import kpt.feature.appflow.navigation.navigateToAllFeatures
import kpt.feature.applock.navigateToSecurity
import kpt.feature.center.navigation.navigateToCenterDetail
import kpt.feature.checkerinbox.navigation.navigateToCheckerInbox
import kpt.feature.client.navigation.navigateToClientProfile
import kpt.feature.client.navigation.navigateToCreateNewClient
import kpt.feature.collectionsheet.navigation.navigateToIndividualCollectionSheet
import kpt.feature.groups.navigation.navigateToGroupsDetail
import kpt.feature.home.dashboard.AllActionsOverlay
import kpt.feature.home.dashboard.HomeDashboardScreen
import kpt.feature.home.dashboard.HomeNavigation
import kpt.feature.home.dashboard.loanQueueDestination
import kpt.feature.home.dashboard.missingKycDestination
import kpt.feature.home.dashboard.navigateToLoanQueue
import kpt.feature.home.dashboard.navigateToMissingKyc
import kpt.feature.home.dashboard.navigateToPendingClients
import kpt.feature.home.dashboard.pendingClientsDestination
import kpt.feature.loan.navigation.navigateToLoanProfile
import kpt.feature.notification.navigation.navigateToNotifications
import kpt.feature.offlinesync.navigation.navigateToOfflineSync
import kpt.feature.offlinesync.sync.navigateToSyncDrafts
import kpt.feature.offlinesync.sync.navigateToSyncSheet
import kpt.feature.pathtracking.navigation.navigateToPathTracking
import kpt.feature.profile.identity.ProfileBody
import kpt.feature.profile.navigateToProfile
import kpt.feature.profile.profileDestination
import kpt.feature.report.navigation.navigateToReport
import kpt.feature.report.navigation.navigateToReports
import kpt.feature.settings.SettingsBody
import kpt.feature.settings.navigateToSettings
import kpt.feature.settings.notificationDestination
import kpt.feature.settings.serverconfig.navigateToServerConfig
import kpt.feature.settings.settingsDestination
import kpt.feature.settings.signout.SignOutAction
import kpt.feature.settings.signout.SignOutDialog
import kpt.feature.settings.signout.SignOutViewModel
import kpt.feature.settings.syncAndDraftsDestination
import org.koin.compose.viewmodel.koinViewModel
import kpt.feature.home.dashboard.canCreate as homeCanCreate

/**
 * ForkBackboneRegistry — the FORK-OWNED white-label seam for the app **backbone** (the home-tab body and,
 * as forks grow, backbone module overrides).
 *
 * It is the home-body twin of [ForkFeatureRegistry] (which owns feature routes + DI). The template shell —
 * `feature/home`'s `HomeScreen` (top bar + settings) and the `cmp-navigation` navbar graph — carries ZERO
 * demo imports and simply renders whatever body this seam provides. A fork swaps its dashboard by editing
 * THIS ONE file, never the template shell. Ownership: `owner: fork` in customization-surface.yaml, so a
 * template sync full-copies the shell while this file (and its body) survives.
 *
 * S5 heal (epic pure-white-label-store5-network, T7): the 12 hardcoded `navigateToX` demo lambdas used to
 * thread through FIVE template layers (AuthenticatedNavigation → navbarGraph → navbarScreen → homeGraph →
 * HomeScreen) just to reach the fork-owned [HomeDashboard]. They now live here, in one fork-owned place —
 * the shell only forwards an opaque `homeBody`.
 */
object ForkBackboneRegistry {
    /**
     * The home tab's body. `HomeScreen` renders this inside its framework-owned Scaffold. The template
     * default is the demo Money-Toolkit dashboard wired to its feature destinations; `customizer --clean`
     * strips the fenced block below, leaving `{ }` — an empty backbone body for the fork to fill.
     */
    val homeBody: @Composable (NavController) -> Unit = { navController ->
        // The D4 Home (MIFOSAC-860): the search bar is its top, so every tap here — search, sync, the avatar
        // menu, the modules — leaves through one HomeNavigation mapping. Sign out from the avatar menu opens
        // the same keep-or-clear dialog Settings uses.
        val signOutViewModel: SignOutViewModel = koinViewModel()
        val signOut by signOutViewModel.stateFlow.collectAsStateWithLifecycle()
        HomeDashboardScreen(
            onNavigate = { target ->
                if (target == HomeNavigation.SignOut) {
                    signOutViewModel.trySendAction(SignOutAction.Requested)
                } else {
                    navController.navigateHome(target)
                }
            },
        )
        if (signOut.confirming) SignOutDialog(state = signOut, onAction = signOutViewModel::trySendAction)
    }

    /**
     * The settings tab's INNER content. The template-owned `SettingsScreen` shell (via
     * `settingsDestination`) forwards this opaque seam; the fork owns this body. It wires the
     * back / sync-and-drafts / dev-menu callbacks into the demo [SettingsDemoBody], so the
     * merge-owned shell carries no `kpt.feature.settings.*` content wiring. `customizer --clean`
     * strips the fenced block, leaving `{ }` for the fork to fill (mirrors `homeBody`). WS01 / AC7.
     */
    val settingsBody: @Composable (NavController) -> Unit = { navController ->
        // Settings content (S7). This seam was EMPTY — the same class as `profileBody` below, and
        // with a worse symptom: `HomeDestinationsScreen.SettingsScreen` declares `isMigrated = true`,
        // so the drawer routed to a destination that rendered NOTHING. No crash, no log, a blank
        // screen. Found on device 2026-10-22; the desktop suite missed it because every settings
        // test drives `SettingsScreenContent` directly and never passes through this seam.
        //
        // `SettingsBody` is the fork's stand-in for the stripped `demo.SettingsDemoBody`: it owns the
        // theme/language dialog state that the stateless, `internal` content composable cannot.
        SettingsBody(
            onBackClick = { navController.popBackStackSafely() },
            onSyncAndDraftsClick = { navController.navigateToSyncDrafts() },
            onServerConfigClick = { navController.navigateToServerConfig() },
            onAboutClick = { navController.navigateToAbout() },
            onOfflineSyncClick = { navController.navigateToOfflineSync() },
            onSecurityClick = { navController.navigateToSecurity() },
        )
    }

    /**
     * The profile tab's INNER content. `ProfileScreen` (the template shell) forwards this opaque
     * seam so the shell carries no `kpt.feature.profile.*` content imports; the fork owns this body.
     * `customizer --clean` strips the fenced block, leaving `{ }` for the fork to fill (mirrors
     * `homeBody`). WS01 / AC7.
     */
    val profileBody: @Composable (NavController) -> Unit = { navController ->
        // The officer's account (screens/profile). Sign-out is the Settings flow (its dialog and
        // ViewModel); it is supplied here because a feature never depends on another.
        val signOutViewModel: SignOutViewModel = koinViewModel()
        val signOut by signOutViewModel.stateFlow.collectAsStateWithLifecycle()
        ProfileBody(
            onBack = { navController.popBackStackSafely() },
            onServerSettings = { navController.navigateToServerConfig() },
            onSignOut = { signOutViewModel.trySendAction(SignOutAction.Requested) },
            // The app flow by role lives under Profile → Roles, not on the main screens.
            onAllFeatures = { navController.navigateToAllFeatures() },
            signOutDialog = {
                if (signOut.confirming) SignOutDialog(state = signOut, onAction = signOutViewModel::trySendAction)
            },
        )
    }

    /**
     * Route the authenticated navbar to the Settings backbone. Kept here so the
     * merge-owned `AuthenticatedNavigation.kt` shell carries no `kpt.feature.*`
     * imports (mirrors the `homeBody` seam pattern).
     */
    val navigateToSettings: (NavController) -> Unit = { it.navigateToSettings() }

    /**
     * What the shell's Create (the rail and the drawer, D4) opens: Home's All actions, over the current tab. Kept
     * here so the merge-owned navbar carries no feature import.
     */
    val createSheet: @Composable (NavController, onDismiss: () -> Unit) -> Unit = { navController, onDismiss ->
        AllActionsOverlay(onNavigate = { navController.navigateHome(it) }, onDismiss = onDismiss)
    }

    /** Whether the shell shows Create for [Access] — hidden for supervisors and read-only users (never disabled). */
    // Home's check, imported under another name: the bare name resolves to this property and recursed forever.
    val canCreate: (Access) -> Boolean = { access -> homeCanCreate(access) }

    /**
     * Route the dashboard top bar's bell to the Notification backbone. Same seam shape as
     * [navigateToSettings] and for the same reason: it keeps the `kpt.feature.settings` import out
     * of the merge-owned shell, which `customization-surface.yaml` has as `owner: merge`.
     */
    // The bell opens Fineract's notifications (feature/notification), not the template's static
    // placeholder in feature/settings — that destination stays registered but nothing routes to it.
    val navigateToNotification: (NavController) -> Unit = { it.navigateToNotifications() }

    /** The top bar's avatar menu → Profile (2026-11-28 redesign: the avatar left Home's greeting). */
    val navigateToProfile: (NavController) -> Unit = { it.navigateToProfile() }

    /**
     * Backbone (framework) nav destinations — settings, notification, sync-and-drafts.
     * The showcase dev entries hang off the generic `devMenuEntries` slot from
     * [ForkShowcaseRegistry.devSettingsEntries]; a `--clean` fork drops to `emptyList()`
     * and the Settings dev menu hides.
     */
    val backboneDestinations: NavGraphBuilder.(NavController) -> Unit = { navController ->
        notificationDestination(onBackClick = { navController.popBackStackSafely() })
        syncAndDraftsDestination(
            onBackClick = { navController.popBackStackSafely() },
            // Names each create draft and reopens its form (fork routing; template screen unchanged).
            draftExtras = { rememberCreateDraftExtras(navController) },
        )
        // Settings inner content flows through the fork-owned `settingsBody` seam (WS01 / AC7); the
        // template `settingsDestination` shell forwards this opaque body, carrying no demo wiring.
        settingsDestination(settingsBody = { ForkBackboneRegistry.settingsBody(navController) })
        // Profile opens from the Home avatar (the drawer header did, until the drawer was removed
        // 2026-10-27), and Home taps leave through this outer controller.
        profileDestination(profileBody = { ForkBackboneRegistry.profileBody(navController) })
        // Search on the OUTER graph too. The top bar's magnifier opens it inside the inner (bottom-bar)
        // host, but `homeBody` only receives this outer controller, and navigating to a route the
        // graph lacks crashes ("Destination with route SearchRoute cannot be found" — device,
        // 2026-10-27, Home's Search quick action). Same screen and callbacks, opened full-screen.
        searchDestination(
            onBack = { navController.popBackStackSafely() },
            onOpen = navController::navigateToSearchResult,
            onOpenRecent = navController::navigateToRecentRecord,
        )
        loanQueueDestination(
            onBack = { navController.popBackStackSafely() },
            onLoanClick = { loanId -> navController.navigateToLoanProfile(loanId.toInt()) },
        )
        // Clients pending activation: Activate on each row, gated by ACTIVATE_CLIENT like the client's own.
        pendingClientsDestination(
            onBack = { navController.popBackStackSafely() },
            onClientClick = { clientId -> navController.navigateToClientProfile(clientId.toInt()) },
            activate = AppFlow.ACTIVATE_CLIENT.gate { clientId ->
                navController.navigateToActivateClient(clientId.toInt())
            },
        )
        // Documents missing: a row opens the client, where the identifier is added.
        missingKycDestination(
            onBack = { navController.popBackStackSafely() },
            onClientClick = { clientId -> navController.navigateToClientProfile(clientId.toInt()) },
        )
    }
}

/** Where each Home tap goes (D4). Actions that act on a client open Search to pick one. */
internal fun NavController.navigateHome(target: HomeNavigation) {
    when (target) {
        HomeNavigation.Search -> navigateToSearch()
        HomeNavigation.CollectionSheet -> navigateToIndividualCollectionSheet()
        HomeNavigation.NewClient -> navigateToCreateNewClient()
        HomeNavigation.CheckerInbox -> navigateToCheckerInbox()
        is HomeNavigation.LoanQueue -> navigateToLoanQueue(target.status)
        HomeNavigation.PendingClients -> navigateToPendingClients()
        HomeNavigation.MissingKyc -> navigateToMissingKyc()
        is HomeNavigation.Report -> navigateToReport(target.name)
        HomeNavigation.Reports -> navigateToReports()
        is HomeNavigation.Record -> navigateToRecent(target.kind, target.id)
        is HomeNavigation.SearchResult -> navigateToSearchResult(target.type, target.id)
        else -> navigateFromAvatarMenu(target)
    }
}

/** The avatar menu's targets, and the sync icon / first-sync row (D6: the icon opens the Sync & offline sheet). */
private fun NavController.navigateFromAvatarMenu(target: HomeNavigation) {
    when (target) {
        HomeNavigation.OfflineSync -> navigateToOfflineSync()
        HomeNavigation.SyncSheet -> navigateToSyncSheet()
        HomeNavigation.Profile -> navigateToProfile()
        HomeNavigation.Settings -> navigateToSettings()
        HomeNavigation.PathTracking -> navigateToPathTracking()
        // Handled by homeBody (the sign-out dialog), never navigated; the rest are Home's own.
        else -> Unit
    }
}

internal fun NavController.navigateToRecent(kind: RecentKind, id: Long) = when (kind) {
    RecentKind.CLIENT -> navigateToClientProfile(id.toInt())
    RecentKind.GROUP -> navigateToGroupsDetail(id.toInt())
    RecentKind.CENTER -> navigateToCenterDetail(id.toInt())
    RecentKind.LOAN -> navigateToLoanProfile(id.toInt())
}
