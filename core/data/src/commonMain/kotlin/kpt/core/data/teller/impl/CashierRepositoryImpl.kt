/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.teller.impl

import kotlinx.coroutines.CoroutineScope
import kpt.core.base.data.annotation.FromStore
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.base.store.screen.FetchPolicy
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.asScreenStream
import kpt.core.data.teller.CashierRepository
import kpt.core.model.teller.CashierAssignmentResult
import kpt.core.model.teller.CashierTransaction
import kpt.core.model.teller.CashierTransactionsWithSummary
import kpt.core.store.config.AppCacheKeys
import kpt.core.store.config.AppStoreIds
import kpt.core.store.config.AppStoreRegistry
import kpt.core.store.teller.CashierSummaryKey
import org.mobilenativefoundation.store.store5.Store

@RepositoryBinding(binds = CashierRepository::class)
internal class CashierRepositoryImpl(
    @FromStore(AppStoreIds.CashierAssignment)
    private val assignmentStore: Store<Long, CashierAssignmentResult>,
    @FromStore(AppStoreIds.CashierSummaryAndTransactions)
    private val summaryStore: Store<CashierSummaryKey, CashierTransactionsWithSummary>,
    @FromStore(AppStoreIds.CashierTransactions)
    private val transactionsStore: Store<CashierSummaryKey, List<CashierTransaction>>,
) : CashierRepository {

    override fun cashierAssignmentStream(
        staffId: Long,
        scope: CoroutineScope,
    ): ScreenDataStream<CashierAssignmentResult> = assignmentStore.asScreenStream(
        key = staffId,
        cacheKey = AppCacheKeys.CashierAssignment.forStaff(staffId),
        scope = scope,
        fetchPolicy = FetchPolicy.NETWORK_WITH_CACHE,
        ttl = AppStoreRegistry.Ttl.CASHIER_ASSIGNMENT,
    )

    override fun summaryAndTransactionsStream(
        tellerId: Long,
        cashierId: Long,
        currencyCode: String?,
        scope: CoroutineScope,
    ): ScreenDataStream<CashierTransactionsWithSummary> {
        val key = CashierSummaryKey(tellerId = tellerId, cashierId = cashierId, currencyCode = currencyCode)
        return summaryStore.asScreenStream(
            key = key,
            cacheKey = AppCacheKeys.CashierSummaryAndTransactions.forCashier(key.toCacheSegment()),
            scope = scope,
            fetchPolicy = FetchPolicy.NETWORK_WITH_CACHE,
            ttl = AppStoreRegistry.Ttl.CASHIER_SUMMARY_AND_TRANSACTIONS,
        )
    }

    override fun transactionsStream(
        tellerId: Long,
        cashierId: Long,
        currencyCode: String?,
        scope: CoroutineScope,
    ): ScreenDataStream<List<CashierTransaction>> {
        val key = CashierSummaryKey(tellerId = tellerId, cashierId = cashierId, currencyCode = currencyCode)
        return transactionsStore.asScreenStream(
            key = key,
            cacheKey = AppCacheKeys.CashierTransactions.forCashier(key.toCacheSegment()),
            scope = scope,
            fetchPolicy = FetchPolicy.NETWORK_WITH_CACHE,
            ttl = AppStoreRegistry.Ttl.CASHIER_TRANSACTIONS,
        )
    }
}
