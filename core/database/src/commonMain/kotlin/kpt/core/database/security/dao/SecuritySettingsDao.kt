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
import kpt.core.database.security.entity.SecuritySettingsEntity

/** Room DAO for the single-row security settings (F9). */
@DbDao
@Dao
interface SecuritySettingsDao {
    /** The settings row, reactive; null until first written. */
    @Query("SELECT * FROM money_security_settings LIMIT 1")
    fun observe(): Flow<SecuritySettingsEntity?>

    /** Insert or replace the settings row. */
    @Upsert
    suspend fun upsert(settings: SecuritySettingsEntity)

    /** Wipe (data-wipe action + logout). */
    @Query("DELETE FROM money_security_settings")
    suspend fun clear()
}
