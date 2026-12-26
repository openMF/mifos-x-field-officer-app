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

import kotlinx.coroutines.CancellationException
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.error.ErrorCategory
import kpt.core.base.store.error.categorize
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.model.teller.CashierAssignment
import kpt.core.model.teller.CashierAssignmentResult
import kpt.core.model.teller.CashierTransaction
import kpt.core.model.teller.CashierTransactionPage
import kpt.core.model.teller.CashierTransactionsWithSummary
import kpt.core.network.mifos.teller.api.TellerApi
import kpt.core.store.cache.cachedRead
import kpt.core.store.config.AppCacheKeys
import org.mobilenativefoundation.store.store5.Store

/**
 * Resolves the teller + cashier linked to a staff member (`staffId` from sign-in).
 *
 * Scans visible tellers and their cashiers to locate the cashier record whose `staffId` matches;
 * returns `CashierAssignmentResult(assignment = null)` when the officer is not set up as a cashier.
 */
@StoreProvider(id = "cashierAssignment", ttl = "1h")
@CacheKey(fn = "forStaff", key = "cashierAssignment:{staffId}", params = ["staffId:Long"])
fun provideCashierAssignmentStore(
    tellerApi: TellerApi,
    cache: ApiResponseCacheDao,
): Store<Long, CashierAssignmentResult> = cachedRead(
    dao = cache,
    keyOf = { staffId -> AppCacheKeys.CashierAssignment.forStaff(staffId) },
    fetch = { staffId ->
        evictCacheOnForbidden(
            cache = cache,
            cacheKey = AppCacheKeys.CashierAssignment.forStaff(staffId),
        ) {
            fetchCashierAssignment(tellerApi = tellerApi, staffId = staffId)
        }
    },
)

/** Store reading cashier cash-in, cash-out, net balance summary and transactions. */
@StoreProvider(id = "cashierSummaryAndTransactions", ttl = "5m")
@CacheKey(fn = "forCashier", key = "cashierSummaryAndTransactions:{key}", params = ["key:String"])
fun provideCashierSummaryAndTransactionsStore(
    tellerApi: TellerApi,
    cache: ApiResponseCacheDao,
): Store<CashierSummaryKey, CashierTransactionsWithSummary> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.CashierSummaryAndTransactions.forCashier(key.toCacheSegment()) },
    fetch = { key ->
        evictCacheOnForbidden(
            cache = cache,
            cacheKey = AppCacheKeys.CashierSummaryAndTransactions.forCashier(key.toCacheSegment()),
        ) {
            fetchSummaryWithPages(tellerApi = tellerApi, key = key)
        }
    },
)

/** Store reading cashier transactions list. */
@StoreProvider(id = "cashierTransactions", ttl = "5m")
@CacheKey(fn = "forCashier", key = "cashierTransactions:{key}", params = ["key:String"])
fun provideCashierTransactionsStore(
    tellerApi: TellerApi,
    cache: ApiResponseCacheDao,
): Store<CashierSummaryKey, List<CashierTransaction>> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.CashierTransactions.forCashier(key.toCacheSegment()) },
    fetch = { key ->
        evictCacheOnForbidden(
            cache = cache,
            cacheKey = AppCacheKeys.CashierTransactions.forCashier(key.toCacheSegment()),
        ) {
            tellerApi.getCashierTransactions(
                tellerId = key.tellerId,
                cashierId = key.cashierId,
                currencyCode = key.currencyCode,
            ).transactions
        }
    },
)

