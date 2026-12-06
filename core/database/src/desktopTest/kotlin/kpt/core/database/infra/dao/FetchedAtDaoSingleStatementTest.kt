/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.infra.dao

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteException
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kpt.core.database.AppDatabase
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A fetch stamp is ONE statement that cannot fail on an existing key (KMPPT-101).
 *
 * `framework_fetched_at` is stamped on every Store fetch, so after the first fetch of a key every
 * later stamp hits a row that already exists. Room's `@Upsert` runs an INSERT, catches the UNIQUE
 * constraint failure and runs an UPDATE — the row ends up right, which is why the behaviour tests in
 * [FetchedAtDaoTest] could never see it. Each stamp still paid a failed INSERT and an exception, and
 * on a fork using SQLCipher every failure is also logged at error level (80 of them in 25 seconds of
 * browsing on a device). This counts the failures at the driver, where they actually happen.
 */
class FetchedAtDaoSingleStatementTest {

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
    fun restampingAnExistingKeyRaisesNoConstraintFailure() = runTest {
        val dao = database.fetchedAtDao
        dao.stamp(storeKey = "k", lastFetchedMillis = 100L)
        failures.clear()

        dao.stamp(storeKey = "k", lastFetchedMillis = 200L)

        assertEquals(emptyList(), failures, "a re-stamp must not fail a statement first")
        assertEquals(200L, dao.read("k"))
    }

    /** Delegates to [delegate] and records every [SQLiteException] a statement throws while it runs. */
    private class FailureRecordingDriver(
        private val delegate: SQLiteDriver,
        private val failures: MutableList<String>,
    ) : SQLiteDriver by delegate {
        override fun open(fileName: String): SQLiteConnection = object : SQLiteConnection by delegate.open(fileName) {}
            .let { connection -> RecordingConnection(connection, failures) }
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
