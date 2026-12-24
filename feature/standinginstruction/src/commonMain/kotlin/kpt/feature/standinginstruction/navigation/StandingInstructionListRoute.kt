/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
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

/**
 * Standing instructions scoped to the selected account when both account filters are supplied.
 *
 * @property clientId Owner of the source account.
 * @property accountId Source account identifier.
 * @property accountType Fineract portfolio account type ID.
 * @property currencyCode ISO currency code used for display.
 * @property decimalPlaces Maximum fractional digits supported by the source account.
 */
@Serializable
data class StandingInstructionListRoute(
    val clientId: Long,
    val accountId: Long? = null,
    val accountType: Int? = null,
    val currencyCode: String? = null,
    val decimalPlaces: Int = 2,
) {
    init {
        require(decimalPlaces in 0..20) { "Unsupported currency precision: $decimalPlaces" }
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
    decimalPlaces: Int = 2,
    navOptions: NavOptions? = null,
) = navigate(
    StandingInstructionListRoute(
        clientId = clientId,
        accountId = accountId,
        accountType = accountType?.id,
        currencyCode = currencyCode,
        decimalPlaces = decimalPlaces,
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
