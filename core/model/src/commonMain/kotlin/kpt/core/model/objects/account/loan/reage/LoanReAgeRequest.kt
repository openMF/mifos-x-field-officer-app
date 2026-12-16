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

import kotlinx.serialization.Serializable

/**
 * Request body for `POST loans/{loanId}/transactions?command=reAge`.
 */
@Serializable
data class LoanReAgeRequest(
    /** Number of installments for the re-aged schedule. */
    val numberOfInstallments: Int,
    /** Frequency interval count. */
    val frequencyNumber: Int,
    /** Frequency unit (`DAYS`, `WEEKS`, `MONTHS`, `YEARS`). */
    val frequencyType: String,
    /** Start date formatted with [dateFormat]. */
    val startDate: String,
    /** Pattern Fineract parses [startDate] with (e.g. `dd MMMM yyyy`). */
    val dateFormat: String,
    /** Locale Fineract uses to parse [startDate] and numbers (e.g. `en`). */
    val locale: String,
    /** Optional interest-handling strategy id. */
    val reAgeInterestHandling: String? = null,
    /** Optional re-age reason code value id. */
    val reasonCodeValueId: Int? = null,
    /** Optional external identifier (max 100 characters). */
    val externalId: String? = null,
    /** Optional note describing the re-age. */
    val note: String? = null,
    /** Optional transaction amount, omitted when the toggle is off. */
    val transactionAmount: Double? = null,
)
