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
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * KMPPT-107 F1, ON A DEVICE: the PRODUCTION Android driver selector [androidDatabaseDriver] — the real
 * code the Koin builder calls — running the real Sealite SQLCipher native library (`.so`), which only
 * loads on a device/emulator. Mirrors `DesktopDatabaseDriverTest` (same `java.io.File` logic) but
 * proves the native half the desktop/JVM test cannot: no provider -> plaintext; provider -> ciphertext
 * at rest + round-trip; an existing plaintext database migrated in place with no data loss.
 */
@RunWith(AndroidJUnit4::class)
class AndroidSqlCipherDriverTest {

    private val dbFile: File =
        File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "kpt-sqlcipher-drv-${System.nanoTime()}.db",
        ).also { it.delete() }

    private val key = ByteArray(32) { (it * 3 + 1).toByte() }
    private val keyProvider = DatabaseKeyProvider { key.copyOf() }

    @After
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
        write(androidDatabaseDriver(dbFile.absolutePath, keyProvider = null), "hello")
        assertTrue("with no key provider the database must stay plaintext (unchanged default)", startsWithSqliteMagic())
    }

    @Test
    fun a_provider_opens_an_encrypted_database_that_round_trips() {
        write(androidDatabaseDriver(dbFile.absolutePath, keyProvider), "secret")
        assertFalse("a keyed database must be ciphertext at rest", startsWithSqliteMagic())
        assertEquals("secret", readOne(androidDatabaseDriver(dbFile.absolutePath, keyProvider)))
    }

    @Test
    fun an_existing_plaintext_database_is_migrated_in_place_without_data_loss() {
        write(androidDatabaseDriver(dbFile.absolutePath, keyProvider = null), "pre-existing")
        assertTrue("precondition: the database starts out plaintext", startsWithSqliteMagic())

        // Opening with a key provider must migrate the file in place, not drop it.
        val afterMigration = readOne(androidDatabaseDriver(dbFile.absolutePath, keyProvider))
        assertEquals("data must survive the plaintext -> encrypted migration", "pre-existing", afterMigration)
        assertFalse("the file must be ciphertext after migration", startsWithSqliteMagic())
    }
}
