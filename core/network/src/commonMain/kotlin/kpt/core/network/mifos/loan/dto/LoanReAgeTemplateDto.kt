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
import kpt.core.model.shared.CurrencyDto

/** Server template for a loan re-age: defaults and allowed options. */
@Serializable
data class LoanReAgeTemplateDto(
    /** The currency the loan's amounts are in. */
    val currency: CurrencyDto? = null,
    /** Fineract's business date as `[year, month, day]`. */
    val date: List<Int> = emptyList(),
    /** Suggested start date calculated by Fineract as `[year, month, day]`. */
    val calculatedStartDate: List<Int> = emptyList(),
    /** Allowed frequency types (e.g. `DAYS`, `WEEKS`, `MONTHS`, `YEARS`). */
    val periodFrequencyOptions: List<String> = emptyList(),
    /** Available interest-handling modes for re-aging. */
    val reAgeInterestHandlingOptions: List<ReAgeInterestHandlingOptionDto> = emptyList(),
    /** Available re-age reason options. */
    val reAgeReasonOptions: List<ReAgeReasonOptionDto> = emptyList(),
)

/** One string-enum interest-handling option returned in the loan re-age template. */
@Serializable
data class ReAgeInterestHandlingOptionDto(
    /** Enum identifier sent to Fineract (e.g. `DEFAULT`). */
    val id: String,
    /** Fineract localization code. */
    val code: String? = null,
    /** Human-readable display label. */
    val value: String,
)

/** One re-age reason choice offered by the template. */
@Serializable
data class ReAgeReasonOptionDto(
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
