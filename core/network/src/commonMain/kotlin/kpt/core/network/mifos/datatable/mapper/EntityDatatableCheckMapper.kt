/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.datatable.mapper

import kpt.core.model.datatable.EntityDatatableCheck
import kpt.core.network.mifos.datatable.dto.EntityDatatableCheckData

/** Maps one `entityDatatableChecks` page item to its [EntityDatatableCheck] model. */
fun EntityDatatableCheckData.toDomain(): EntityDatatableCheck = EntityDatatableCheck(
    entity = entity,
    datatableName = datatableName,
    productId = productId,
)
