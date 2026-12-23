/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database.migration

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kpt.core.database.AppDatabase
import kpt.core.database.config.ForkDatabaseConfig
import kpt.core.database.serverconfig.entity.OwnServerEntity
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * An installed device upgrading to this build: a database at the PREVIOUS version, built from the committed schema
 * export, opened by the app's Room database at [ForkDatabaseConfig.VERSION].
 *
 * The DAO tests all start from an empty in-memory database at the current version, so they cannot see a migration
 * that does nothing. That happened at 20 -> 21: `20.json` was re-exported after `own_servers` was added, the two
 * exports became identical, Room's auto-migration diff was empty, and every upgraded device crashed on start with
 * "Migration didn't properly handle: own_servers". A fresh install was fine, which is why only a device caught it.
 */
class LatestMigrationUpgradeTest {

    private val schemas = File("schemas/kpt.core.database.AppDatabase")

    @Test
    fun theNewestSchemaExportDiffersFromThePreviousOne() {
        val previous = ForkDatabaseConfig.VERSION - 1
        // An identical pair means the older export was overwritten by the newer schema (re-exported after an entity
        // was added at the old version): the migration between them is generated empty and upgraded devices crash.
        // Only the newest edge is checked — 13.json and 14.json are already identical in the shipped history.
        assertNotEquals(
            identity(previous),
            identity(ForkDatabaseConfig.VERSION),
            "$previous.json and ${ForkDatabaseConfig.VERSION}.json have the same identity hash",
        )
    }

    @Test
    fun aDeviceOnThePreviousVersionUpgradesAndCanUseTheNewTable() = runTest {
        val previous = ForkDatabaseConfig.VERSION - 1
        val file = File.createTempFile("upgrade-$previous", ".db").apply { delete() }
        try {
            createAt(previous, file)

            val database = Room.databaseBuilder<AppDatabase>(name = file.absolutePath)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
            try {
                val server = OwnServerEntity(
                    id = "own-1",
                    name = "Branch",
                    protocol = "https://",
                    endPoint = "fineract.example.org",
                    apiPath = "/fineract-provider/api/v1/",
                    port = "443",
                    tenant = "default",
                    testedAtMs = 1L,
                )
                database.ownServerDao.upsert(server)
                assertEquals(listOf(server), database.ownServerDao.observeAll().first())
            } finally {
                database.close()
            }
        } finally {
            file.delete()
            File(file.path + "-wal").delete()
            File(file.path + "-shm").delete()
        }
    }

    private fun export(version: Int): JsonObject =
        Json.parseToJsonElement(File(schemas, "$version.json").readText()).jsonObject["database"]!!.jsonObject

    private fun identity(version: Int): String = export(version)["identityHash"]!!.jsonPrimitive.content

    /** A database exactly as the [version] build left it: its tables, indices and Room's identity row. */
    private fun createAt(version: Int, file: File) {
        val schema = export(version)
        BundledSQLiteDriver().open(file.absolutePath).use { connection ->
            (schema["entities"] as JsonArray).forEach { element ->
                val entity = element.jsonObject
                val table = entity["tableName"]!!.jsonPrimitive.content
                fun sql(o: JsonObject) = o["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table)
                connection.execSQL(sql(entity))
                (entity["indices"] as? JsonArray).orEmpty().forEach { connection.execSQL(sql(it.jsonObject)) }
            }
            (schema["setupQueries"] as JsonArray).forEach { connection.execSQL(it.jsonPrimitive.content) }
            connection.execSQL("PRAGMA user_version = $version")
        }
    }
}
