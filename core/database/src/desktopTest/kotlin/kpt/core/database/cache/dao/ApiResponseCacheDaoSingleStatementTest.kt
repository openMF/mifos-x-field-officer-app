/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.cache.dao

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteException
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kpt.core.database.AppDatabase
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Re-caching a response is ONE statement that cannot fail on an existing key (MIFOSAC-801).
 *
 * Every cached read writes its response under the same key on every fetch. With Room `@Upsert` that
 * was an INSERT failing on the existing key, an exception, then an UPDATE — on SQLCipher each failure
 * is also an error in logcat (17 of them on `api_response_cache` in 25 seconds of browsing on a device).
 * The row always ended up right, so only a count at the driver can see it.
 */
class ApiResponseCacheDaoSingleStatementTest {

    private val failures = mutableListOf<String>()
    private lateinit var database: AppDatabase

    @BeforeTest
    fun setup() {
        database = Room.inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(FailureRecordingDriver(BundledSQLiteDriver(), failures))
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }

    @AfterTest
    fun teardown() {
        database.close()
    }

    @Test
    fun recachingAnExistingKeyRaisesNoConstraintFailure() = runTest {
        val dao = database.apiResponseCacheDao
        dao.save(cacheKey = "clients:1", payload = "[1]", fetchedAtMs = 100L)
        failures.clear()

        dao.save(cacheKey = "clients:1", payload = "[1,2]", fetchedAtMs = 200L)

        assertEquals(emptyList(), failures, "a re-cache must not fail a statement first")
        val row = dao.observe("clients:1").first()
        assertEquals("[1,2]", row?.payload)
        assertEquals(200L, row?.fetchedAtMs)
    }

    /** Delegates to [delegate] and records every [SQLiteException] a statement throws while it runs. */
    private class FailureRecordingDriver(
        private val delegate: SQLiteDriver,
        private val failures: MutableList<String>,
    ) : SQLiteDriver by delegate {
        override fun open(fileName: String): SQLiteConnection = RecordingConnection(delegate.open(fileName), failures)
    }

    private class RecordingConnection(
        private val delegate: SQLiteConnection,
        private val failures: MutableList<String>,
    ) : SQLiteConnection by delegate {
        override fun prepare(sql: String): SQLiteStatement {
            val statement = delegate.prepare(sql)
            return object : SQLiteStatement by statement {
                override fun step(): Boolean = try {
                    statement.step()
                } catch (e: SQLiteException) {
                    failures += "${e.message} :: $sql"
                    throw e
                }
            }
        }
    }
}
