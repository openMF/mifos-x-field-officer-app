/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.loan.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kpt.core.model.shared.CurrencyDto

/**
 * Wire shape of `GET loans/{loanId}/transactions/reage-preview`.
 *
 * Fineract's re-age preview endpoint serializes period dates as `"yyyy-MM-dd"` ISO strings
 * instead of `[year, month, day]` arrays; [LoanReAgePreviewPeriodDto] captures them as
 * [JsonElement] so both shapes decode into domain [kpt.core.model.objects.account.loan.Period]
 * lists without failing deserialization.
 */
@Serializable
data class LoanReAgePreviewDto(
    /** The currency the amounts are in. */
    val currency: CurrencyDto? = null,
    /** The loan term, in days. */
    val loanTermInDays: Int? = null,
    /** The installments in the previewed schedule. */
    val periods: List<LoanReAgePreviewPeriodDto>? = null,
    /** The total fees charged. */
    val totalFeeChargesCharged: Double? = null,
    /** The total interest charged. */
    val totalInterestCharged: Double? = null,
    /** The total amount outstanding. */
    val totalOutstanding: Double? = null,
    /** The total paid in advance. */
    val totalPaidInAdvance: Double? = null,
    /** The total paid late. */
    val totalPaidLate: Double? = null,
    /** The total penalties charged. */
    val totalPenaltyChargesCharged: Double? = null,
    /** The total principal disbursed. */
    val totalPrincipalDisbursed: Double? = null,
    /** The total principal expected. */
    val totalPrincipalExpected: Double? = null,
    /** The total principal paid. */
    val totalPrincipalPaid: Double? = null,
    /** The total repaid. */
    val totalRepayment: Double? = null,
    /** The total repayment expected. */
    val totalRepaymentExpected: Double? = null,
    /** The total waived. */
    val totalWaived: Double? = null,
    /** The total written off. */
    val totalWrittenOff: Double? = null,
)

/** Wire shape of one period inside [LoanReAgePreviewDto]. */
@Serializable
data class LoanReAgePreviewPeriodDto(
    /** True when the installment is fully paid. */
    val complete: Boolean? = null,
    /** The number of days in the installment. */
    val daysInPeriod: Int? = null,
    /** The due date (`"yyyy-MM-dd"` or `[year, month, day]`). */
    val dueDate: JsonElement? = null,
    /** The fees due for the installment. */
    val feeChargesDue: Double? = null,
    /** The fees still outstanding. */
    val feeChargesOutstanding: Double? = null,
    /** The fees already paid. */
    val feeChargesPaid: Double? = null,
    /** The fees waived. */
    val feeChargesWaived: Double? = null,
    /** The fees written off. */
    val feeChargesWrittenOff: Double? = null,
    /** The start date (`"yyyy-MM-dd"` or `[year, month, day]`). */
    val fromDate: JsonElement? = null,
    /** The interest due. */
    val interestDue: Double? = null,
    /** The interest originally due for the installment. */
    val interestOriginalDue: Double? = null,
    /** The interest still outstanding. */
    val interestOutstanding: Double? = null,
    /** The interest already paid. */
    val interestPaid: Double? = null,
    /** The interest waived. */
    val interestWaived: Double? = null,
    /** The interest written off. */
    val interestWrittenOff: Double? = null,
    /** The date obligations were met (`"yyyy-MM-dd"` or `[year, month, day]`). */
    val obligationsMetOnDate: JsonElement? = null,
    /** The penalties due for the installment. */
    val penaltyChargesDue: Double? = null,
    /** The penalties still outstanding. */
    val penaltyChargesOutstanding: Double? = null,
    /** The penalties already paid. */
    val penaltyChargesPaid: Double? = null,
    /** The penalties waived. */
    val penaltyChargesWaived: Double? = null,
    /** The penalties written off. */
    val penaltyChargesWrittenOff: Double? = null,
    /** The installment number. */
    val period: Int? = null,
    /** The principal due. */
    val principalDue: Double? = null,
    /** The principal balance outstanding after the installment. */
    val principalLoanBalanceOutstanding: Double? = null,
    /** The principal originally due for the installment. */
    val principalOriginalDue: Double? = null,
    /** The principal still outstanding. */
    val principalOutstanding: Double? = null,
    /** The principal already paid. */
    val principalPaid: Double? = null,
    /** The principal written off. */
    val principalWrittenOff: Double? = null,
    /** The actual cost of the loan for the installment. */
    val totalActualCostOfLoanForPeriod: Double? = null,
    /** The total due for the installment. */
    val totalDueForPeriod: Double? = null,
    /** The total originally due for the installment. */
    val totalOriginalDueForPeriod: Double? = null,
    /** The total outstanding for the installment. */
    val totalOutstandingForPeriod: Double? = null,
    /** The total amount overdue. */
    val totalOverdue: Double? = null,
    /** The total paid for the installment. */
    val totalPaidForPeriod: Double? = null,
    /** The amount paid in advance for the installment. */
    val totalPaidInAdvanceForPeriod: Double? = null,
    /** The amount paid late for the installment. */
    val totalPaidLateForPeriod: Double? = null,
    /** The amount waived for the installment. */
    val totalWaivedForPeriod: Double? = null,
    /** The amount written off for the installment. */
    val totalWrittenOffForPeriod: Double? = null,
)
