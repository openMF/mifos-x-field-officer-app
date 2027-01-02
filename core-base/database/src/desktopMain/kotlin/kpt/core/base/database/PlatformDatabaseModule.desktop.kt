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

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.pasichdev.sealite.Sealite
import io.github.pasichdev.sealite.SealiteDriver
import io.github.pasichdev.sealite.SealiteKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Desktop (JVM) Koin module that builds the fork's [RoomDatabase] singleton [T].
 *
 * INFRA (owner: template). The OS-appropriate data directory is derived from the
 * generated [naming].desktopDirName (per-fork, collision-free); driver, dispatcher and
 * destructive-migration fallback are template-owned here so `core/database` stays free
 * of platform builder code. See `kpt.core.database.di.DatabaseModule`.
 *
 * The driver is [desktopDatabaseDriver]: a plaintext [BundledSQLiteDriver] by default, or a
 * SQLCipher-encrypted [SealiteDriver] when a [DatabaseKeyProvider] is bound (KMPPT-107 F1). When
 * encryption turns on over an existing plaintext database, the file is migrated in place first.
 */
inline fun <reified T : RoomDatabase> platformDatabaseModule(naming: DatabaseNaming): Module = module {
    includes(databaseWipeModule(naming))
    single<T> {
        val factory = AppDatabaseFactory(databaseDirName = naming.desktopDirName)
        val databasePath = factory.getDatabasePath(naming.fileName).absolutePath
        factory.createDatabase<T>(databaseName = naming.fileName)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .fallbackToDestructiveMigrationOnDowngrade(false)
            .setDriver(desktopDatabaseDriver(databasePath, getOrNull()))
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }
}

/**
 * Picks the SQLite driver for desktop: plaintext [BundledSQLiteDriver] when no [keyProvider] is bound
 * (the neutral template), else a SQLCipher [SealiteDriver] keyed by the provider's 32-byte key. Before
 * opening encrypted it migrates any existing plaintext database at [databasePath] (KMPPT-107 F1).
 *
 * The key is resolved with [runBlocking] because Room's `build()` is synchronous; it is read once per
 * process and held by the driver for the life of the connection pool (SQLCipher re-keys every open),
 * so it is not zeroed here. `@PublishedApi` because the public inline builder above calls it.
 */
@PublishedApi
internal fun desktopDatabaseDriver(databasePath: String, keyProvider: DatabaseKeyProvider?): SQLiteDriver {
    if (keyProvider == null) return BundledSQLiteDriver()
    val key = runBlocking { keyProvider.key() }
    migratePlaintextToEncrypted(databasePath, key)
    return SealiteKey.raw(key).use { SealiteDriver(it) }
}

/**
 * One-time in-place upgrade: if the database at [databasePath] is a plaintext SQLite file (it predates
 * encryption, or the fork just turned it on), re-encrypt it under [key] before the SQLCipher driver
 * opens it — otherwise the driver would reject the plaintext file and the data would be dropped by the
 * destructive-migration fallback. Uses Sealite's `sqlcipher_export` path, then atomically swaps the
 * encrypted copy in and clears any stale plaintext WAL/SHM sidecars. A missing or already-encrypted
 * file is a no-op.
 */
private fun migratePlaintextToEncrypted(databasePath: String, key: ByteArray) {
    val dbFile = File(databasePath)
    if (!dbFile.isFile || !isPlaintextSqlite(dbFile)) return

    val encrypted = File("$databasePath.sealite-migrating").apply { delete() }
    SealiteKey.raw(key).use { Sealite.encryptPlaintext(databasePath, encrypted.absolutePath, it) }
    Files.move(encrypted.toPath(), dbFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
    File("$databasePath-wal").delete()
    File("$databasePath-shm").delete()
}

/** A plaintext SQLite file begins with the 16-byte `"SQLite format 3\u0000"` magic; a SQLCipher one does not. */
private fun isPlaintextSqlite(file: File): Boolean =
    runCatching {
        file.inputStream().use { it.readNBytes(SQLITE_MAGIC.length) }.decodeToString().startsWith(SQLITE_MAGIC)
    }.getOrDefault(false)

private const val SQLITE_MAGIC = "SQLite format 3"
