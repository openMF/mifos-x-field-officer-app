/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.standinginstruction.dto

import kotlinx.serialization.Serializable
import kpt.core.model.shared.EnumOptionData

/**
 * Fields used by the standing instruction list and editor.
 *
 * @property id Identifier used to update or delete the instruction.
 * @property status Lifecycle state, including soft deletion.
 * @property amount Unformatted transfer amount.
 * @property validFrom Start date in year, month, day order.
 * @property fromClient Client funding the transfer.
 * @property fromAccount Account debited by the instruction.
 * @property toClient Beneficiary of the transfer.
 * @property toAccount Account credited by the instruction.
 */
@Serializable
data class StandingInstructionDto(
    val id: Long,
    val status: EnumOptionData? = null,
    val amount: Double? = null,
    val validFrom: List<Int>? = null,
    val fromClient: ClientDto? = null,
    val fromAccount: StandingInstructionAccountDto? = null,
    val toClient: ClientDto? = null,
    val toAccount: StandingInstructionAccountDto? = null,
)

/**
 * A client participating in the transfer.
 *
 * @property id Client identifier.
 * @property displayName Name shown in the client or beneficiary column.
 */
@Serializable
data class ClientDto(
    val id: Long? = null,
    val displayName: String? = null,
)

/**
 * Account reference embedded in a standing instruction.
 *
 * @property id Internal account identifier.
 * @property accountNo Display number, including any leading zeroes.
 * @property productName Name of the account product.
 */
@Serializable
data class StandingInstructionAccountDto(
    val id: Long? = null,
    val accountNo: String? = null,
    val productName: String? = null,
)
