/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.loan

import kpt.core.common.utils.Constants
import kpt.core.data.datatable.toForm
import kpt.core.model.datatable.DataTable
import kpt.core.model.datatable.DatatableForm
import kpt.core.model.datatable.EntityDatatableCheck
import kpt.core.model.loan.LoanTemplate

/** The forms for the datatables this template's product requires at loan creation, in server order. */
fun LoanTemplate.requiredDatatables(): List<DatatableForm> = dataTables.mapNotNull { it.toForm(LOAN_FOREIGN_KEY) }

/**
 * Keep only the `m_loan` datatables that apply to [productId], by the tenant's entity-datatable
 * [checks] — the mobile twin of the web-app's `filterDatatablesByProduct`.
 *
 * A datatable that some check scopes to a product (`productId > 0`) is kept only when a check scopes
 * it to THIS product; a datatable no check scopes to a product is always kept. With no `m_loan`
 * checks at all — including none readable offline — every datatable is kept: the server, not the
 * client, is the authority, and dropping one would hide a field the loan needs.
 */
fun List<DataTable>.forProduct(checks: List<EntityDatatableCheck>, productId: Int): List<DataTable> {
    val loanChecks = checks.filter { it.entity == Constants.DATA_TABLE_NAME_LOANS }
    if (loanChecks.isEmpty()) return this
    val productScoped = loanChecks.filter { (it.productId ?: 0) > 0 }.mapNotNull { it.datatableName }.toSet()
    val allowedForProduct = loanChecks.filter { it.productId == productId }.mapNotNull { it.datatableName }.toSet()
    return filter { it.registeredTableName !in productScoped || it.registeredTableName in allowedForProduct }
}

/** The column a loan datatable links to its loan through, filled by the server. */
private const val LOAN_FOREIGN_KEY = "loan_id"
