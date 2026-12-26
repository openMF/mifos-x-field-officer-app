/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.teller

import kotlinx.coroutines.CoroutineScope
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.model.teller.CashierAssignmentResult
import kpt.core.model.teller.CashierTransaction
import kpt.core.model.teller.CashierTransactionsWithSummary

/**
 * Offline-first read access to a loan officer's cashier assignment, summary, and transactions
 * (MIFOSAC-346).
 */
interface CashierRepository {
    /** Resolves the teller/cashier assignment linked to [staffId], or null inside the result when none exists. */
    fun cashierAssignmentStream(
        staffId: Long,
        scope: CoroutineScope,
    ): ScreenDataStream<CashierAssignmentResult>

    /** Streams cash-in, cash-out, net balance summary and transactions for a cashier. */
    fun summaryAndTransactionsStream(
        tellerId: Long,
        cashierId: Long,
        currencyCode: String? = null,
        scope: CoroutineScope,
    ): ScreenDataStream<CashierTransactionsWithSummary>

    /** Streams transactions for a cashier. */
    fun transactionsStream(
        tellerId: Long,
        cashierId: Long,
        currencyCode: String? = null,
        scope: CoroutineScope,
    ): ScreenDataStream<List<CashierTransaction>>
}
