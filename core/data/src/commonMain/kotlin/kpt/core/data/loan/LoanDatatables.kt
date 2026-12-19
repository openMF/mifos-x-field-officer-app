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

import kpt.core.data.datatable.toForm
import kpt.core.model.datatable.DatatableForm
import kpt.core.model.loan.LoanTemplate

/** The forms for the datatables this template's product requires at loan creation, in server order. */
fun LoanTemplate.requiredDatatables(): List<DatatableForm> = dataTables.mapNotNull { it.toForm(LOAN_FOREIGN_KEY) }

/** The column a loan datatable links to its loan through, filled by the server. */
private const val LOAN_FOREIGN_KEY = "loan_id"
