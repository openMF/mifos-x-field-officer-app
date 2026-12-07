/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.onboarding.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshots.SnapshotStateMap
import com.mohamedrejeb.calf.permissions.Camera
import com.mohamedrejeb.calf.permissions.ExperimentalPermissionsApi
import com.mohamedrejeb.calf.permissions.FineLocation
import com.mohamedrejeb.calf.permissions.Notification
import com.mohamedrejeb.calf.permissions.Permission
import com.mohamedrejeb.calf.permissions.PermissionState
import com.mohamedrejeb.calf.permissions.PermissionStatus

/**
 * Asks for onboarding's device permissions through Calf (operator decision 2026-12-07): one system dialog per
 * tap, real on Android and iOS. Calf's state is composition-bound, so the screen owns this and reports each answer
 * to the view model; onboarding never stores the answers — the OS does.
 */
@OptIn(ExperimentalPermissionsApi::class)
internal class OnboardingPermissions(
    private val states: Map<OnboardingPermission, PermissionState>,
    private val asked: SnapshotStateMap<OnboardingPermission, Boolean>,
) {
    /** Shows the system dialog for [permission]. */
    fun request(permission: OnboardingPermission) {
        asked[permission] = true
        states.getValue(permission).launchPermissionRequest()
    }

    /** Opens the app's system settings — the only way back from a permission refused for good. */
    fun openSettings(permission: OnboardingPermission) {
        states.getValue(permission).openAppSettings()
    }
}

/** Remembers the three permission states and reports every change of answer through [onStatus]. */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
internal fun rememberOnboardingPermissions(
    onStatus: (OnboardingPermission, OnboardingPermissionStatus) -> Unit,
): OnboardingPermissions {
    val report by rememberUpdatedState(onStatus)
    val asked = remember { mutableStateMapOf<OnboardingPermission, Boolean>() }
    val states = mapOf(
        OnboardingPermission.Location to rememberPermissionStateFor(Permission.FineLocation),
        OnboardingPermission.Camera to rememberPermissionStateFor(Permission.Camera),
        OnboardingPermission.Notifications to rememberPermissionStateFor(Permission.Notification),
    )
    states.forEach { (permission, state) ->
        key(permission) {
            val wasAsked = asked[permission] == true
            // Read on entry, after a dialog, and when the app returns from settings (Calf refreshes on resume).
            LaunchedEffect(state.status, wasAsked) { report(permission, state.status.toOnboarding(wasAsked)) }
        }
    }
    return remember(states, asked) { OnboardingPermissions(states, asked) }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun rememberPermissionStateFor(permission: Permission): PermissionState =
    com.mohamedrejeb.calf.permissions.rememberPermissionState(permission = permission)

/**
 * Maps Calf's status to the row's answer. Before the first ask Calf reports a refusal with no rationale, the same
 * as a permanent refusal — so "not asked yet" is decided by whether this screen has asked.
 */
@OptIn(ExperimentalPermissionsApi::class)
internal fun PermissionStatus.toOnboarding(asked: Boolean): OnboardingPermissionStatus = when (this) {
    PermissionStatus.Granted -> OnboardingPermissionStatus.Granted
    is PermissionStatus.Denied -> when {
        !asked -> OnboardingPermissionStatus.NotAsked
        shouldShowRationale -> OnboardingPermissionStatus.Denied
        else -> OnboardingPermissionStatus.DeniedPermanently
    }
    else -> OnboardingPermissionStatus.NotAsked
}
