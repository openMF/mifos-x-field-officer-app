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
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations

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

/** Snapshot of re-age transactions on a loan used to reconcile an unconfirmed submission. */
data class ReAgeTransactionBaseline(
    /** Number of re-age transactions observed on the loan. */
    val count: Int,
    /** Server transaction IDs for any re-age transactions already present. */
    val ids: Set<Int>,
)

/** Captures the re-age transactions currently recorded on this loan. */
fun LoanWithAssociations.reAgeTransactionBaseline(): ReAgeTransactionBaseline {
    val reAgeTxs = transactions.orEmpty().filter { it.type?.reAge == true }
    return ReAgeTransactionBaseline(
        count = reAgeTxs.size,
        ids = reAgeTxs.mapNotNull { it.id }.toSet(),
    )
}

/** True when this loan now contains a re-age transaction not present in [before]. */
fun LoanWithAssociations.hasNewReAgeTransactionSince(before: ReAgeTransactionBaseline): Boolean {
    val after = reAgeTransactionBaseline()
    return after.count > before.count || (after.ids - before.ids).isNotEmpty()
}
