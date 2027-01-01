/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.database

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.execSQL
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * KMPPT-107 F1 — the PRODUCTION desktop driver selector [desktopDatabaseDriver] (the real code the
 * Koin builder calls), not raw Sealite. Proves the three behaviours a fork relies on:
 * no provider → plaintext; provider → ciphertext at rest + round-trip; an existing plaintext database
 * is migrated in place without losing data when encryption is turned on.
 *
 * Exercised through the low-level `androidx.sqlite` driver API so it needs neither Room nor KSP — the
 * full real-AppDatabase path is already covered by `core/database`'s SealiteEncryptedDatabaseTest.
 */
class DesktopDatabaseDriverTest {

    private val dbFile: File = File.createTempFile("kpt-drv-", ".db").also { it.delete() }
    private val key = ByteArray(32) { (it * 3 + 1).toByte() }
    private val keyProvider = DatabaseKeyProvider { key.copyOf() }

    @AfterTest
    fun cleanUp() {
        listOf("", "-wal", "-shm", ".sealite-migrating").forEach { File(dbFile.absolutePath + it).delete() }
    }

    private fun write(driver: SQLiteDriver, value: String) = driver.open(dbFile.absolutePath).use { c ->
        c.execSQL("CREATE TABLE IF NOT EXISTS t(v TEXT)")
        c.prepare("INSERT INTO t(v) VALUES (?)").use { st ->
            st.bindText(1, value)
            st.step()
        }
    }

    private fun readOne(driver: SQLiteDriver): String? = driver.open(dbFile.absolutePath).use { c ->
        c.prepare("SELECT v FROM t LIMIT 1").use { st -> if (st.step()) st.getText(0) else null }
    }

    private fun startsWithSqliteMagic() =
        dbFile.readBytes().copyOfRange(0, 16).decodeToString().startsWith("SQLite format 3")

    @Test
    fun no_provider_opens_a_plaintext_database() {
        write(desktopDatabaseDriver(dbFile.absolutePath, keyProvider = null), "hello")
        assertTrue(startsWithSqliteMagic(), "with no key provider the database must stay plaintext (unchanged default)")
    }

    @Test
    fun a_provider_opens_an_encrypted_database_that_round_trips() {
        write(desktopDatabaseDriver(dbFile.absolutePath, keyProvider), "secret")
        assertFalse(startsWithSqliteMagic(), "a keyed database must be ciphertext at rest")
        assertEquals("secret", readOne(desktopDatabaseDriver(dbFile.absolutePath, keyProvider)))
    }

    @Test
    fun an_existing_plaintext_database_is_migrated_in_place_without_data_loss() {
        write(desktopDatabaseDriver(dbFile.absolutePath, keyProvider = null), "pre-existing")
        assertTrue(startsWithSqliteMagic(), "precondition: the database starts out plaintext")

        // Opening with a key provider must migrate the file, not drop it.
        val afterMigration = readOne(desktopDatabaseDriver(dbFile.absolutePath, keyProvider))
        assertEquals("pre-existing", afterMigration, "data must survive the plaintext -> encrypted migration")
        assertFalse(startsWithSqliteMagic(), "the file must be ciphertext after migration")
    }
}
