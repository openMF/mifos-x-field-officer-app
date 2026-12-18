/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.objects.account.loan.reage

/**
 * Query parameters for previewing a re-aged loan repayment schedule via
 * `GET loans/{loanId}/transactions/reage-preview`.
 */
data class LoanReAgePreviewRequest(
    /** Number of installments for the re-aged schedule (must be >= 1). */
    val numberOfInstallments: Int,
    /** Frequency interval count (must be >= 1). */
    val frequencyNumber: Int,
    /** Frequency unit (`DAYS`, `WEEKS`, `MONTHS`, `YEARS`). */
    val frequencyType: String,
    /** Start date formatted with [dateFormat]. */
    val startDate: String,
    /** Pattern Fineract parses [startDate] with (e.g. `dd MMMM yyyy`). */
    val dateFormat: String,
    /** Locale Fineract uses to parse [startDate] (e.g. `en`). */
    val locale: String,
    /** Optional interest-handling strategy id (defaults on Fineract when omitted). */
    val reAgeInterestHandling: String? = null,
)
