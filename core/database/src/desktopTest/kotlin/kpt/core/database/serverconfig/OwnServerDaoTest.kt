/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.serverconfig

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kpt.core.database.AppDatabase
import kpt.core.database.serverconfig.entity.OwnServerEntity
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The officer's own servers (D2a, api.yaml#local_writes saveOwnServer / deleteOwnServer): saved, listed, removed. */
class OwnServerDaoTest {

    private lateinit var database: AppDatabase

    @BeforeTest
    fun setup() {
        database = Room.inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }

    @AfterTest
    fun teardown() = database.close()

    private fun server(id: String, name: String, addedAtMs: Long) = OwnServerEntity(
        id = id,
        name = name,
        protocol = "https://",
        endPoint = "fineract.bancoarin.mx",
        apiPath = "/fineract-provider/api/v1/",
        port = "443",
        tenant = "arin",
        testedAtMs = addedAtMs,
    )

    @Test
    fun savedServersAreListedOldestFirst() = runTest {
        val dao = database.ownServerDao
        dao.upsert(server("b", "Second", addedAtMs = 200))
        dao.upsert(server("a", "First", addedAtMs = 100))
        assertEquals(listOf("First", "Second"), dao.observeAll().first().map { it.name })
    }

    @Test
    fun savingTheSameIdAgainEditsTheServer() = runTest {
        val dao = database.ownServerDao
        dao.upsert(server("a", "Staging", addedAtMs = 100))
        dao.upsert(server("a", "Staging (renamed)", addedAtMs = 300))
        assertEquals(listOf("Staging (renamed)"), dao.observeAll().first().map { it.name })
    }

    @Test
    fun deletingRemovesOnlyThatServer() = runTest {
        val dao = database.ownServerDao
        dao.upsert(server("a", "One", addedAtMs = 100))
        dao.upsert(server("b", "Two", addedAtMs = 200))
        dao.delete("a")
        assertEquals(listOf("Two"), dao.observeAll().first().map { it.name })
    }
}
