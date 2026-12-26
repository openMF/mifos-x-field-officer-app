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
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.model.teller.CashierAssignment
import kpt.core.model.teller.CashierAssignmentResult
import kpt.core.model.teller.CashierTransaction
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
        CashierAssignmentResult(assignment = matched)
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
        tellerApi.getCashierSummaryAndTransactions(
            tellerId = key.tellerId,
            cashierId = key.cashierId,
            currencyCode = key.currencyCode,
        )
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
        tellerApi.getCashierTransactions(
            tellerId = key.tellerId,
            cashierId = key.cashierId,
            currencyCode = key.currencyCode,
        ).transactions
    },
)
