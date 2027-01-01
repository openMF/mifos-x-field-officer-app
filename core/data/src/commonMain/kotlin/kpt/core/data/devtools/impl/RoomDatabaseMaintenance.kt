/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.devtools.impl

import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.base.database.RawSqlConnection
import kpt.core.base.database.withRawConnection
import kpt.core.data.devtools.DatabaseHealth
import kpt.core.data.devtools.DatabaseMaintenance
import kpt.core.database.AppDatabase

/**
 * [DatabaseMaintenance] over the Room database through `core-base/database`'s [RawSqlConnection]: the
 * raw-SQL showcase (KMPPT-128). Everything here is a `PRAGMA`, which runs outside a transaction on the
 * writer connection — exactly what [withRawConnection] provides and what no DAO can declare.
 */
@RepositoryBinding(binds = DatabaseMaintenance::class)
class RoomDatabaseMaintenance(
    private val database: AppDatabase,
) : DatabaseMaintenance {

    override suspend fun inspect(): DatabaseHealth = database.withRawConnection { health() }

    override suspend fun optimize(): DatabaseHealth = database.withRawConnection {
        execute("PRAGMA optimize")
        // Fold the write-ahead log back into the main file so the size reported below is the real one.
        execute("PRAGMA wal_checkpoint(TRUNCATE)")
        health()
    }

    private suspend fun RawSqlConnection.health(): DatabaseHealth = DatabaseHealth.from(
        quickCheck = query("PRAGMA quick_check").map { row -> row["quick_check"] as? String },
        pageCount = scalar("PRAGMA page_count", "page_count"),
        pageSize = scalar("PRAGMA page_size", "page_size"),
        userVersion = scalar("PRAGMA user_version", "user_version"),
    )

    /** A one-row, one-column integer PRAGMA; `0` when SQLite answered nothing. */
    private suspend fun RawSqlConnection.scalar(sql: String, column: String): Long =
        query(sql).firstOrNull()?.get(column) as? Long ?: 0L
}
