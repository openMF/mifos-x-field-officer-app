/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.loan

/** Addresses one `getLoanTransactionTemplate` read (see [provideGetLoanTransactionTemplateStore]). */
data class GetLoanTransactionTemplateKey(
    /** The loan's server id. */
    val loanId: Int,
    /** The Fineract command the template is for. */
    val command: String?,
)
