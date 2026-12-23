/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.standinginstruction

import kotlinx.coroutines.CoroutineScope
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.model.standinginstruction.StandingInstruction
import kpt.core.model.standinginstruction.StandingInstructionAccountType

/** Reads standing instructions for clients, loans and savings accounts. */
interface StandingInstructionRepository {
    /**
     * Observes the first page of instructions originating from [clientId] within [scope].
     * Supply [accountId] and [accountType] together to restrict the list to one account.
     */
    fun instructionsStream(
        clientId: Long,
        accountId: Long? = null,
        accountType: StandingInstructionAccountType? = null,
        scope: CoroutineScope,
    ): ScreenDataStream<List<StandingInstruction>>
}
