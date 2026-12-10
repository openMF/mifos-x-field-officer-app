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

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/**
 * One currency's share of a loan book. Amounts are never added across currencies, so a book in two currencies is two
 * of these.
 *
 * @property currencyCode the ISO 4217 code, or empty when the server named only the symbol
 * @property currencySymbol the symbol the server shows (both MXN and USD show `$`)
 * @property outstanding the principal still outstanding
 * @property overdue the principal overdue (only the missed installments, not the loans' whole balances)
 * @property activeLoans the active loans in this currency
 * @property clients the clients with an active loan in this currency
 * @property atRisk30 the WHOLE outstanding principal of loans with an installment more than [PAR_DAYS] days late; null
 *   when it cannot be worked out (the Active Loans - Summary report has no days-late threshold)
 */
@Serializable
data class PortfolioBook(
    val currencyCode: String,
    val currencySymbol: String,
    val outstanding: Double,
    val overdue: Double,
    val activeLoans: Int,
    val clients: Int,
    val atRisk30: Double? = null,
) {
    /**
     * PAR30, 0–100: [atRisk30] over [outstanding] — the microfinance standard, which counts a late loan's whole
     * balance, not just the missed installment. Null when [atRisk30] is unknown or nothing is outstanding.
     */
    val par30Percent: Double?
        get() {
            val risk = atRisk30 ?: return null
            return if (outstanding > 0.0) (risk / outstanding * PERCENT).coerceIn(0.0, PERCENT) else null
        }

    private companion object {
        const val PERCENT = 100.0
    }
}

/** The Fineract report a portfolio is read from; a user needs READ_ followed by this name to run it. */
const val PORTFOLIO_REPORT = "Active Loans - Summary"

/** Days an installment must be late before its loan counts in PAR30. */
const val PAR_DAYS = 30

/**
 * Whether [this] loan is in PAR30 on [today]: its oldest unpaid installment is more than [PAR_DAYS] days late.
 */
fun DashboardLoan.isAtRisk30(today: LocalDate): Boolean {
    val since = overdueSinceDate?.takeIf { it.size >= DATE_PARTS }
        ?.let { (y, m, d) -> runCatching { LocalDate(y, m, d) }.getOrNull() }
    return since != null && today.toEpochDays() - since.toEpochDays() > PAR_DAYS
}

private const val DATE_PARTS = 3

/**
 * The book of [this] active loans, one [PortfolioBook] per currency, largest outstanding first. PAR30 is worked out
 * against [today] (the business date); with no date it is left unknown.
 */
fun List<DashboardLoan>.portfolioBooks(today: LocalDate?): List<PortfolioBook> =
    groupBy { it.currencyCode }
        .map { (code, loans) ->
            PortfolioBook(
                currencyCode = code,
                currencySymbol = loans.first().currencySymbol,
                outstanding = loans.sumOf { it.principalOutstanding },
                overdue = loans.sumOf { it.principalOverdue },
                activeLoans = loans.size,
                clients = loans.mapNotNull { it.clientId }.toSet().size,
                atRisk30 = today?.let { day -> loans.filter { it.isAtRisk30(day) }.sumOf { it.principalOutstanding } },
            )
        }
        .sortedByDescending { it.outstanding }

/**
 * [this] report's books with PAR30 filled in from [loans] (the same scope's active loans), matched by currency code.
 * The report gives the totals; only the loans know how late each one is.
 */
fun List<PortfolioBook>.withPar30(loans: List<DashboardLoan>, today: LocalDate?): List<PortfolioBook> {
    if (today == null) return this
    val atRisk = loans.filter { it.isAtRisk30(today) }
        .groupBy { it.currencyCode }
        .mapValues { (_, g) -> g.sumOf { it.principalOutstanding } }
    val known = loans.map { it.currencyCode }.toSet()
    return map { book ->
        if (book.currencyCode in known) book.copy(atRisk30 = atRisk[book.currencyCode] ?: 0.0) else book
    }
}