private suspend inline fun <T> evictCacheOnForbidden(
    cache: ApiResponseCacheDao,
    cacheKey: String,
    block: () -> T,
): T = try {
    block()
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (error: Exception) {
    if (isPermissionRefusal(error)) {
        cache.delete(cacheKey)
    }
    throw error
}

private suspend fun fetchCashierAssignment(
    tellerApi: TellerApi,
    staffId: Long,
): CashierAssignmentResult {
    var firstError: Exception? = null
    val matched = tellerApi.getTellers().firstNotNullOfOrNull { teller ->
        val response = try {
            tellerApi.getCashiers(teller.id)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            if (firstError == null) firstError = error
            null
        }
        val cashier = response?.cashiers?.firstOrNull { it.staffId == staffId }
        cashier?.let {
            CashierAssignment(
                tellerId = response.tellerId ?: teller.id,
                tellerName = response.tellerName ?: teller.name,
                cashierId = it.id,
                cashierName = it.staffName,
                officeName = response.officeName ?: teller.officeName,
            )
        }
    }
    if (matched == null && firstError != null) {
        throw firstError
    }
    return CashierAssignmentResult(assignment = matched)
}

private suspend fun fetchSummaryWithPages(
    tellerApi: TellerApi,
    key: CashierSummaryKey,
): CashierTransactionsWithSummary {
    val (activeCurrency, initial) = resolveInitialSummary(tellerApi, key)
    if (initial.cashierTransactions.isEmpty()) {
        return initial
    }
    return fetchRemainingPages(tellerApi, key, activeCurrency, initial)
}

private suspend fun resolveInitialSummary(
    tellerApi: TellerApi,
    key: CashierSummaryKey,
): Pair<String?, CashierTransactionsWithSummary> {
    val requestedCurrency = key.currencyCode?.takeIf(String::isNotBlank)
    val initial = tellerApi.getCashierSummaryAndTransactions(
        tellerId = key.tellerId,
        cashierId = key.cashierId,
        currencyCode = requestedCurrency,
        offset = 0,
        limit = SUMMARY_PAGE_LIMIT,
        orderBy = ORDER_BY_ID,
        sortOrder = SORT_ORDER_ASC,
    )
    var resolved: Pair<String?, CashierTransactionsWithSummary> = requestedCurrency to initial
    if (requestedCurrency == null && initial.isEffectivelyEmpty()) {
        val probe = tellerApi.getCashierTransactions(
            tellerId = key.tellerId,
            cashierId = key.cashierId,
            currencyCode = null,
            offset = 0,
            limit = SUMMARY_PAGE_LIMIT,
            orderBy = ORDER_BY_ID,
            sortOrder = SORT_ORDER_ASC,
        )
        val discoveredCurrency = probe.transactions
            .firstNotNullOfOrNull { it.currencyCode?.takeIf(String::isNotBlank) }
        if (discoveredCurrency != null) {
            val reloaded = tellerApi.getCashierSummaryAndTransactions(
                tellerId = key.tellerId,
                cashierId = key.cashierId,
                currencyCode = discoveredCurrency,
                offset = 0,
                limit = SUMMARY_PAGE_LIMIT,
                orderBy = ORDER_BY_ID,
                sortOrder = SORT_ORDER_ASC,
            )
            resolved = discoveredCurrency to reloaded
        }
    }
    return resolved
}

private suspend fun fetchRemainingPages(
    tellerApi: TellerApi,
    key: CashierSummaryKey,
    currencyCode: String?,
    initial: CashierTransactionsWithSummary,
): CashierTransactionsWithSummary {
    val allTransactions = initial.cashierTransactions.toMutableList()
    val seenKeys = allTransactions.mapTo(HashSet()) { it.dedupKey() }
    var consumedRows = initial.cashierTransactions.size
    var pages = 1
    var partial = false
    var hasMore = true
    while (pages < MAX_SUMMARY_PAGES && hasMore) {
        val page = tellerApi.getCashierTransactions(
            tellerId = key.tellerId,
            cashierId = key.cashierId,
            currencyCode = currencyCode,
            offset = consumedRows,
            limit = SUMMARY_PAGE_LIMIT,
            orderBy = ORDER_BY_ID,
            sortOrder = SORT_ORDER_ASC,
        )
        val step = advancePagination(
            page = page,
            consumedRows = consumedRows,
            pages = pages,
            allTransactions = allTransactions,
            seenKeys = seenKeys,
        )
        consumedRows = step.consumedRows
        pages = step.pages
        hasMore = step.hasMore
        partial = step.partial
    }
    return initial.copy(
        cashierTransactions = allTransactions,
        isTransactionHistoryPartial = partial,
    )
}

private data class PageStep(
    val consumedRows: Int,
    val pages: Int,
    val hasMore: Boolean,
    val partial: Boolean,
)

private fun advancePagination(
    page: CashierTransactionPage,
    consumedRows: Int,
    pages: Int,
    allTransactions: MutableList<CashierTransaction>,
    seenKeys: MutableSet<String>,
): PageStep {
    val total = page.totalFilteredRecords
    if (page.transactions.isEmpty()) {
        val missingRows = total != null && allTransactions.size < total
        return PageStep(consumedRows, pages, hasMore = false, partial = missingRows)
    }
    val nextConsumed = consumedRows + page.transactions.size
    page.transactions.filterTo(allTransactions) { seenKeys.add(it.dedupKey()) }
    val nextPages = pages + 1
    val reachedEnd = if (total != null) nextConsumed >= total else page.transactions.size < SUMMARY_PAGE_LIMIT
    val missingRows = total != null && allTransactions.size < total
    val partial = (reachedEnd && missingRows) || (!reachedEnd && nextPages == MAX_SUMMARY_PAGES)
    return PageStep(nextConsumed, nextPages, hasMore = !reachedEnd, partial = partial)
}

private fun CashierTransaction.dedupKey(): String =
    "${entityType.orEmpty()}:${entityId ?: -1L}:${txnType?.id ?: -1}:$id:${txnDate.orEmpty()}"

private fun CashierTransactionsWithSummary.isEffectivelyEmpty(): Boolean =
    cashierTransactions.isEmpty() &&
        sumCashAllocation == 0.0 &&
        sumInwardCash == 0.0 &&
        sumOutwardCash == 0.0 &&
        sumCashSettlement == 0.0 &&
        netCash == 0.0

private fun isPermissionRefusal(error: Throwable): Boolean =
    categorize(error) == ErrorCategory.ClientError(HTTP_FORBIDDEN)

private const val HTTP_FORBIDDEN = 403
private const val SUMMARY_PAGE_LIMIT = 200
private const val MAX_SUMMARY_PAGES = 25
private const val ORDER_BY_ID = "id"
private const val SORT_ORDER_ASC = "ASC"
