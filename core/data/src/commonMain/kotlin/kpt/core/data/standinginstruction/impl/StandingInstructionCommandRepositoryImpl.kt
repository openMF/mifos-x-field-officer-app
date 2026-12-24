/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.standinginstruction.impl

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kpt.core.base.data.annotation.FromStore
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.base.store.mutation.CommandSpec
import kpt.core.base.store.mutation.MutationGateway
import kpt.core.base.store.mutation.MutationPolicy
import kpt.core.base.store.mutation.MutationResult
import kpt.core.data.standinginstruction.StandingInstructionCommandRepository
import kpt.core.data.standinginstruction.StandingInstructionRefresh
import kpt.core.model.standinginstruction.StandingInstruction
import kpt.core.model.standinginstruction.StandingInstructionAccountType
import kpt.core.model.standinginstruction.StandingInstructionUpdate
import kpt.core.network.mifos.standinginstruction.api.StandingInstructionApi
import kpt.core.network.mifos.standinginstruction.dto.UpdateStandingInstructionDto
import kpt.core.store.config.AppStoreIds
import kpt.core.store.standinginstruction.StandingInstructionKey
import org.mobilenativefoundation.store.core5.ExperimentalStoreApi
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.impl.extensions.fresh

@RepositoryBinding(binds = StandingInstructionCommandRepository::class)
internal class StandingInstructionCommandRepositoryImpl(
    private val api: StandingInstructionApi,
    private val gateway: MutationGateway,
    @FromStore(AppStoreIds.StandingInstructions)
    private val store: Store<StandingInstructionKey, List<StandingInstruction>>,
) : StandingInstructionCommandRepository {

    override suspend fun updateStandingInstruction(
        clientId: Long,
        accountId: Long?,
        accountType: StandingInstructionAccountType?,
        standingInstructionId: Long,
        payload: StandingInstructionUpdate,
    ): MutationResult<StandingInstructionRefresh> = online(
        key = StandingInstructionKey(clientId, accountId, accountType),
        payload = payload.toDto(),
        endpoint = { api.updateStandingInstruction(standingInstructionId, it) },
    )

    override suspend fun deleteStandingInstruction(
        clientId: Long,
        accountId: Long?,
        accountType: StandingInstructionAccountType?,
        standingInstructionId: Long,
    ): MutationResult<StandingInstructionRefresh> = online(
        key = StandingInstructionKey(clientId, accountId, accountType),
        payload = standingInstructionId,
        endpoint = { api.deleteStandingInstruction(it) },
    )

    private suspend fun <P : Any> online(
        key: StandingInstructionKey,
        payload: P,
        endpoint: suspend (P) -> Unit,
    ): MutationResult<StandingInstructionRefresh> = gateway.command(
        CommandSpec(
            payload = payload,
            endpoint = {
                endpoint(it)
                ingest(key)
            },
        ),
        policy = MutationPolicy.OnlineRequired,
    ).also { result ->
        // The shared gateway wraps endpoint cancellation in Failed.
        if (result is MutationResult.Failed) {
            (result.cause as? CancellationException)?.let { throw it }
        }
    }

    // The write already succeeded. A failed read must never prompt a second write.
    @OptIn(ExperimentalStoreApi::class)
    private suspend fun ingest(key: StandingInstructionKey): StandingInstructionRefresh {
        return try {
            store.fresh(key)
            StandingInstructionRefresh.UPDATED
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Logger.w(tag = "StandingInstructionCommandRepository", throwable = e) {
                "Standing instruction saved, but the list could not be refreshed"
            }
            StandingInstructionRefresh.STALE
        }
    }
}

private fun StandingInstructionUpdate.toDto(): UpdateStandingInstructionDto {
    return UpdateStandingInstructionDto(
        amount = this.amount,
        validFrom = this.validFrom,
        locale = this.locale,
        dateFormat = this.dateFormat,
    )
}
