/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.standinginstruction.ui

import kpt.core.common.utils.CurrencyFormatter
import kpt.core.model.standinginstruction.StandingInstruction

/** One table row. The editor uses [rawAmount] and [rawValidFrom] to avoid parsing display text. */
internal data class StandingInstructionUi(
    val id: Int,
    val client: String,
    val fromAccount: String,
    val beneficiary: String,
    val toAccount: String,
    val amount: String,
    val validity: String,
    val rawAmount: Double?,
    val rawValidFrom: String?,
)

internal fun StandingInstruction.toUi(currencyCode: String?): StandingInstructionUi =
    StandingInstructionUi(
        id = id,
        client = fromClient?.displayName ?: PLACEHOLDER,
        fromAccount = fromAccount?.accountNo ?: PLACEHOLDER,
        beneficiary = toClient?.displayName ?: PLACEHOLDER,
        toAccount = toAccount?.accountNo ?: PLACEHOLDER,
        amount = amount?.let { value ->
            if (currencyCode.isNullOrBlank()) {
                value.toString()
            } else {
                CurrencyFormatter.format(value, currencyCode, maximumFractionDigits = 2)
            }
        } ?: PLACEHOLDER,
        validity = validFrom ?: PLACEHOLDER,
        rawAmount = amount,
        rawValidFrom = validFrom,
    )

private const val PLACEHOLDER = "--"
