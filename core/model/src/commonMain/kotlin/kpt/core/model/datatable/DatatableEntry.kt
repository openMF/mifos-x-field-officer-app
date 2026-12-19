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

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

/** One datatable row sent inside a create request's `datatables` array. */
@Serializable
data class DatatableEntry(
    /** The datatable's registered name, e.g. `DATOS_CONTACTO`. */
    val registeredTableName: String,
    /** The row's values by column name, plus the `locale` and `dateFormat` they are parsed with. */
    val data: Map<String, JsonPrimitive>,
)
