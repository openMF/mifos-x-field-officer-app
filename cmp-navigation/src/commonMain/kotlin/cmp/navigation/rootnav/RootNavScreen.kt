/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.rootnav

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navOptions
import cmp.navigation.applock.AppLockRoute
import cmp.navigation.applock.appLockDestination
import cmp.navigation.applock.navigateToAppLock
import cmp.navigation.authenticated.AuthenticatedGraphRoute
import cmp.navigation.authenticated.authenticatedGraph
import cmp.navigation.authenticated.navigateToAuthenticatedGraph
import cmp.navigation.registry.ForkAppShell
import cmp.navigation.registry.ForkDeepLinkRegistry
import cmp.navigation.splash.SplashRoute
import cmp.navigation.splash.navigateToSplash
import cmp.navigation.splash.splashDestination
import cmp.navigation.ui.rememberKptNavController
import cmp.navigation.utils.toObjectNavigationRoute
import com.mobilebytelabs.kmptoolkit.deeplink.DeepLinkHandler
import kpt.core.base.designsystem.theme.motion
import kpt.core.base.security.SecureNavHandler
import kpt.core.base.ui.KptConnectivityBanner
import kpt.core.base.ui.util.KptSharedTransitionLayout
import kpt.core.base.ui.util.NonNullEnterTransitionProvider
import kpt.core.base.ui.util.NonNullExitTransitionProvider
import kpt.core.base.ui.util.RootTransitionProviders
import kpt.feature.onboarding.OnboardingRoute
import kpt.feature.onboarding.navigateToOnboarding
import kpt.feature.onboarding.onboardingDestination
import kpt.feature.settings.serverconfig.navigateToServerConfig
import kpt.feature.signin.SignInRoute
import kpt.feature.signin.navigateToSignIn
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/** Renders whichever destination `RootNavViewModel` resolved: splash, onboarding, auth, lock or the signed-in shell. */
@OptIn(ExperimentalAtomicApi::class)
@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
fun RootNavScreen(
    modifier: Modifier = Modifier,
    viewModel: RootNavViewModel = koinViewModel(),
    deepLinks: SecureNavHandler = koinInject(),
    navController: NavHostController = rememberKptNavController(name = "RootNavScreen"),
    onSplashScreenRemoved: () -> Unit = {},
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val previousStateReference = remember { AtomicReference(state) }

    val isNotSplashScreen = state != RootNavState.Splash
    LaunchedEffect(isNotSplashScreen) {
        if (isNotSplashScreen) onSplashScreenRemoved()
    }

    // Snapshot theme tokens once so the non-Composable transition lambdas capture
    // theme-resolved providers. Splash → main handoff suppresses motion; other transitions
    // use the M3 fade-through pattern, both honoring MaterialTheme.motion.
    val motion = MaterialTheme.motion
    val fadeThroughEnter = RootTransitionProviders.Kpt.Enter.fadeThrough(motion)
    val fadeThroughExit = RootTransitionProviders.Kpt.Exit.fadeThrough(motion)
    val noEnter = RootTransitionProviders.Kpt.Enter.none
    val noExit = RootTransitionProviders.Kpt.Exit.none

    // Column layout: connectivity stripe always sits above the NavHost.
    // The stripe's outer Box unconditionally claims statusBarsPadding() space so the
    // NavHost below it never sees the status-bar inset — inner TopAppBars start flush
    // against the stripe without double-padding. This covers ALL authenticated routes
    // (including Settings, Loans, etc.) without per-screen wiring.
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Sign-in shows its own offline notice (the D2 frame's `offline_notice`); the app-wide stripe there would say
        // the same thing twice. Hidden, the stripe also stops claiming the status bar, so sign-in pads it itself.
        val rootEntry by navController.currentBackStackEntryAsState()
        KptConnectivityBanner(showBanner = rootEntry?.destination?.hasRoute<SignInRoute>() != true)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .consumeWindowInsets(WindowInsets.statusBars),
        ) {
            // Shared-element host: publishes the SharedTransitionScope every destination below reads
            // through Modifier.sharedElementKey(...) (loans list row title → loan detail title).
            KptSharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = SplashRoute,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = { pickEnter(fadeThroughEnter, noEnter)(this) },
                    exitTransition = { pickExit(fadeThroughExit, noExit)(this) },
                    popEnterTransition = { pickEnter(fadeThroughEnter, noEnter)(this) },
                    popExitTransition = { pickExit(fadeThroughExit, noExit)(this) },
                ) {
                    splashDestination()
                    // First-run onboarding (feature/onboarding). Only reached when app-profile/app.yaml
                    // sets security.first_run_onboarding: true; this fork has a server-setup screen, so
                    // it passes it here.
                    onboardingDestination(onOpenServerConfig = navController::navigateToServerConfig)
                    // A fork's root-graph destinations (sign-in, server setup) — ForkAppShell.rootDestinations.
                    ForkAppShell.rootDestinations(this, navController)
                    authenticatedGraph(navController)
                    // The app lock (KMPPT-106): shown whenever the vault is locked or a passcode must be created.
                    appLockDestination()
                }
            }
        }
    }

    // Deep-link routing (fork-provided via ForkDeepLinkRegistry — the template ships no links). Inbound URIs are
    // captured by cmp-deep-link (KmpToolkit): Android auto-init reads the launch / onNewIntent Intent.data
    // with NO Activity wiring, parsed onto DeepLinkHandler. We read the retained lastReceived (a StateFlow
    // that survives the Splash → graph handoff, so a cold-start widget tap isn't dropped) and dispatch it
    // through the fork's ForkDeepLinkRegistry ONLY once the user is authenticated AND the authenticated graph is
    // on-screen — otherwise the root-state navigation below (which pops to the graph start) would discard the
    // destination. Held (not cleared) until then, so a first-run link resolves after Splash / onboarding.
    val pendingDeepLink by DeepLinkHandler.lastReceived.collectAsStateWithLifecycle()
    val deepLinkBackStackEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(pendingDeepLink, deepLinkBackStackEntry, state) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        // Deny by default (KMPPT-105): only schemes/hosts declared in app.yaml#security.deep_links reach the
        // fork's router. Anything else is dropped here, so a crafted link never gets to choose a destination.
        if (!deepLinks.isDeepLinkSafe(link.raw)) {
            DeepLinkHandler.clear()
            return@LaunchedEffect
        }
        val atAuthenticatedRoot = deepLinkBackStackEntry?.destination?.rootLevelRoute() ==
            AuthenticatedGraphRoute.toObjectNavigationRoute()
        if (state is RootNavState.UserUnlocked && atAuthenticatedRoot &&
            ForkDeepLinkRegistry.route(link, navController)
        ) {
            DeepLinkHandler.clear()
        }
    }

    val targetRoute = rootTargetRoute(state)

    // In some scenarios on an emulator the Activity can leak when recreated
    // if we don't first clear focus anytime we change the root destination.
    ClearFocus()

    // When state changes, navigate to different root navigation state
    val rootNavOptions = navOptions {
        // When changing root navigation state, pop everything else off the back stack:
        popUpTo(navController.graph.id) {
            inclusive = false
            saveState = false
        }
        launchSingleTop = true
        restoreState = false
    }

    // Use a LaunchedEffect to ensure we don't navigate too soon when the app first opens. This
    // avoids a bug that first appeared in Compose Material3 1.2.0-rc01 that causes the initial
    // transition to appear corrupted.
    LaunchedEffect(state) {
        // The "already at the correct root" guard lives INSIDE the effect, not as an early `return`
        // from the composable.
        //
        // It used to be an early return, and that made this LaunchedEffect leave and re-enter the
        // composition: while the app sat on a root destination the guard matched, the composable
        // returned before reaching here, and the effect was DISPOSED. The moment anything navigated
        // to a non-root destination — the first of which this fork added in S1, the server-config
        // screen reachable from sign-in — `currentRoute` stopped matching, the early return no longer
        // fired, and the effect ENTERED the composition fresh and ran again, even though `state` had
        // not changed. The result was a push immediately followed by a pop: measured on device at
        // 20ms, ServerConfigRoute -> SignInRoute, with no crash and nothing in the log to explain it.
        //
        // Re-entry re-runs a LaunchedEffect regardless of its key, so the guard has to be a condition
        // the effect evaluates, never a reason to remove the effect from the tree.
        val currentRoute = routeName(navController.currentDestination?.rootLevelRoute())
        if (currentRoute == targetRoute.toObjectNavigationRoute() &&
            previousStateReference.load() == state
        ) {
            previousStateReference.store(state)
            return@LaunchedEffect
        }
        previousStateReference.store(state)

        when (state) {
            RootNavState.Splash -> navController.navigateToSplash(rootNavOptions)
            // A first run shows onboarding once; Auth lands on the fork's backend sign-in, UserLocked on
            // the passcode app lock — see [rootTargetRoute].
            RootNavState.ShowOnboarding -> navController.navigateToOnboarding(rootNavOptions)
            RootNavState.Auth -> navController.navigateToSignIn(rootNavOptions)
            // Pops everything first: the signed-in screens must not stay underneath, reachable by Back.
            RootNavState.UserLocked -> navController.navigateToAppLock(rootNavOptions)
            is RootNavState.UserUnlocked -> navController.navigateToAuthenticatedGraph(
                navOptions = rootNavOptions,
            )
        }
    }
}

