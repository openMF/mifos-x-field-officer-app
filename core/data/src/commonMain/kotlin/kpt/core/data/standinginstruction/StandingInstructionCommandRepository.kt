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

import kpt.core.base.store.mutation.MutationResult
import kpt.core.model.standinginstruction.StandingInstructionAccountType
import kpt.core.model.standinginstruction.StandingInstructionUpdate

/** Online edits and deletions for the selected standing instruction list. */
interface StandingInstructionCommandRepository {
    /** Updates the instruction and refreshes its list after server acceptance. */
    suspend fun updateStandingInstruction(
        clientId: Long,
        accountId: Long?,
        accountType: StandingInstructionAccountType?,
        standingInstructionId: Long,
        payload: StandingInstructionUpdate,
    ): MutationResult<StandingInstructionRefresh>

    /** Deletes the instruction and refreshes its list after server acceptance. */
    suspend fun deleteStandingInstruction(
        clientId: Long,
        accountId: Long?,
        accountType: StandingInstructionAccountType?,
        standingInstructionId: Long,
    ): MutationResult<StandingInstructionRefresh>
}

/** Whether the list reflects a change already accepted by the server. */
enum class StandingInstructionRefresh {
    /** The refreshed list is in the cache. */
    UPDATED,

    /** Retry the list read without resubmitting the change. */
    STALE,
}
