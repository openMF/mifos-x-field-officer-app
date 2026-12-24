/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.standinginstruction

import kotlinx.serialization.Serializable

/** A scheduled transfer between accounts. */
@Serializable
data class StandingInstruction(
    /** Instruction identifier used for edits and deletions. */
    val id: Long,
    /** Transfer amount before currency formatting. */
    val amount: Double? = null,
    /** Start date in year, month, day order. */
    val validFrom: List<Int>? = null,
    /** Client funding the transfer. */
    val fromClient: StandingInstructionClient? = null,
    /** Client receiving the transfer. */
    val toClient: StandingInstructionClient? = null,
    /** Account debited on each transfer. */
    val fromAccount: StandingInstructionAccount? = null,
    /** Account credited on each transfer. */
    val toAccount: StandingInstructionAccount? = null,
)
