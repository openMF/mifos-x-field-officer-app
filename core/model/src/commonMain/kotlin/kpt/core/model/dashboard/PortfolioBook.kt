/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.dashboard

import kotlinx.serialization.Serializable

/**
 * One currency's share of a loan book. Amounts are never added across currencies, so a book in two currencies is two
 * of these.
 *
 * @property currencyCode the ISO 4217 code, or empty when the server named only the symbol
 * @property currencySymbol the symbol the server shows (both MXN and USD show `$`)
 * @property outstanding the principal still outstanding
 * @property overdue the principal overdue
 * @property activeLoans the active loans in this currency
 * @property clients the clients with an active loan in this currency
 */
@Serializable
data class PortfolioBook(
    val currencyCode: String,
    val currencySymbol: String,
    val outstanding: Double,
    val overdue: Double,
    val activeLoans: Int,
    val clients: Int,
) {
    /** Portfolio at risk: overdue over outstanding principal, 0–100; null with nothing outstanding. */
    val atRiskPercent: Double?
        get() = if (outstanding > 0.0) (overdue / outstanding * PERCENT).coerceIn(0.0, PERCENT) else null

    private companion object {
        const val PERCENT = 100.0
    }
}

/** The Fineract report a portfolio is read from; a user needs READ_ followed by this name to run it. */
const val PORTFOLIO_REPORT = "Active Loans - Summary"

/** The book of [this] active loans, one [PortfolioBook] per currency, largest outstanding first. */
fun List<DashboardLoan>.portfolioBooks(): List<PortfolioBook> =
    groupBy { it.currencyCode }
        .map { (code, loans) ->
            PortfolioBook(
                currencyCode = code,
                currencySymbol = loans.first().currencySymbol,
                outstanding = loans.sumOf { it.principalOutstanding },
                overdue = loans.sumOf { it.principalOverdue },
                activeLoans = loans.size,
                clients = loans.mapNotNull { it.clientId }.toSet().size,
            )
        }
        .sortedByDescending { it.outstanding }
