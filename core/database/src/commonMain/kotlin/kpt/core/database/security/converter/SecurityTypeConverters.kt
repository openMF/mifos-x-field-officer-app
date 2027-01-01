/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.security.converter

import androidx.room3.ColumnTypeConverter
import kpt.core.base.database.annotation.DbConverters
import kpt.core.model.security.DocumentType

/**
 * Room 3 [ColumnTypeConverter]s for the security tables (F9). [DocumentType] persists as its enum
 * `name` (TEXT). Registered on `kpt.core.database.AppDatabase` via `@ColumnTypeConverters`.
 */
@DbConverters
class SecurityTypeConverters {
    /** Stores a [DocumentType] as its enum name. */
    @ColumnTypeConverter
    fun fromDocumentType(value: DocumentType): String = value.name

    /** Reads a [DocumentType] back. Throws on an unknown name — a rename needs a migration. */
    @ColumnTypeConverter
    fun toDocumentType(value: String): DocumentType = DocumentType.valueOf(value)
}
