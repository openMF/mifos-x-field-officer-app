/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.teller

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.database.cache.entity.ApiResponseCacheEntity
import kpt.core.model.teller.CashierTransaction
import kpt.core.model.teller.CashierTransactionPage
import kpt.core.model.teller.CashierTransactionsWithSummary
import kpt.core.model.teller.CashierTxnType
import kpt.core.model.teller.Teller
import kpt.core.model.teller.TellerCashiersResponse
import kpt.core.network.mifos.teller.api.TellerApi
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class TellerStoreTest {

    @Test
    fun resolvesBlankCurrencyFromTransactionsAndReloadsSummaryWithCurrency() = runTest {
        val usdTxn = CashierTransaction(
            id = 10L,
            txnType = CashierTxnType(CashierTxnType.INWARD_CASH_ID, "Cash In"),
            txnAmount = 250.0,
            txnDate = "2026-12-26",
            currencyCode = "USD",
        )
        val requestedCurrencies = mutableListOf<String?>()
        val fakeApi = object : TellerApi {
            override suspend fun getTellers(): List<Teller> = emptyList()
            override suspend fun getCashiers(tellerId: Long): TellerCashiersResponse = TellerCashiersResponse()

            override suspend fun getCashierSummaryAndTransactions(
                tellerId: Long,
                cashierId: Long,
                currencyCode: String?,
                offset: Int?,
                limit: Int?,
                orderBy: String?,
                sortOrder: String?,
            ): CashierTransactionsWithSummary {
                requestedCurrencies += currencyCode
                return if (currencyCode.isNullOrBlank()) {
                    CashierTransactionsWithSummary()
                } else {
                    CashierTransactionsWithSummary(
                        sumInwardCash = 250.0,
                        netCash = 250.0,
                        cashierTransactions = listOf(usdTxn),
                    )
                }
            }

            override suspend fun getCashierTransactions(
                tellerId: Long,
                cashierId: Long,
                currencyCode: String?,
                offset: Int?,
                limit: Int?,
                orderBy: String?,
                sortOrder: String?,
            ): CashierTransactionPage = CashierTransactionPage(
                transactions = if ((offset ?: 0) == 0) listOf(usdTxn) else emptyList(),
                totalFilteredRecords = 1,
            )
        }

        val store = provideCashierSummaryAndTransactionsStore(fakeApi, InMemoryApiResponseCacheDao())
        val loaded = store.stream(
            StoreReadRequest.fresh(CashierSummaryKey(tellerId = 1L, cashierId = 2L, currencyCode = null)),
        ).filterIsInstance<StoreReadResponse.Data<CashierTransactionsWithSummary>>()
            .first()
            .value

        assertEquals(listOf<String?>(null, "USD"), requestedCurrencies)
        assertEquals(250.0, loaded.netCash)
        assertEquals(listOf(usdTxn), loaded.cashierTransactions)
    }

    @Test
    fun keepsDistinctSourceTransactionsSharingIdAcrossPagesWhileDeduplicatingRepeats() = runTest {
        val firstPageItems = (1..200).map { idx ->
            CashierTransaction(
                id = idx.toLong(),
                entityType = "savings",
                entityId = idx.toLong(),
                txnType = CashierTxnType(CashierTxnType.INWARD_CASH_ID, "Cash In"),
                txnAmount = 10.0,
                txnDate = "2026-12-26",
                currencyCode = "USD",
            )
        }
        val duplicateFromSavings = firstPageItems.first()
        val distinctLoanSharingId = CashierTransaction(
            id = 1L,
            entityType = "loans",
            entityId = 999L,
            txnType = CashierTxnType(CashierTxnType.INWARD_CASH_ID, "Cash In"),
            txnAmount = 10.0,
            txnDate = "2026-12-26",
            currencyCode = "USD",
        )
        val requestedOffsets = mutableListOf<Int?>()
        val fakeApi = object : TellerApi {
            override suspend fun getTellers(): List<Teller> = emptyList()
            override suspend fun getCashiers(tellerId: Long): TellerCashiersResponse = TellerCashiersResponse()

            override suspend fun getCashierSummaryAndTransactions(
                tellerId: Long,
                cashierId: Long,
                currencyCode: String?,
                offset: Int?,
                limit: Int?,
                orderBy: String?,
                sortOrder: String?,
            ): CashierTransactionsWithSummary = CashierTransactionsWithSummary(
                sumInwardCash = 2050.0,
                netCash = 2050.0,
                cashierTransactions = firstPageItems,
            )

            override suspend fun getCashierTransactions(
                tellerId: Long,
                cashierId: Long,
                currencyCode: String?,
                offset: Int?,
                limit: Int?,
                orderBy: String?,
                sortOrder: String?,
            ): CashierTransactionPage {
                requestedOffsets += offset
                val rows = when (offset) {
                    200 -> listOf(duplicateFromSavings, distinctLoanSharingId)
                    else -> emptyList()
                }
                return CashierTransactionPage(
                    transactions = rows,
                    totalFilteredRecords = 202,
                )
            }
        }

        val store = provideCashierSummaryAndTransactionsStore(fakeApi, InMemoryApiResponseCacheDao())
        val loaded = store.stream(
            StoreReadRequest.fresh(CashierSummaryKey(tellerId = 1L, cashierId = 2L, currencyCode = "USD")),
        ).filterIsInstance<StoreReadResponse.Data<CashierTransactionsWithSummary>>()
            .first()
            .value

        assertEquals(listOf<Int?>(200), requestedOffsets)
        assertFalse(loaded.isTransactionHistoryPartial)
        assertEquals(201, loaded.cashierTransactions.size)
        assertEquals(distinctLoanSharingId, loaded.cashierTransactions.last())
    }
}

private class InMemoryApiResponseCacheDao : ApiResponseCacheDao {
    private val entries = MutableStateFlow<Map<String, ApiResponseCacheEntity>>(emptyMap())

    override fun observe(cacheKey: String): Flow<ApiResponseCacheEntity?> =
        entries.map { it[cacheKey] }

    override fun observeByPrefix(prefix: String): Flow<List<ApiResponseCacheEntity>> =
        entries.map { map -> map.values.filter { it.cacheKey.startsWith(prefix) } }

    override suspend fun save(cacheKey: String, payload: String, fetchedAtMs: Long) {
        entries.value = entries.value + (cacheKey to ApiResponseCacheEntity(cacheKey, payload, fetchedAtMs))
    }

    override suspend fun delete(cacheKey: String) {
        entries.value = entries.value - cacheKey
    }

    override suspend fun deleteByPrefix(prefix: String) {
        entries.value = entries.value.filterKeys { !it.startsWith(prefix) }
    }

    override suspend fun deleteAll() {
        entries.value = emptyMap()
    }
}
