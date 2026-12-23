/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.dashboard

import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.model.dashboard.PORTFOLIO_REPORT
import kpt.core.model.dashboard.PortfolioBook
import kpt.core.model.objects.runreport.FullParameterListResponse
import kpt.core.network.mifos.report.api.RunReportsApi
import kpt.core.store.cache.cachedRead
import kpt.core.store.config.AppCacheKeys
import org.mobilenativefoundation.store.store5.Store

/**
 * Key of a portfolio read: whose book, and in which currencies.
 *
 * @property officeId the office whose book is read
 * @property staffId the loan officer whose book is read; null for the whole office
 * @property currencies ISO codes to run the report for, one run each — the report names a currency only by its
 *   symbol, and MXN and USD both print `$`. Empty runs it once for every currency, symbols only.
 */
data class PortfolioKey(val officeId: Long, val staffId: Long?, val currencies: List<String>)

private const val ALL = "-1"

/** Store reading a loan book from [PORTFOLIO_REPORT], one [PortfolioBook] per currency. */
@StoreProvider(id = "dashboardPortfolio", ttl = "15m")
@CacheKey(fn = "forKey", key = "dashboardPortfolio:{key}", params = ["key:String"])
fun provideDashboardPortfolioStore(
    runReportsApi: RunReportsApi,
    cache: ApiResponseCacheDao,
): Store<PortfolioKey, List<PortfolioBook>> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.DashboardPortfolio.forKey(key.cacheId()) },
    fetch = { key ->
        key.currencies.ifEmpty { listOf(ALL) }.flatMap { code ->
            runReportsApi.getRunReportWithQuery(PORTFOLIO_REPORT, key.query(code))
                .portfolioBooks(code.takeUnless { it == ALL }.orEmpty())
        }
    },
)

/** The cache id of [this] key — also the repository's. */
fun PortfolioKey.cacheId(): String = "$officeId:${staffId ?: ALL}:${currencies.sorted().joinToString(",")}"

private fun PortfolioKey.query(currency: String): Map<String, String> = mapOf(
    "genericResultSet" to "true",
    "R_officeId" to "$officeId",
    "R_loanOfficerId" to (staffId?.toString() ?: ALL),
    "R_currencyId" to currency,
    "R_fundId" to ALL,
    "R_loanProductId" to ALL,
    "R_loanPurposeId" to ALL,
    "R_parType" to "1",
)

/**
 * The report's rows as books, one per currency symbol: rows of child offices in the same currency are added up.
 * Columns are matched by name with their padding spaces collapsed ("No. Active          Loans").
 */
internal fun FullParameterListResponse.portfolioBooks(currencyCode: String): List<PortfolioBook> {
    val names = columnHeaders.map { it.columnName.trim().split(Regex("\\s+")).joinToString(" ").lowercase() }
    fun col(name: String) = names.indexOf(name)
    val symbol = col("currency")
    val clients = col("no. of clients")
    val loans = col("no. active loans")
    val outstanding = col("principal outstanding")
    val overdue = col("principal overdue")
    if (listOf(symbol, outstanding, overdue).any { it < 0 }) return emptyList()
    return data.map { it.row }
        .groupBy { it.getOrNull(symbol).orEmpty() }
        .map { (sym, rows) ->
            fun sum(i: Int) = rows.sumOf { r -> r.getOrNull(i)?.toDoubleOrNull() ?: 0.0 }
            PortfolioBook(
                currencyCode = currencyCode,
                currencySymbol = sym,
                outstanding = sum(outstanding),
                overdue = sum(overdue),
                activeLoans = if (loans >= 0) sum(loans).toInt() else 0,
                clients = if (clients >= 0) sum(clients).toInt() else 0,
            )
        }
        .filter { it.activeLoans > 0 || it.outstanding > 0.0 }
}
