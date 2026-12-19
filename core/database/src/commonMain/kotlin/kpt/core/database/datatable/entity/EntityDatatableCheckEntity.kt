/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.datatable.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlinx.serialization.Serializable
import kpt.core.base.database.annotation.DbEntity

/** Room row for one entity-datatable check, cached so a loan can be started offline. */
@Serializable
@DbEntity
@Entity(tableName = "EntityDatatableCheck")
data class EntityDatatableCheckEntity(
    /** The local row id; auto-assigned, since the server does not echo a stable one here. */
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    /** The application table the check is for, e.g. `m_loan`. */
    val entity: String? = null,
    /** The registered datatable the check requires. */
    val datatableName: String? = null,
    /** The product the check is scoped to; null or `<= 0` means every product. */
    val productId: Int? = null,
)
