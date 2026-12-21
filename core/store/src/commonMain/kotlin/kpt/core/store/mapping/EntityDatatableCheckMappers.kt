/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.mapping

import kpt.core.model.datatable.EntityDatatableCheck
import kpt.core.database.datatable.entity.EntityDatatableCheckEntity as EntityDatatableCheckRow

/** Maps the stored row to its [EntityDatatableCheck] model. */
fun EntityDatatableCheckRow.toModel(): EntityDatatableCheck = EntityDatatableCheck(
    entity = entity,
    datatableName = datatableName,
    productId = productId,
)

/** Maps the model to its stored [EntityDatatableCheckRow]. */
fun EntityDatatableCheck.toEntity(): EntityDatatableCheckRow = EntityDatatableCheckRow(
    entity = entity,
    datatableName = datatableName,
    productId = productId,
)
