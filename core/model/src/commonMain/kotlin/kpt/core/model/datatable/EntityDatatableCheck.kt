/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.datatable

/**
 * One Fineract entity-datatable check: a rule that an entity (e.g. `m_loan`) must have a datatable
 * filled in, optionally only for one product.
 *
 * These decide WHICH `m_loan` datatables a loan application for a chosen product must show. Fineract
 * leaves them out of `loans/template`, so they are fetched, cached and reconciled on their own, the
 * mobile twin of the web-app's `filterDatatablesByProduct`.
 *
 * @property entity the application table the check is for, e.g. `m_loan`
 * @property datatableName the registered datatable the check requires, matched against
 *   [DataTable.registeredTableName]
 * @property productId the product the check is scoped to; null or `<= 0` means every product
 */
data class EntityDatatableCheck(
    val entity: String?,
    val datatableName: String?,
    val productId: Int?,
)
