/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:Suppress("MatchingDeclarationName")

package kpt.feature.standinginstruction.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.FeatureDestination
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.base.ui.nav.popBackStackSafely
import kpt.core.model.standinginstruction.StandingInstructionAccountType
import kpt.feature.standinginstruction.list.StandingInstructionListScreen

/** A client's standing instructions, optionally restricted to one loan or savings account. */
@Serializable
internal data class StandingInstructionListRoute(
    val clientId: Long,
    val accountId: Long? = null,
    val accountType: Int? = null,
    val currencyCode: String? = null,
) {
    init {
        require((accountId == null) == (accountType == null)) {
            "Account ID and account type must be supplied together."
        }
    }
}

/** Supply both [accountId] and [accountType] for an account, or omit both for the client list. */
fun NavController.navigateToStandingInstructions(
    clientId: Long,
    accountId: Long? = null,
    accountType: StandingInstructionAccountType? = null,
    currencyCode: String? = null,
    navOptions: NavOptions? = null,
) = navigate(
    StandingInstructionListRoute(
        clientId = clientId,
        accountId = accountId,
        accountType = accountType?.id,
        currencyCode = currencyCode,
    ),
    navOptions,
)

/** Registers the list in the authenticated navigation graph. */
@FeatureDestination
fun NavGraphBuilder.standingInstructionDestinations(navController: NavController) {
    composableWithPushTransitions<StandingInstructionListRoute> {
        StandingInstructionListScreen(
            onBackPressed = navController::popBackStackSafely,
        )
    }
}
