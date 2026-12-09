/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.feature.applock.ui.AppLockScreen
import kpt.feature.applock.ui.LockMode

/**
 * Settings › Security (appLock security mode). Setup and unlock are not routes: [AppLockHost] draws them over the
 * navigation, so the screen underneath keeps its place.
 */
@Serializable
data object SecurityRoute

/** Registers Settings › Security; back returns to Settings. */
fun NavGraphBuilder.securityDestination(onBackClick: () -> Unit) {
    composableWithPushTransitions<SecurityRoute> {
        AppLockScreen(mode = LockMode.Security, onClose = onBackClick)
    }
}

/** Opens Settings › Security. */
fun NavController.navigateToSecurity() = navigate(SecurityRoute)
