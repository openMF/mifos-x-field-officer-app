/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.applock

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import kpt.core.base.security.SecureVault
import kpt.core.base.security.VaultState
import kpt.feature.applock.ui.LockMode
import org.koin.compose.koinInject
import kpt.feature.applock.ui.AppLockScreen as FeatureAppLockScreen

/** The lock screen — a root-level destination, reached only from `RootNavScreen` when the app is locked. */
@Serializable
data object AppLockRoute

/**
 * Registers the lock screen — the fork-owned `feature/applock`. The mode follows the vault: a fresh install with the
 * app lock on has no credential yet, so it creates a passcode (Setup); otherwise it unlocks. Unlocking changes the
 * vault, and root navigation follows it.
 */
fun NavGraphBuilder.appLockDestination() {
    composable<AppLockRoute> {
        val vault = koinInject<SecureVault>()
        val vaultState by vault.state.collectAsStateWithLifecycle()
        val mode = if (vaultState is VaultState.NoCredential) LockMode.Setup else LockMode.Unlock
        FeatureAppLockScreen(mode = mode, instance = if (mode == LockMode.Setup) 0 else 1)
    }
}

/**
 * Navigates to the lock screen.
 *
 * @param navOptions root navigation passes options that clear the back stack, so Back cannot leave the lock.
 */
fun NavController.navigateToAppLock(navOptions: NavOptions? = null) {
    navigate(AppLockRoute, navOptions)
}
