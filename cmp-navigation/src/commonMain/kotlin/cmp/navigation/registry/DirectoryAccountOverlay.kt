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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.serverconfig.ServerConfigRepository
import kpt.core.data.session.SessionRepository
import kpt.core.model.objects.users.User
import kpt.core.model.utils.ServerConfig
import kpt.feature.home.dashboard.AvatarMenu
import kpt.feature.home.dashboard.HomeGreeting
import kpt.feature.home.dashboard.HomeNavigation
import kpt.feature.settings.signout.SignOutAction
import kpt.feature.settings.signout.SignOutDialog
import kpt.feature.settings.signout.SignOutViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * The account menu over the D8 Clients directory's toolbar avatar — the SAME menu Home's avatar opens.
 *
 * The directory draws its own toolbar (so the shell's [DashboardTopBar] no longer sits over the Clients
 * tab), yet the avatar must reach the account menu exactly as Home does. A feature never depends on
 * another, so `feature/client` cannot import Home's `AvatarMenu` or Settings' sign-out dialog; instead
 * it invokes this opaque overlay slot, authored here in the fork seam where both already live (mirrors
 * how `homeBody` wraps `HomeDashboardScreen` with the sign-out dialog).
 *
 * It is rendered UNCONDITIONALLY by the directory (passing [expanded]) so the [SignOutViewModel] and its
 * confirm dialog survive the menu closing: tapping "Sign out" dismisses the menu and then shows the
 * keep-or-clear dialog, just like Home.
 *
 * @param outerNav the authenticated-graph controller, so Profile / Settings / Offline&sync / Path
 *   tracking push full-screen above the bottom bar (via [navigateHome]).
 * @param expanded whether the avatar menu is open.
 * @param onDismiss closes the menu.
 */
@Composable
internal fun DirectoryAccountOverlay(
    outerNav: NavController,
    expanded: Boolean,
    onDismiss: () -> Unit,
) {
    val signOutViewModel: SignOutViewModel = koinViewModel()
    val signOut by signOutViewModel.stateFlow.collectAsStateWithLifecycle()
    if (expanded) {
        AvatarMenu(
            greeting = rememberSignedInGreeting(),
            onNavigate = { target ->
                onDismiss()
                if (target == HomeNavigation.SignOut) {
                    // Sign out is the Settings keep-or-clear flow; its dialog is hosted below so it
                    // outlives the menu (never navigated — see navigateFromAvatarMenu).
                    signOutViewModel.trySendAction(SignOutAction.Requested)
                } else {
                    outerNav.navigateHome(target)
                }
            },
            onDismiss = onDismiss,
        )
    }
    if (signOut.confirming) {
        SignOutDialog(state = signOut, onAction = signOutViewModel::trySendAction)
    }
}

/**
 * The signed-in user as a [HomeGreeting], for the account menu header — the same sources and rules as
 * [rememberSignedInInitials], plus the name, office and tenant the menu's header line shows. Emits an
 * empty greeting until the session loads.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
internal fun rememberSignedInGreeting(): HomeGreeting {
    val session = koinInject<SessionRepository>()
    val dashboard = koinInject<DashboardRepository>()
    val serverConfig = koinInject<ServerConfigRepository>()
    val scope = rememberCoroutineScope()
    val greeting = remember(session, dashboard, serverConfig, scope) {
        session.sessionStream(scope).state
            .filterIsInstance<ScreenState.Content<User>>()
            .flatMapLatest { content ->
                val user = content.data
                val username = user.username.orEmpty()
                val office = user.officeName.orEmpty()
                combine(
                    dashboard.userStream(user.userId, scope).state,
                    serverConfig.serverConfigStream(scope).state,
                ) { userState, configState ->
                    val me = (userState as? ScreenState.Content)?.data
                    val first = me?.firstname?.trim().orEmpty().ifEmpty { username }.titleCased()
                    val last = me?.lastname?.trim().orEmpty()
                    val initials = (first.take(1) + last.take(1)).uppercase()
                        .ifEmpty { username.take(1).uppercase() }
                    val tenant = (configState as? ScreenState.Content<ServerConfig>)?.data?.tenant.orEmpty()
                    HomeGreeting(
                        firstName = first,
                        initials = initials,
                        username = username,
                        officeName = office,
                        tenant = tenant,
                    )
                }
            }
    }
    return greeting.collectAsState(initial = HomeGreeting()).value
}

/** Fineract often stores names upper-case ("IRVING"); the header reads them as a name ("Irving"). */
private fun String.titleCased(): String = if (isNotEmpty() && this == uppercase()) {
    split(" ").joinToString(" ") { word -> word.lowercase().replaceFirstChar { it.uppercase() } }
} else {
    this
}