/**
 * A destination's route without its argument template. A route class with arguments registers as
 * `kpt.feature.signin.SignInRoute?reason={reason}`, while [toObjectNavigationRoute] gives the bare serial name;
 * comparing the two unstripped made the already-at-target guard above never match for such a route, which re-runs
 * the navigation on every re-entry — the push-then-pop it exists to prevent.
 */
internal fun routeName(route: String?): String? = route?.substringBefore('?')?.substringBefore('/')

private fun NavDestination?.rootLevelRoute(): String? = when {
    this == null -> null
    parent?.route == null -> route
    else -> parent.rootLevelRoute()
}

/**
 * Pick which pre-resolved enter provider applies, based on the target route. Splash → main
 * handoff suppresses animation (the splash has its own exit choreography); everything else
 * gets the M3 fade-through pattern.
 */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.pickEnter(
    fadeThrough: NonNullEnterTransitionProvider,
    none: NonNullEnterTransitionProvider,
): NonNullEnterTransitionProvider = when (targetState.destination.rootLevelRoute()) {
    SplashRoute.toObjectNavigationRoute() -> none
    else -> fadeThrough
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pickExit(
    fadeThrough: NonNullExitTransitionProvider,
    none: NonNullExitTransitionProvider,
): NonNullExitTransitionProvider = when (initialState.destination.rootLevelRoute()) {
    SplashRoute.toObjectNavigationRoute() -> none
    else -> fadeThrough
}

/**
 * Clear focus when the root destination changes — prevents an Activity leak on Android emulators
 * where a still-focused view holds a reference across recreation. The multiplatform
 * [LocalFocusManager] covers every target in one commonMain impl (Compose clears the underlying
 * platform focus on Android; a no-op where nothing is focused elsewhere), so no per-platform actual
 * is needed.
 */
@Composable
fun ClearFocus() {
    LocalFocusManager.current.clearFocus()
}

/**
 * The root destination each [RootNavState] maps to.
 *
 * Extracted from [RootNavScreen] so it can be asserted without a composition — the previous inline
 * `when` returned the empty STRING for `Auth`, `ShowOnboarding` and `UserLocked`, which made three of
 * five states unreachable dead ends. Worse, the caller feeds this to `toObjectNavigationRoute()`,
 * which is `<T : Any> T.() -> String` over the KClass serializer: on a `String` receiver it yields
 * `"kotlin.String"`, so the already-at-target comparison was silently comparing against that.
 *
 * Returning route OBJECTS removes the placeholder entirely. `ShowOnboarding` resolves to [OnboardingRoute]
 * (feature/onboarding, 2026-11-05 — the original shipped no onboarding and fell through to sign-in). `Auth` and
 * `UserLocked` resolve to [SignInRoute], as the original did (`6b66e8a43:RootNavScreen.kt` —
 * `else -> SignInRoute`): it passed `navigatePasscode = {}`, its passcode implementation being an Android-only
 * library (`libs/mifos-passcode`) with no multiplatform form.
 */
internal fun rootTargetRoute(state: RootNavState): Any = when (state) {
    RootNavState.Splash -> SplashRoute
    is RootNavState.UserUnlocked -> AuthenticatedGraphRoute
    RootNavState.ShowOnboarding -> OnboardingRoute
    // Auth -> the fork's backend sign-in; UserLocked -> the template's multiplatform passcode app lock
    // (KMPPT-106), adopted in the e6216d10 sync in place of the fork's old Android-only passcode fallback.
    RootNavState.Auth -> SignInRoute()
    RootNavState.UserLocked -> AppLockRoute
}
