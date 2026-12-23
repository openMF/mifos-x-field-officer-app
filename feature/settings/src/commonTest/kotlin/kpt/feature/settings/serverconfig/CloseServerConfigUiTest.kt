/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.settings.serverconfig

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navOptions
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertTrue

@Serializable
internal data object TestSignInRoute

@Serializable
internal data object TestHomeRoute

@OptIn(ExperimentalTestApi::class)
class CloseServerConfigUiTest {

    @Test
    fun aSwitchThatSignedOutLandsOnSignInNotABlankScreen() = runComposeUiTest {
        // Device-found 2026-12-10: signed in, Settings › Server › Try as → Sign out and switch left a blank screen.
        // Signing out already routed the root to sign-in (clearing the stack); the screen's own "return to sign in"
        // then popped THAT, leaving nothing.
        lateinit var nav: NavHostController
        setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = TestHomeRoute) {
                composable<TestHomeRoute> {}
                composable<TestSignInRoute> {}
                composable<ServerConfigRoute> {}
            }
        }
        runOnIdle {
            nav.navigate(ServerConfigRoute)
            // What the root does on sign-out: sign-in, everything else popped.
            nav.navigate(TestSignInRoute, navOptions { popUpTo(nav.graph.id) { inclusive = true } })
            nav.closeServerConfig()
        }
        waitForIdle()
        runOnIdle { assertTrue(nav.currentDestination?.hasRoute<TestSignInRoute>() == true, "on sign-in, not blank") }
    }

    @Test
    fun signedOutItClosesTheServerScreenBackToSignIn() = runComposeUiTest {
        lateinit var nav: NavHostController
        setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = TestSignInRoute) {
                composable<TestSignInRoute> {}
                composable<ServerConfigRoute> {}
            }
        }
        runOnIdle {
            nav.navigate(ServerConfigRoute)
            nav.closeServerConfig()
        }
        waitForIdle()
        runOnIdle { assertTrue(nav.currentDestination?.hasRoute<TestSignInRoute>() == true, "on sign-in, not blank") }
    }
}
