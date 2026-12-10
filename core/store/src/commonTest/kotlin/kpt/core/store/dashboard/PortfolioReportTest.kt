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

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kpt.core.model.dashboard.DashboardLoan
import kpt.core.model.dashboard.PortfolioBook
import kpt.core.model.dashboard.portfolioBooks
import kpt.core.model.dashboard.withPar30
import kpt.core.model.objects.runreport.FullParameterListResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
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
        // The report has no days-late threshold, so it alone never claims a PAR30.
        assertNull(book.par30Percent)
    }

    @Test
    fun aReportWithoutTheAmountColumnsGivesNoBookRatherThanZeros() {
        val other = """{"columnHeaders":[{"columnName":"Office/Branch"}],"data":[{"row":["CENTRAL"]}]}"""

        assertTrue(json.decodeFromString<FullParameterListResponse>(other).portfolioBooks("MXN").isEmpty())
    }

    private fun loan(id: Long, code: String, out: Double, client: Long, lateSince: List<Int>? = null) = DashboardLoan(
        id = id, accountNo = "$id", clientName = "", loanOfficerId = null, submittedByUsername = null,
        inArrears = lateSince != null, principalOutstanding = out,
        principalOverdue = if (lateSince != null) 100.0 else 0.0, totalOutstanding = out, totalOverdue = 0.0,
        currencyCode = code, currencySymbol = "$", clientId = client,
        overdueSinceDate = lateSince,
    )

    private val today = LocalDate(2026, 3, 5)

    @Test
    fun par30CountsTheWholeBalanceOfLoansMoreThanThirtyDaysLateNeverAddingCurrencies() {
        // 44 days late: its whole 1,000 counts. 13 days late: not in PAR30. Exactly 30 days: not yet.
        val books = listOf(
            loan(1, "MXN", 1000.0, 7, lateSince = listOf(2026, 1, 20)),
            loan(2, "MXN", 1000.0, 7, lateSince = listOf(2026, 2, 20)),
            loan(3, "MXN", 2000.0, 8),
            loan(4, "USD", 300.0, 9, lateSince = listOf(2026, 2, 3)),
        ).portfolioBooks(today)

        assertEquals(listOf("MXN", "USD"), books.map { it.currencyCode })
        assertEquals(1000.0, books[0].atRisk30!!, 0.001)
        assertEquals(25.0, books[0].par30Percent!!, 0.001) // 1,000 of 4,000 — not the 100 overdue
        assertEquals(2, books[0].clients)
        assertEquals(3, books[0].activeLoans)
        assertEquals(0.0, books[1].par30Percent!!, 0.001)
    }

    @Test
    fun withoutABusinessDatePar30IsUnknownNotZero() {
        val late = loan(1, "MXN", 1000.0, 7, lateSince = listOf(2025, 1, 1))
        assertNull(listOf(late).portfolioBooks(null)[0].par30Percent)
    }

    @Test
    fun theReportsBooksTakePar30FromTheLoansOfTheSameCurrency() {
        val report = listOf(
            PortfolioBook("MXN", "$", 4000.0, 300.0, activeLoans = 3, clients = 2),
            PortfolioBook("KES", "KSh", 500.0, 0.0, activeLoans = 1, clients = 1),
        )
        val loans = listOf(loan(1, "MXN", 1000.0, 7, lateSince = listOf(2026, 1, 20)))
        val books = report.withPar30(loans, today)
        assertEquals(25.0, books[0].par30Percent!!, 0.001)
        assertNull(books[1].par30Percent) // no KES loan on the device: unknown, not 0%
    }
}
