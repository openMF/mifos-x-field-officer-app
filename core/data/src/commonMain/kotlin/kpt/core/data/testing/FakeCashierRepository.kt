/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kpt.core.base.store.screen.ExperimentalScreenDataStreamTestingApi::class)

package kpt.core.data.testing

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.screenDataStreamForTesting
import kpt.core.data.teller.CashierRepository
import kpt.core.model.teller.CashierAssignmentResult
import kpt.core.model.teller.CashierTransaction
import kpt.core.model.teller.CashierTransactionsWithSummary

/** In-memory [CashierRepository] for ViewModel tests. */
@ExperimentalDataTestingApi
class FakeCashierRepository(
    assignment: ScreenState<CashierAssignmentResult> = ScreenState.Content(CashierAssignmentResult()),
    summary: ScreenState<CashierTransactionsWithSummary> = ScreenState.Content(CashierTransactionsWithSummary()),
    transactions: ScreenState<List<CashierTransaction>> = ScreenState.Content(emptyList()),
) : CashierRepository {

    /** Mutable state backing [cashierAssignmentStream]. */
    val assignmentState = MutableStateFlow(assignment)

    /** Mutable state backing [summaryAndTransactionsStream]. */
    val summaryState = MutableStateFlow(summary)

    /** Mutable state backing [transactionsStream]. */
    val transactionsState = MutableStateFlow(transactions)

    override fun cashierAssignmentStream(
        staffId: Long,
        scope: CoroutineScope,
    ): ScreenDataStream<CashierAssignmentResult> = screenDataStreamForTesting(assignmentState)

    override fun summaryAndTransactionsStream(
        tellerId: Long,
        cashierId: Long,
        currencyCode: String?,
        scope: CoroutineScope,
    ): ScreenDataStream<CashierTransactionsWithSummary> = screenDataStreamForTesting(summaryState)

    override fun transactionsStream(
        tellerId: Long,
        cashierId: Long,
        currencyCode: String?,
        scope: CoroutineScope,
    ): ScreenDataStream<List<CashierTransaction>> = screenDataStreamForTesting(transactionsState)
}
