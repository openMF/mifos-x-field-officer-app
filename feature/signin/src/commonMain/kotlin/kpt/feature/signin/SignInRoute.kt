/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.signin

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithStayTransitions
import kpt.feature.signin.ui.SignInScreen

/**
 * The sign-in screen.
 *
 * @property reason why the officer is here: null for an ordinary sign-in, [REASON_APP_LOCK_ATTEMPTS] when the app
 *   lock signed them out after 5 wrong passcodes (flow.yaml#entry_points — drives `signed_out_notice`)
 */
@Serializable
data class SignInRoute(val reason: String? = null) {
    /** The route's argument key and its known values. */
    companion object {
        /** The [SignInRoute.reason] argument's key in the destination's saved state. */
        const val REASON_KEY = "reason"

        /** Signed out by the app lock after 5 wrong passcodes (FR-LOCK-04). */
        const val REASON_APP_LOCK_ATTEMPTS = "app_lock_attempts"
    }
}

/** Opens the sign-in screen; [reason] explains a sign-out the officer did not choose. */
fun NavController.navigateToSignIn(navOptions: NavOptions? = null, reason: String? = null) =
    navigate(SignInRoute(reason), navOptions)

/**
 * Login is NOT annotated `@FeatureDestination`.
 *
 * That annotation registers a destination on the AUTHENTICATED graph, which is exactly where login
 * must not be — it is the gate in front of it. The app shell owns where sign-in sits in the
 * navigation graph, so this stays a plain builder the shell installs deliberately.
 */
fun NavGraphBuilder.signInDestination(
    onLoggedIn: () -> Unit,
    onUpdateServerConfig: () -> Unit,
) {
    composableWithStayTransitions<SignInRoute> {
        SignInScreen(
            onLoggedIn = onLoggedIn,
            onUpdateServerConfig = onUpdateServerConfig,
        )
    }
}
