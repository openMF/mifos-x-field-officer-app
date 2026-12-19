/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.datatable.dto

import kotlinx.serialization.Serializable

/**
 * Fineract's paged `GET /entityDatatableChecks` response. Only the fields the product filter needs
 * are modelled; the rest (`status`, `order`, `systemDefined`, …) are ignored by the JSON reader.
 */
@Serializable
data class GetEntityDatatableChecksResponse(
    /** How many checks the server holds in total. */
    val totalFilteredRecords: Int = 0,
    /** The page of checks returned. */
    val pageItems: List<EntityDatatableCheckData> = emptyList(),
)

/** One row of [GetEntityDatatableChecksResponse.pageItems]. */
@Serializable
data class EntityDatatableCheckData(
    /** The application table the check is for, e.g. `m_loan`. */
    val entity: String? = null,
    /** The registered datatable the check requires. */
    val datatableName: String? = null,
    /** The product the check is scoped to; null or `<= 0` means every product. */
    val productId: Int? = null,
)
