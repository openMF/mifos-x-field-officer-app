/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.dashboard

import kotlinx.coroutines.CoroutineScope
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.model.dashboard.DashboardClient
import kpt.core.model.dashboard.DashboardLoan
import kpt.core.model.dashboard.DashboardSavings
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.dashboard.DueTodayLoan
import kpt.core.model.dashboard.PortfolioBook

/** Home dashboard reads — each its own stream, so one failing card never blanks the rest. */
interface DashboardRepository {

    /** The signed-in user's own record: first name and the staff link that scopes the book. */
    fun userStream(userId: Long, scope: CoroutineScope): ScreenDataStream<DashboardUser>

    /** Fineract's business date as `yyyy-MM-dd` — the "today" every card means. */
    fun businessDateStream(scope: CoroutineScope): ScreenDataStream<String>

    /** Loans in one status (100 submitted, 200 approved, 300 active), unfiltered by officer. */
    fun loansStream(status: Int, scope: CoroutineScope): ScreenDataStream<List<DashboardLoan>>

    /** How many clients of [officeId] are in [status] (`pending`, `active`). */
    fun clientCountStream(officeId: Long, status: String, scope: CoroutineScope): ScreenDataStream<Int>

    /** The office's clients in [status] (`pending`) — the list behind [clientCountStream]. */
    fun clientsStream(officeId: Long, status: String, scope: CoroutineScope): ScreenDataStream<List<DashboardClient>>

    /** The officer's savings accounts. */
    fun savingsStream(scope: CoroutineScope): ScreenDataStream<List<DashboardSavings>>

    /** Installments of [loanIds] due on [date] (`yyyy-MM-dd`) — Today's collections without the collection sheet. */
    fun dueTodayStream(date: String, loanIds: List<Long>, scope: CoroutineScope): ScreenDataStream<List<DueTodayLoan>>

    /**
     * The active clients in the officer's book ([staffId]; the office's when null) with no client identifier, from
     * the records downloaded to the device — offline, never from the server.
     */
    fun missingKycStream(officeId: Long, staffId: Long?, scope: CoroutineScope): ScreenDataStream<List<DashboardClient>>

    /**
     * A loan book from the Active Loans - Summary report (needs READ_ followed by that report's name): the officer's
     * ([staffId]) or, when null, the whole of [officeId]'s — one [PortfolioBook] per currency in [currencies] (one
     * report run each; empty runs it once and names currencies by symbol only).
     */
    fun portfolioStream(
        officeId: Long,
        staffId: Long?,
        currencies: List<String>,
        scope: CoroutineScope,
    ): ScreenDataStream<List<PortfolioBook>>

    /** Fineract loan status codes the dashboard filters on. */
    companion object {
        /** Submitted, waiting for approval. */
        const val STATUS_SUBMITTED = 100

        /** Approved, waiting for disbursal. */
        const val STATUS_APPROVED = 200

        /** Active. */
        const val STATUS_ACTIVE = 300
    }
}
