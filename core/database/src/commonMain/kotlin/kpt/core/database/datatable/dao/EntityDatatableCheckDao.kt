/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.datatable.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow
import kpt.core.base.database.annotation.DbDao
import kpt.core.database.datatable.entity.EntityDatatableCheckEntity

/**
 * Offline cache of the tenant's entity-datatable checks — a single global list, so a loan can be
 * started with the right datatables for its product out of signal.
 */
@DbDao
@Dao
interface EntityDatatableCheckDao {

    /** Observes every cached check. */
    @Query("SELECT * FROM EntityDatatableCheck")
    fun observeAll(): Flow<List<EntityDatatableCheckEntity>>

    /** Saves `checks`. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(checks: List<EntityDatatableCheckEntity>)

    /**
     * Replace rather than upsert: the primary key is auto-generated, so re-inserting a fetched list
     * would append a second copy of every row instead of refreshing it.
     */
    @Transaction
    suspend fun replaceAll(checks: List<EntityDatatableCheckEntity>) {
        deleteAll()
        insertAll(checks)
    }

    /** Deletes every cached check. */
    @Query("DELETE FROM EntityDatatableCheck")
    suspend fun deleteAll()
}
