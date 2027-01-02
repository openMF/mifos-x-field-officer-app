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
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy
import platform.posix.remove
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * KMPPT-107 F1, on an Apple target: the PRODUCTION native driver selector [nativeDatabaseDriver] — the
 * real code the Koin builder calls — running the real Sealite SQLCipher native library (which only
 * loads on an iOS/macOS target, never on the JVM). Mirrors `DesktopDatabaseDriverTest` and proves the
 * POSIX-based migration half the desktop/JVM test cannot: no provider -> plaintext; provider ->
 * ciphertext at rest + round-trip; an existing plaintext database migrated in place with no data loss.
 */
@OptIn(ExperimentalForeignApi::class)
class NativeSqlCipherDriverTest {

    private val dbPath = NSTemporaryDirectory() + "kpt-sqlcipher-drv-" + NSUUID().UUIDString + ".db"
    private val key = ByteArray(32) { (it * 3 + 1).toByte() }
    private val keyProvider = DatabaseKeyProvider { key.copyOf() }

    @AfterTest
    fun cleanUp() {
        listOf("", "-wal", "-shm", ".sealite-migrating").forEach { remove(dbPath + it) }
    }

    private fun write(driver: SQLiteDriver, value: String) = driver.open(dbPath).use { c ->
        c.execSQL("CREATE TABLE IF NOT EXISTS t(v TEXT)")
        c.prepare("INSERT INTO t(v) VALUES (?)").use { st ->
            st.bindText(1, value)
            st.step()
        }
    }

    private fun readOne(driver: SQLiteDriver): String? = driver.open(dbPath).use { c ->
        c.prepare("SELECT v FROM t LIMIT 1").use { st -> if (st.step()) st.getText(0) else null }
    }

    private fun startsWithSqliteMagic(): Boolean {
        val magic = "SQLite format 3"
        val data: NSData? = NSData.dataWithContentsOfFile(dbPath)
        if (data == null || data.length.toInt() < magic.length) return false
        val header = ByteArray(magic.length)
        header.usePinned { memcpy(it.addressOf(0), data.bytes, magic.length.toULong()) }
        return header.decodeToString().startsWith(magic)
    }

    @Test
    fun no_provider_opens_a_plaintext_database() {
        write(nativeDatabaseDriver(dbPath, keyProvider = null), "hello")
        assertTrue(startsWithSqliteMagic(), "with no key provider the database must stay plaintext (unchanged default)")
    }

    @Test
    fun a_provider_opens_an_encrypted_database_that_round_trips() {
        write(nativeDatabaseDriver(dbPath, keyProvider), "secret")
        assertFalse(startsWithSqliteMagic(), "a keyed database must be ciphertext at rest")
        assertEquals("secret", readOne(nativeDatabaseDriver(dbPath, keyProvider)))
    }

    @Test
    fun an_existing_plaintext_database_is_migrated_in_place_without_data_loss() {
        write(nativeDatabaseDriver(dbPath, keyProvider = null), "pre-existing")
        assertTrue(startsWithSqliteMagic(), "precondition: the database starts out plaintext")

        // Opening with a key provider must migrate the file in place, not drop it.
        val afterMigration = readOne(nativeDatabaseDriver(dbPath, keyProvider))
        assertEquals("pre-existing", afterMigration, "data must survive the plaintext -> encrypted migration")
        assertFalse(startsWithSqliteMagic(), "the file must be ciphertext after migration")
    }
}
