/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.mapping

import kpt.core.model.standinginstruction.StandingInstruction
import kpt.core.model.standinginstruction.StandingInstructionAccount
import kpt.core.model.standinginstruction.StandingInstructionClient
import kpt.core.network.mifos.standinginstruction.dto.ClientDto
import kpt.core.network.mifos.standinginstruction.dto.StandingInstructionAccountDto
import kpt.core.network.mifos.standinginstruction.dto.StandingInstructionDto

internal fun StandingInstructionDto.toDomain(): StandingInstruction =
    StandingInstruction(
        id = id,
        amount = amount,
        validFrom = validFrom,
        fromClient = fromClient?.toDomain(),
        toClient = toClient?.toDomain(),
        fromAccount = fromAccount?.toDomain(),
        toAccount = toAccount?.toDomain(),
    )

private fun ClientDto.toDomain(): StandingInstructionClient =
    StandingInstructionClient(
        id = id,
        displayName = displayName,
    )

private fun StandingInstructionAccountDto.toDomain(): StandingInstructionAccount =
    StandingInstructionAccount(
        id = id,
        accountNo = accountNo,
        productName = productName,
    )
