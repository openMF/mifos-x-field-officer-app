/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.security.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kpt.core.base.database.annotation.DbEntity
import kpt.core.model.security.DocumentType

/**
 * Persistent row for a vault document's METADATA (F9). The demo keeps metadata only; a fork wires the
 * secure-storage seam to keep the bytes. `type` uses the
 * [kpt.core.database.security.converter.SecurityTypeConverters]. Mirrors
 * [kpt.core.model.security.VaultDocument].
 */
@DbEntity
@Entity(tableName = "money_vault_documents")
data class VaultDocumentEntity(
    /** Client-generated id. Primary key. */
    @PrimaryKey
    val id: String,
    /** Display title. */
    val title: String,
    /** The document kind. */
    val type: DocumentType,
    /** Size of the stored bytes. */
    val sizeBytes: Long,
    /** When it was added (epoch ms). */
    val addedAtMs: Long,
    /** Optional free-text note, or null. */
    val note: String?,
)
