/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.report.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.FeatureDestination
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.model.access.AppFeature
import kpt.core.model.access.UserAction
import kpt.core.ui.access.isAllowed
import kpt.feature.report.ui.cashier.CashierSummaryScreen
import kpt.feature.report.ui.list.ReportListScreen
import kpt.feature.report.ui.run.ReportRunScreen

/** The drawer's "Run Reports" — the original's `RunReportScreenRoute`. */
@Serializable
data object ReportListRoute

/**
 * One report, by name: its parameter form, then its result.
 *
 * @property reportName the Fineract report to run
 */
@Serializable
data class ReportRunRoute(val reportName: String)

/** Cashier Transactions & Summary screen (MIFOSAC-346). */
@Serializable
data object CashierSummaryRoute

/** Registers the report list, run-report, and cashier summary screens in the nav graph. */
@FeatureDestination
fun NavGraphBuilder.reportDestinations(navController: NavController) {
    composableWithPushTransitions<ReportListRoute> {
        val openCashier = if (isAllowed(AppFeature.TELLER, UserAction.READ)) {
            { navController.navigateToCashierSummary() }
        } else {
            null
        }
        ReportListScreen(
            onNavigateBack = { navController.popBackStack() },
            onOpenReport = { navController.navigate(ReportRunRoute(it)) },
            onOpenCashierSummary = openCashier,
        )
    }
    composableWithPushTransitions<ReportRunRoute> {
        ReportRunScreen(onNavigateBack = { navController.popBackStack() })
    }
    composableWithPushTransitions<CashierSummaryRoute> {
        CashierSummaryScreen(onNavigateBack = { navController.popBackStack() })
    }
}

/** Opens the report list. */
fun NavController.navigateToReports() = navigate(ReportListRoute)

/** Opens one report's parameter form and result (Home's Your reports). */
fun NavController.navigateToReport(reportName: String) = navigate(ReportRunRoute(reportName))

/** Opens the officer's cashier transactions and summary screen. */
fun NavController.navigateToCashierSummary() = navigate(CashierSummaryRoute)
