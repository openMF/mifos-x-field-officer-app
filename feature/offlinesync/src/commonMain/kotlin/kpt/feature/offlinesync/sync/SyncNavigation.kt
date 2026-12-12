/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.sync

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.dialog
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.feature.offlinesync.navigation.navigateToOfflineSync

/** Home's sync icon → the Sync & offline sheet (D6). */
@Serializable
data object SyncSheetRoute

/** Sync & drafts (D6) — the fork's screen; the template's Settings one is no longer reached. */
@Serializable
data object SyncDraftsRoute

/**
 * Changed on the server (D6).
 *
 * @property id the conflict
 */
@Serializable
data class ConflictRoute(val id: String)

/**
 * What the D6 surfaces need from outside the feature — filled by the navigation registry, since a feature never
 * depends on another.
 *
 * @property extras the app's readable title and Open for a change (the create-draft names and their forms)
 * @property openForm open a conflict's form route
 */
data class SyncLinks(
    val extras: @Composable () -> (DraftRecord) -> ChangeRowExtras?,
    val openForm: (String) -> Unit,
)

/** Registers the Sync & offline sheet (a dialog over the screen that opened it), Sync & drafts and Conflict. */
fun NavGraphBuilder.syncDestinations(navController: NavController, links: SyncLinks) {
    dialog<SyncSheetRoute>(dialogProperties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Leaving the sheet for a page closes it first, so Back from that page returns to Home, not the sheet.
        fun leaveTo(open: () -> Unit) {
            navController.popBackStack()
            open()
        }
        SyncSheet(
            extras = links.extras(),
            onClose = { navController.popBackStack() },
            onOpenDrafts = { leaveTo { navController.navigateToSyncDrafts() } },
            onOpenOfflineSync = { leaveTo { navController.navigateToOfflineSync() } },
            onOpenConflict = { id -> leaveTo { navController.navigate(ConflictRoute(id)) } },
        )
    }
    composableWithPushTransitions<SyncDraftsRoute> {
        SyncDraftsScreen(
            extras = links.extras(),
            onBack = { navController.popBackStack() },
            onOpenConflict = { navController.navigate(ConflictRoute(it)) },
        )
    }
    composableWithPushTransitions<ConflictRoute> { entry ->
        ConflictScreen(
            conflictId = entry.toRoute<ConflictRoute>().id,
            onBack = { navController.popBackStack() },
            onOpenForm = links.openForm,
        )
    }
}

/** Opens the Sync & offline sheet. */
fun NavController.navigateToSyncSheet() = navigate(SyncSheetRoute)

/** Opens Sync & drafts. */
fun NavController.navigateToSyncDrafts() = navigate(SyncDraftsRoute)
