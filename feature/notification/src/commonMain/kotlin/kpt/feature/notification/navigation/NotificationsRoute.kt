/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.notification.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.model.access.GatedLink
import kpt.core.model.notification.AppNotification
import kpt.core.ui.access.ifAllowed
import kpt.feature.notification.ui.NotificationTarget
import kpt.feature.notification.ui.NotificationsScreen
import kpt.feature.notification.ui.target

/** The top bar's bell. */
@Serializable
data object NotificationsRoute

/**
 * Where a screen in this feature opens a record owned by another feature. A feature never depends on
 * another, so these are callbacks; `ForkFeatureRegistry` fills each with the owning feature's `navigateTo…`.
 *
 * @property openLoan opens a loan's profile
 * @property openClient opens a client's profile
 * @property openGroup opens a group's details
 * @property openCenter opens a centre's details
 * @property openSavings opens a savings account's summary
 */
data class NotificationLinks(
    val openLoan: GatedLink<(loanId: Int) -> Unit>,
    val openClient: GatedLink<(clientId: Int) -> Unit>,
    val openGroup: GatedLink<(groupId: Int) -> Unit>,
    val openCenter: GatedLink<(centerId: Int) -> Unit>,
    val openSavings: GatedLink<(accountId: Int) -> Unit>,
)

/**
 * Registers the notifications screen in the nav graph. Not `@FeatureDestination`: a notification
 * opens the record it is about, in another feature, so `ForkFeatureRegistry` registers it with
 * [NotificationLinks].
 */
fun NavGraphBuilder.notificationsDestination(navController: NavController, links: NotificationLinks) {
    composableWithPushTransitions<NotificationsRoute> {
        // Only the records the user may read open; a notification about any other stays as text.
        val open = OpenRecord(
            loan = links.openLoan.ifAllowed(),
            client = links.openClient.ifAllowed(),
            group = links.openGroup.ifAllowed(),
            center = links.openCenter.ifAllowed(),
            savings = links.openSavings.ifAllowed(),
        )
        NotificationsScreen(
            onNavigateBack = { navController.popBackStack() },
            onOpen = { open.recordOf(it) },
        )
    }
}

/** Opens the notifications screen. */
fun NavController.navigateToNotifications() = navigate(NotificationsRoute)

/** The record links the user may use; null for a kind they may not read. */
private class OpenRecord(
    val loan: ((Int) -> Unit)?,
    val client: ((Int) -> Unit)?,
    val group: ((Int) -> Unit)?,
    val center: ((Int) -> Unit)?,
    val savings: ((Int) -> Unit)?,
) {
    /** Opens the record a notification is about; the screen only offers the tap for these kinds. */
    fun recordOf(notification: AppNotification) {
        val id = notification.objectId?.toInt() ?: return
        when (notification.target) {
            NotificationTarget.LOAN -> loan?.invoke(id)
            NotificationTarget.CLIENT -> client?.invoke(id)
            NotificationTarget.GROUP -> group?.invoke(id)
            NotificationTarget.CENTER -> center?.invoke(id)
            NotificationTarget.SAVINGS -> savings?.invoke(id)
            null -> Unit
        }
    }
}
