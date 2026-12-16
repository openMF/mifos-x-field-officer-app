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
import kpt.core.model.objects.account.loan.Currency

/** Server template for a loan re-age: field defaults and allowed dropdown options. */
@Serializable
data class LoanReAgeTemplate(
    /** The currency the loan's amounts are in. */
    val currency: Currency? = null,
    /** Fineract's business date as `[year, month, day]`. */
    val date: List<Int> = emptyList(),
    /** Suggested start date calculated by Fineract as `[year, month, day]`. */
    val calculatedStartDate: List<Int> = emptyList(),
    /** Allowed frequency types (e.g. `DAYS`, `WEEKS`, `MONTHS`, `YEARS`). */
    val periodFrequencyOptions: List<String> = emptyList(),
    /** Available interest-handling modes for re-aging. */
    val reAgeInterestHandlingOptions: List<ReAgeInterestHandlingOption> = emptyList(),
    /** Available re-age reason options. */
    val reAgeReasonOptions: List<ReAgeReasonOption> = emptyList(),
)

/** One interest-handling option returned in the loan re-age template. */
@Serializable
data class ReAgeInterestHandlingOption(
    /** Enum identifier sent to Fineract (e.g. `DEFAULT`). */
    val id: String,
    /** Fineract localization code. */
    val code: String? = null,
    /** Human-readable display label. */
    val value: String,
)

/** One re-age reason choice offered by a template. */
@Serializable
data class ReAgeReasonOption(
    /** The server id of this code value. */
    val id: Int,
    /** The display name. */
    val name: String,
    /** A free-text description, when provided. */
    val description: String? = null,
    /** True when the code value is active. */
    val active: Boolean? = null,
    /** True when this option is marked mandatory. */
    val mandatory: Boolean? = null,
)
