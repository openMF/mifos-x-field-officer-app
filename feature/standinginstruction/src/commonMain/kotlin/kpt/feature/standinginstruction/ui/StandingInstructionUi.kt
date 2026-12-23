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

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kpt.core.common.utils.CurrencyFormatter
import kpt.core.common.utils.DateHelper
import kpt.core.model.standinginstruction.StandingInstruction
import kotlin.time.Instant

/** One table row. The editor uses [rawAmount] and [rawValidFrom] to avoid parsing display text. */
internal data class StandingInstructionUi(
    val id: Long,
    val client: String,
    val fromAccount: String,
    val beneficiary: String,
    val toAccount: String,
    val amount: String,
    val validity: String,
    val rawAmount: Double?,
    val rawValidFrom: String?,
)

internal fun StandingInstruction.toUi(currencyCode: String?, decimalPlaces: Int): StandingInstructionUi {
    val parts = validFrom?.takeIf { it.size == DATE_PARTS && it[1] in 1..12 }
    val start = DateHelper.getDateAsLongFromList(parts)
    return StandingInstructionUi(
        id = id,
        client = fromClient?.displayName ?: PLACEHOLDER,
        fromAccount = fromAccount?.accountNo ?: PLACEHOLDER,
        beneficiary = toClient?.displayName ?: PLACEHOLDER,
        toAccount = toAccount?.accountNo ?: PLACEHOLDER,
        amount = amount?.let { value ->
            if (currencyCode.isNullOrBlank()) {
                value.toPlainAmount()
            } else {
                CurrencyFormatter.format(value, currencyCode, maximumFractionDigits = decimalPlaces)
            }
        } ?: PLACEHOLDER,
        validity = if (parts != null && start != null) DateHelper.getDateAsString(parts) else PLACEHOLDER,
        rawAmount = amount,
        rawValidFrom = start?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date.toString() },
    )
}

/** Expand exponential notation without rounding the editable amount or adding currency symbols. */
internal fun Double.toPlainAmount(): String {
    val text = toString()
    val exponent = text.indexOf('E', ignoreCase = true)
    if (exponent < 0) return text.removeSuffix(".0")

    val sign = if (this < 0) "-" else ""
    val mantissa = text.substring(0, exponent).removePrefix("-").removeSuffix(".0")
    val digits = mantissa.replace(".", "")
    val point = mantissa.substringBefore('.').length + text.substring(exponent + 1).toInt()
    return sign + when {
        point <= 0 -> "0." + "0".repeat(-point) + digits
        point >= digits.length -> digits.padEnd(point, '0')
        else -> digits.take(point) + "." + digits.drop(point)
    }
}

private const val DATE_PARTS = 3
private const val PLACEHOLDER = "--"
