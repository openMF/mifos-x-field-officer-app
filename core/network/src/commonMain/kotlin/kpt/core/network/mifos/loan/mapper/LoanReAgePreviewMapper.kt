/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.loan.mapper

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kpt.core.model.objects.account.loan.Currency
import kpt.core.model.objects.account.loan.Period
import kpt.core.model.objects.account.loan.RepaymentSchedule
import kpt.core.network.mifos.loan.dto.LoanReAgePreviewDto
import kpt.core.network.mifos.loan.dto.LoanReAgePreviewPeriodDto

private const val DATE_PARTS_COUNT = 3

/** Wire → domain for the loan re-age schedule preview. */
fun LoanReAgePreviewDto.toDomain(): RepaymentSchedule = RepaymentSchedule(
    currency = currency?.let {
        Currency(
            code = it.code,
            name = it.name,
            decimalPlaces = it.decimalPlaces,
            inMultiplesOf = it.inMultiplesOf,
            displaySymbol = it.displaySymbol,
            nameCode = it.nameCode,
            displayLabel = it.displayLabel,
        )
    },
    loanTermInDays = loanTermInDays,
    periods = periods?.map { it.toDomain() },
    totalFeeChargesCharged = totalFeeChargesCharged,
    totalInterestCharged = totalInterestCharged,
    totalOutstanding = totalOutstanding,
    totalPaidInAdvance = totalPaidInAdvance,
    totalPaidLate = totalPaidLate,
    totalPenaltyChargesCharged = totalPenaltyChargesCharged,
    totalPrincipalDisbursed = totalPrincipalDisbursed,
    totalPrincipalExpected = totalPrincipalExpected,
    totalPrincipalPaid = totalPrincipalPaid,
    totalRepayment = totalRepayment,
    totalRepaymentExpected = totalRepaymentExpected,
    totalWaived = totalWaived,
    totalWrittenOff = totalWrittenOff,
)

private fun LoanReAgePreviewPeriodDto.toDomain(): Period = Period(
    complete = complete,
    daysInPeriod = daysInPeriod,
    dueDate = dueDate.toFineractDateParts(),
    feeChargesDue = feeChargesDue,
    feeChargesOutstanding = feeChargesOutstanding,
    feeChargesPaid = feeChargesPaid,
    feeChargesWaived = feeChargesWaived,
    feeChargesWrittenOff = feeChargesWrittenOff,
    fromDate = fromDate.toFineractDateParts(),
    interestDue = interestDue,
    interestOriginalDue = interestOriginalDue,
    interestOutstanding = interestOutstanding,
    interestPaid = interestPaid,
    interestWaived = interestWaived,
    interestWrittenOff = interestWrittenOff,
    obligationsMetOnDate = obligationsMetOnDate.toFineractDateParts(),
    penaltyChargesDue = penaltyChargesDue,
    penaltyChargesOutstanding = penaltyChargesOutstanding,
    penaltyChargesPaid = penaltyChargesPaid,
    penaltyChargesWaived = penaltyChargesWaived,
    penaltyChargesWrittenOff = penaltyChargesWrittenOff,
    period = period,
    principalDue = principalDue,
    principalLoanBalanceOutstanding = principalLoanBalanceOutstanding,
    principalOriginalDue = principalOriginalDue,
    principalOutstanding = principalOutstanding,
    principalPaid = principalPaid,
    principalWrittenOff = principalWrittenOff,
    totalActualCostOfLoanForPeriod = totalActualCostOfLoanForPeriod,
    totalDueForPeriod = totalDueForPeriod,
    totalOriginalDueForPeriod = totalOriginalDueForPeriod,
    totalOutstandingForPeriod = totalOutstandingForPeriod,
    totalOverdue = totalOverdue,
    totalPaidForPeriod = totalPaidForPeriod,
    totalPaidInAdvanceForPeriod = totalPaidInAdvanceForPeriod,
    totalPaidLateForPeriod = totalPaidLateForPeriod,
    totalWaivedForPeriod = totalWaivedForPeriod,
    totalWrittenOffForPeriod = totalWrittenOffForPeriod,
)

private fun JsonElement?.toFineractDateParts(): List<Int>? = when (this) {
    is JsonArray -> mapNotNull { it.jsonPrimitive.intOrNull }.takeIf { it.size >= DATE_PARTS_COUNT }
    is JsonPrimitive -> takeIf { it.isString }?.content
        ?.split('-')
        ?.mapNotNull { it.toIntOrNull() }
        ?.takeIf { it.size == DATE_PARTS_COUNT }
    else -> null
}
