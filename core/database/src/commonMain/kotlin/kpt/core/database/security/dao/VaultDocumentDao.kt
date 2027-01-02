/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.security.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import kpt.core.base.database.annotation.DbDao
import kpt.core.database.security.entity.VaultDocumentEntity

/** Room DAO for the document vault (F9). */
@DbDao
@Dao
interface VaultDocumentDao {
    /** All documents, newest first. */
    @Query("SELECT * FROM money_vault_documents ORDER BY addedAtMs DESC")
    fun observeAll(): Flow<List<VaultDocumentEntity>>

    /** One document by id, reactive; null when absent. */
    @Query("SELECT * FROM money_vault_documents WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<VaultDocumentEntity?>

    /** All documents, one-shot (the wipe action enumerates ids to clear through the write store). */
    @Query("SELECT * FROM money_vault_documents")
    suspend fun getAll(): List<VaultDocumentEntity>

    /** Insert or replace a document. */
    @Upsert
    suspend fun upsert(document: VaultDocumentEntity)

    /** Delete a document by id. */
    @Query("DELETE FROM money_vault_documents WHERE id = :id")
    suspend fun deleteById(id: String)

    /** Wipe all documents (the data-wipe action + logout). */
    @Query("DELETE FROM money_vault_documents")
    suspend fun clear()
}
