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

import kotlinx.coroutines.CompletableDeferred
import kpt.core.base.store.mutation.MutationResult
import kpt.core.data.standinginstruction.StandingInstructionCommandRepository
import kpt.core.data.standinginstruction.StandingInstructionRefresh
import kpt.core.model.standinginstruction.StandingInstructionAccountType
import kpt.core.model.standinginstruction.StandingInstructionUpdate

/** Records writes and returns a scripted outcome for screen tests. */
@ExperimentalDataTestingApi
class FakeStandingInstructionCommandRepository(
    private val gate: CompletableDeferred<Unit>? = null,
    private val result: () -> MutationResult<StandingInstructionRefresh> = {
        MutationResult.Applied(StandingInstructionRefresh.UPDATED, synced = true)
    },
) : StandingInstructionCommandRepository {
    /** One request and the list it refreshes. */
    data class Write(
        /** Client whose instructions are requested. */
        val clientId: Long,
        /** Source account identifier, omitted for a client-wide list. */
        val accountId: Long?,
        /** Portfolio type of the source account. */
        val accountType: StandingInstructionAccountType?,
        /** Identifier of the instruction being changed. */
        val standingInstructionId: Long,
        /** Changes for an update, or null for a deletion. */
        val payload: StandingInstructionUpdate? = null,
    )

    /** Updates in submission order. */
    val updated: MutableList<Write> = mutableListOf()

    /** Deletions in submission order. */
    val deleted: MutableList<Write> = mutableListOf()

    override suspend fun updateStandingInstruction(
        clientId: Long,
        accountId: Long?,
        accountType: StandingInstructionAccountType?,
        standingInstructionId: Long,
        payload: StandingInstructionUpdate,
    ): MutationResult<StandingInstructionRefresh> = record(
        updated,
        Write(clientId, accountId, accountType, standingInstructionId, payload),
    )

    override suspend fun deleteStandingInstruction(
        clientId: Long,
        accountId: Long?,
        accountType: StandingInstructionAccountType?,
        standingInstructionId: Long,
    ): MutationResult<StandingInstructionRefresh> = record(
        deleted,
        Write(clientId, accountId, accountType, standingInstructionId),
    )

    private suspend fun record(into: MutableList<Write>, write: Write): MutationResult<StandingInstructionRefresh> {
        into += write
        gate?.await()
        return result()
    }
}
