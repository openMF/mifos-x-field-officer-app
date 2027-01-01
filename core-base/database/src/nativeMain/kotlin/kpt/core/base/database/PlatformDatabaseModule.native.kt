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
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.remove
import platform.posix.rename

/**
 * Native (iOS/macOS) Koin module that builds the fork's [RoomDatabase] singleton [T].
 *
 * INFRA (owner: template). The database is stored under the app's document directory
 * (resolved by [AppDatabaseFactory]); driver, dispatcher and destructive-migration
 * fallback are template-owned here so `core/database` stays free of platform builder
 * code. See `kpt.core.database.di.DatabaseModule`.
 *
 * The driver is [nativeDatabaseDriver]: a plaintext [BundledSQLiteDriver] by default, or a
 * SQLCipher-encrypted [SealiteDriver] when a [DatabaseKeyProvider] is bound (KMPPT-107 F1), migrating
 * any existing plaintext database in place first. **Device-verify** on an iOS device/simulator — the
 * encryption path is the same Sealite call desktop proves, but the Apple SQLCipher library only runs
 * on-device.
 */
inline fun <reified T : RoomDatabase> platformDatabaseModule(naming: DatabaseNaming): Module = module {
    includes(databaseWipeModule(naming))
    single<T> {
        val factory = AppDatabaseFactory()
        val databasePath = factory.documentDirectory() + "/" + naming.fileName
        factory.createDatabase<T>(databaseName = naming.fileName)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .fallbackToDestructiveMigrationOnDowngrade(false)
            .setDriver(nativeDatabaseDriver(databasePath, getOrNull()))
            .setQueryCoroutineContext(Dispatchers.Default)
            .build()
    }
}

/**
 * Picks the SQLite driver for Apple platforms: plaintext [BundledSQLiteDriver] when no [keyProvider]
 * is bound (the neutral template), else a SQLCipher [SealiteDriver] keyed by the provider's 32-byte
 * key, after migrating any existing plaintext database at [databasePath]. The key is resolved with
 * [runBlocking] because Room's `build()` is synchronous. `@PublishedApi` because the public inline
 * builder above calls it.
 */
@PublishedApi
internal fun nativeDatabaseDriver(databasePath: String, keyProvider: DatabaseKeyProvider?): SQLiteDriver {
    if (keyProvider == null) return BundledSQLiteDriver()
    val key = runBlocking { keyProvider.key() }
    migratePlaintextToEncrypted(databasePath, key)
    return SealiteKey.raw(key).use { SealiteDriver(it) }
}

/**
 * One-time in-place upgrade of a plaintext database at [databasePath] to SQLCipher under [key], via
 * Sealite's `sqlcipher_export`, before the encrypted driver opens it. A missing file (every fresh
 * install) or an already-encrypted file is a no-op, so the migration only ever touches an upgrading
 * fork's existing plaintext database. POSIX file ops keep it off the fussier Foundation bindings.
 */
@OptIn(ExperimentalForeignApi::class)
private fun migratePlaintextToEncrypted(databasePath: String, key: ByteArray) {
    if (!isPlaintextSqlite(databasePath)) return

    val encryptedPath = "$databasePath.sealite-migrating"
    remove(encryptedPath)
    SealiteKey.raw(key).use { Sealite.encryptPlaintext(databasePath, encryptedPath, it) }
    remove(databasePath)
    rename(encryptedPath, databasePath)
    remove("$databasePath-wal")
    remove("$databasePath-shm")
}

/**
 * A plaintext SQLite file begins with the `"SQLite format 3"` magic; a SQLCipher one does not. Reads
 * only the header via POSIX `fopen`/`fread`, and fails safe to `false` (no migration attempted) when
 * the file is absent (every fresh install) or unreadable.
 */
@OptIn(ExperimentalForeignApi::class)
private fun isPlaintextSqlite(path: String): Boolean {
    val file = fopen(path, "rb") ?: return false
    return try {
        val header = ByteArray(SQLITE_MAGIC.length)
        val read = header.usePinned { fread(it.addressOf(0), 1u, header.size.toULong(), file) }
        read.toInt() >= SQLITE_MAGIC.length && header.decodeToString().startsWith(SQLITE_MAGIC)
    } finally {
        fclose(file)
    }
}

private const val SQLITE_MAGIC = "SQLite format 3"
