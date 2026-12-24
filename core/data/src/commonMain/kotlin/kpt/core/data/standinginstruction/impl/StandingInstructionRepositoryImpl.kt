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

import kotlinx.coroutines.CoroutineScope
import kpt.core.base.data.annotation.FromStore
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.base.store.screen.FetchPolicy
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.asScreenStream
import kpt.core.data.standinginstruction.StandingInstructionRepository
import kpt.core.model.standinginstruction.StandingInstruction
import kpt.core.model.standinginstruction.StandingInstructionAccountType
import kpt.core.store.config.AppStoreIds
import kpt.core.store.config.AppStoreRegistry
import kpt.core.store.standinginstruction.StandingInstructionKey
import kpt.core.store.standinginstruction.cacheKey
import org.mobilenativefoundation.store.store5.Store

@RepositoryBinding(binds = StandingInstructionRepository::class)
internal class StandingInstructionRepositoryImpl(
    @FromStore(AppStoreIds.StandingInstructions)
    private val store: Store<StandingInstructionKey, List<StandingInstruction>>,
) : StandingInstructionRepository {
    override fun instructionsStream(
        clientId: Long,
        accountId: Long?,
        accountType: StandingInstructionAccountType?,
        scope: CoroutineScope,
    ): ScreenDataStream<List<StandingInstruction>> {
        val key = StandingInstructionKey(
            clientId = clientId,
            accountId = accountId,
            accountType = accountType,
        )

        // An empty list must replace the previous content when the last instruction is deleted.
        return store.asScreenStream(
            key = key,
            cacheKey = key.cacheKey(),
            scope = scope,
            fetchPolicy = FetchPolicy.NETWORK_WITH_CACHE,
            ttl = AppStoreRegistry.Ttl.STANDING_INSTRUCTIONS,
        )
    }
}
