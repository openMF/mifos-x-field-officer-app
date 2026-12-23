/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.database.infra.dao

import androidx.room3.Dao
import androidx.room3.Query

/**
 * DAO for the framework-owned `framework_fetched_at` table.
 *
 * Backing store for [kpt.core.base.store.FetchedAtRepository]. Wired in
 * `core/data` via `RoomFetchedAtRepository`.
 */
@Dao
interface FetchedAtDao {

    /** When [storeKey] was last fetched, epoch millis, or null if never — the input to every freshness decision. */
    @Query("SELECT lastFetchedMillis FROM framework_fetched_at WHERE storeKey = :storeKey")
    suspend fun read(storeKey: String): Long?

    /**
     * Stamps [storeKey] as last fetched at [lastFetchedMillis]: inserts the row, or updates it in place.
     *
     * One SQL upsert (`ON CONFLICT … DO UPDATE`), not Room `@Upsert`. Room runs `@Upsert` as an INSERT
     * that fails on the existing key, then an UPDATE — and a key is re-stamped on every fetch, so that
     * was a failed statement and an exception per fetch (logged at error level on SQLCipher). Not
     * `INSERT OR REPLACE` either: that deletes the row before re-inserting it, which a fork copying
     * this pattern onto a table with foreign keys or triggers would feel. Every SQLite this template
     * ships (bundled, SQLCipher, the web worker) is new enough for the upsert clause (3.24+).
     */
    @Query(
        "INSERT INTO framework_fetched_at (storeKey, lastFetchedMillis) VALUES (:storeKey, :lastFetchedMillis) " +
            "ON CONFLICT(storeKey) DO UPDATE SET lastFetchedMillis = excluded.lastFetchedMillis",
    )
    suspend fun stamp(storeKey: String, lastFetchedMillis: Long)
}
