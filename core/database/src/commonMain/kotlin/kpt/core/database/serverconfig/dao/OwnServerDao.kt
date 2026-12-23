/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.serverconfig.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow
import kpt.core.base.database.annotation.DbDao
import kpt.core.database.serverconfig.entity.OwnServerEntity

/** The officer's own servers on this device. */
@DbDao
@Dao
interface OwnServerDao {
    /** Every saved server, in the order they were added (by first test time). */
    @Query("SELECT * FROM own_servers ORDER BY testedAtMs ASC")
    fun observeAll(): Flow<List<OwnServerEntity>>

    /** Saves [server]; the same id replaces the row, which is how an edit lands. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(server: OwnServerEntity)

    /** Deletes the server [id] from this device. */
    @Query("DELETE FROM own_servers WHERE id = :id")
    suspend fun delete(id: String)
}
