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

import kotlinx.serialization.json.Json
import kpt.core.model.dashboard.DashboardLoan
import kpt.core.model.dashboard.portfolioBooks
import kpt.core.model.objects.runreport.FullParameterListResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PortfolioReportTest {

    private val json = Json { ignoreUnknownKeys = true }

    // The mifos-bank-1 response for R_currencyId=MXN, 2026-12-10, trimmed to the columns the card reads plus the
    // padded headers exactly as the server sends them; a second office row in the same currency is added.
    private val mxn = """
        {"columnHeaders":[
          {"columnName":"Office/Branch"},{"columnName":"currency"},{"columnName":"No. of Clients"},
          {"columnName":"No. Active                    Loans"},
          {"columnName":"No. of Loans in                    Arrears"},
          {"columnName":"Principal Outstanding"},{"columnName":"Principal Overdue"},
          {"columnName":"Portfolio at Risk %"}],
         "data":[
          {"row":["CENTRAL","$",31,53,53,1958790.06,1025509.94,"52.35"]},
          {"row":["NORTH","$",4,6,1,10000.0,0.0,"0.00"]}]}
    """.trimIndent()

    @Test
    fun padsInTheHeadersAreIgnoredAndOfficesInOneCurrencyAddUp() {
        val books = json.decodeFromString<FullParameterListResponse>(mxn).portfolioBooks("MXN")

        assertEquals(1, books.size)
        val book = books.single()
        assertEquals("MXN", book.currencyCode)
        assertEquals("$", book.currencySymbol)
        assertEquals(1968790.06, book.outstanding, 0.001)
        assertEquals(1025509.94, book.overdue, 0.001)
        assertEquals(59, book.activeLoans)
        assertEquals(35, book.clients)
        assertEquals(52.09, book.atRiskPercent!!, 0.01)
    }

    @Test
    fun aReportWithoutTheAmountColumnsGivesNoBookRatherThanZeros() {
        val other = """{"columnHeaders":[{"columnName":"Office/Branch"}],"data":[{"row":["CENTRAL"]}]}"""

        assertTrue(json.decodeFromString<FullParameterListResponse>(other).portfolioBooks("MXN").isEmpty())
    }

    @Test
    fun downloadedLoansMakeOneBookPerCurrencyNeverAddedTogether() {
        fun loan(id: Long, code: String, out: Double, due: Double, client: Long) = DashboardLoan(
            id = id, accountNo = "$id", clientName = "", loanOfficerId = null, submittedByUsername = null,
            inArrears = due > 0, principalOutstanding = out, principalOverdue = due, totalOutstanding = out,
            totalOverdue = due, currencyCode = code, currencySymbol = "$", clientId = client,
        )
        val books = listOf(
            loan(1, "MXN", 1000.0, 500.0, 7),
            loan(2, "MXN", 1000.0, 0.0, 7),
            loan(3, "USD", 300.0, 300.0, 8),
        ).portfolioBooks()

        assertEquals(listOf("MXN", "USD"), books.map { it.currencyCode })
        assertEquals(25.0, books[0].atRiskPercent!!, 0.001)
        assertEquals(1, books[0].clients)
        assertEquals(2, books[0].activeLoans)
        assertEquals(100.0, books[1].atRiskPercent!!, 0.001)
    }
}
