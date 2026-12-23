/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kpt.core.base.store.mutation.MutationResult
import kpt.core.data.collectionsheet.CollectionSheetCommandRepository
import kpt.core.model.collectionsheet.CollectionRunDraft
import kpt.core.model.collectionsheet.CollectionRunResult
import kpt.core.model.collectionsheet.CollectionSheetPayload
import kpt.core.model.collectionsheet.IndividualCollectionSheetPayload
import kpt.core.model.collectionsheet.ProductiveCollectionSheetPayload
import kpt.core.model.collectionsheet.RequestCollectionSheetPayload
import kpt.core.model.collectionsheet.RunRepayment
import kpt.core.model.shared.GenericResponse

/** Records each individual-sheet save — what was sent, for which request — and answers [result]. */
@ExperimentalDataTestingApi
class FakeCollectionSheetCommandRepository(
    private val result: () -> MutationResult<GenericResponse> = {
        MutationResult.Applied(
            GenericResponse(),
            synced = true,
        )
    },
) : CollectionSheetCommandRepository {

    /**
     * One recorded save.
     *
     * @property request the sheet the save was for
     * @property payload what was sent
     */
    data class Save(val request: RequestCollectionSheetPayload, val payload: IndividualCollectionSheetPayload?)

    /** The saves, in order. */
    val saved = mutableListOf<Save>()

    override suspend fun saveIndividualCollectionSheet(
        request: RequestCollectionSheetPayload,
        payload: IndividualCollectionSheetPayload?,
    ): MutationResult<GenericResponse> {
        saved += Save(
            request.copy(),
            payload?.copy(bulkRepaymentTransactions = ArrayList(payload.bulkRepaymentTransactions)),
        )
        return result()
    }

    override suspend fun submitProductiveSheet(centerId: Int, payload: ProductiveCollectionSheetPayload?) = result()

    override suspend fun submitCollectionSheet(groupId: Int, payload: CollectionSheetPayload?) = result()

    /** The runs sent through [submitRun], in order. */
    val runs = mutableListOf<CollectionRunDraft>()

    /** What [submitRun] does next: return a result, or throw (an Offline or Rejected run). */
    var runOutcome: (CollectionRunDraft) -> CollectionRunResult = { CollectionRunResult(posted = it.repayments.size) }

    override suspend fun submitRun(draft: CollectionRunDraft): CollectionRunResult {
        runs += draft
        return runOutcome(draft)
    }

    /** What [visitsOn] answers, per date. */
    val visits = MutableStateFlow<Map<String, List<RunRepayment>>>(emptyMap())

    override fun visitsOn(date: String): Flow<List<RunRepayment>> = visits.map { it[date].orEmpty() }
}
