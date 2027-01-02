/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.devtools

/**
 * What a maintenance pass over the local database found — the raw-SQL showcase (KMPPT-128): every
 * number here comes from a `PRAGMA`, which no DAO can declare.
 *
 * @property integrityOk `PRAGMA quick_check` answered `ok`
 * @property sizeBytes `page_count × page_size` — the file size SQLite accounts for
 * @property schemaVersion `PRAGMA user_version` — the Room schema version on disk
 */
data class DatabaseHealth(
    val integrityOk: Boolean,
    val sizeBytes: Long,
    val schemaVersion: Long,
) {
    /** Construction from PRAGMA rows. */
    companion object {
        /** The single row `PRAGMA quick_check` returns when nothing is wrong. */
        const val QUICK_CHECK_OK: String = "ok"

        /**
         * Builds a report from the raw PRAGMA answers: [quickCheck] is every row of `quick_check` (one `ok`
         * row when healthy, one row per problem otherwise), the rest are the scalar pragmas.
         */
        fun from(quickCheck: List<String?>, pageCount: Long, pageSize: Long, userVersion: Long): DatabaseHealth =
            DatabaseHealth(
                integrityOk = quickCheck.size == 1 && quickCheck.single() == QUICK_CHECK_OK,
                sizeBytes = pageCount * pageSize,
                schemaVersion = userVersion,
            )
    }
}

/**
 * Maintenance a DAO cannot express, run on the open Room connection from common code. The developer
 * tools screen in Settings is its home; a fork's backup or diagnostics flow is the real consumer.
 */
interface DatabaseMaintenance {
    /** Reads the health pragmas without changing anything. */
    suspend fun inspect(): DatabaseHealth

    /**
     * Runs `PRAGMA optimize` and checkpoints the write-ahead log, then re-reads the health pragmas so the
     * caller sees the effect.
     */
    suspend fun optimize(): DatabaseHealth
}
