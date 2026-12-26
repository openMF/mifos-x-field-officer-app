/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.teller.api

import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Path
import de.jensklingenberg.ktorfit.http.Query
import kpt.core.base.network.annotation.ApiBinding
import kpt.core.model.teller.CashierTransactionPage
import kpt.core.model.teller.CashierTransactionsWithSummary
import kpt.core.model.teller.Teller
import kpt.core.model.teller.TellerCashiersResponse

/** Fineract Teller & Cashier API (`GET /v1/tellers/...`, MIFOSAC-346). */
@ApiBinding("mifos")
interface TellerApi {
    /** Lists tellers visible to the signed-in user. */
    @GET("tellers")
    suspend fun getTellers(): List<Teller>

    /** Lists cashiers assigned to [tellerId]. */
    @GET("tellers/{tellerId}/cashiers")
    suspend fun getCashiers(
        @Path("tellerId") tellerId: Long,
    ): TellerCashiersResponse

    /** Retrieves cashier cash-in, cash-out, net balance summary and transactions. */
    @GET("tellers/{tellerId}/cashiers/{cashierId}/summaryandtransactions")
    suspend fun getCashierSummaryAndTransactions(
        @Path("tellerId") tellerId: Long,
        @Path("cashierId") cashierId: Long,
        @Query("currencyCode") currencyCode: String? = null,
        @Query("offset") offset: Int? = null,
        @Query("limit") limit: Int? = null,
        @Query("orderBy") orderBy: String? = null,
        @Query("sortOrder") sortOrder: String? = null,
    ): CashierTransactionsWithSummary

    /** Retrieves transactions for a cashier. */
    @GET("tellers/{tellerId}/cashiers/{cashierId}/transactions")
    suspend fun getCashierTransactions(
        @Path("tellerId") tellerId: Long,
        @Path("cashierId") cashierId: Long,
        @Query("currencyCode") currencyCode: String? = null,
        @Query("offset") offset: Int? = null,
        @Query("limit") limit: Int? = null,
        @Query("orderBy") orderBy: String? = null,
        @Query("sortOrder") sortOrder: String? = null,
    ): CashierTransactionPage
}
