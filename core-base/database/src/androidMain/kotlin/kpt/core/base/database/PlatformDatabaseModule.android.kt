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
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Android Koin module that builds the fork's [RoomDatabase] singleton [T].
 *
 * INFRA (owner: template). Encapsulates the platform SQLite driver, query dispatcher
 * and destructive-migration fallback policy so a fork's `core/database` never re-authors
 * this boilerplate — it only binds its concrete database type ([T]) and passes the
 * generated [naming]. See `kpt.core.database.di.DatabaseModule`.
 *
 * The driver is [androidDatabaseDriver]: a plaintext [BundledSQLiteDriver] by default, or a
 * SQLCipher-encrypted [SealiteDriver] when a [DatabaseKeyProvider] is bound (KMPPT-107 F1), migrating
 * any existing plaintext database in place first. **Device-verify** the encrypted + migration paths —
 * desktop proves the identical `java.io.File` logic (DesktopDatabaseDriverTest), but the Android
 * SQLCipher native library only runs on a device/emulator.
 */
inline fun <reified T : RoomDatabase> platformDatabaseModule(naming: DatabaseNaming): Module = module {
    includes(databaseWipeModule(naming))
    single<T> {
        val app = androidApplication()
        val databasePath = app.getDatabasePath(naming.fileName).absolutePath
        AppDatabaseFactory(app)
            .createDatabase<T>(databaseName = naming.fileName)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .fallbackToDestructiveMigrationOnDowngrade(false)
            .setDriver(androidDatabaseDriver(databasePath, getOrNull()))
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }
}

/**
 * Picks the SQLite driver for Android: plaintext [BundledSQLiteDriver] when no [keyProvider] is bound
 * (the neutral template), else a SQLCipher [SealiteDriver] keyed by the provider's 32-byte key, after
 * migrating any existing plaintext database at [databasePath]. Same `java.io.File` logic the desktop
 * builder uses. The key is resolved with [runBlocking] because Room's `build()` is synchronous.
 * `@PublishedApi` because the public inline builder above calls it.
 */
@PublishedApi
internal fun androidDatabaseDriver(databasePath: String, keyProvider: DatabaseKeyProvider?): SQLiteDriver {
    if (keyProvider == null) return BundledSQLiteDriver()
    val key = runBlocking { keyProvider.key() }
    migratePlaintextToEncrypted(databasePath, key)
    return SealiteKey.raw(key).use { SealiteDriver(it) }
}

/**
 * One-time in-place upgrade of a plaintext database at [databasePath] to SQLCipher under [key], via
 * Sealite's `sqlcipher_export`, before the encrypted driver opens it. A missing file (every fresh
 * install) or an already-encrypted file is a no-op, so the migration only ever touches an upgrading
 * fork's existing plaintext database.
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

/** A plaintext SQLite file begins with the `"SQLite format 3"` magic; a SQLCipher one does not. */
private fun isPlaintextSqlite(file: File): Boolean =
    runCatching {
        file.inputStream().use { it.readNBytes(SQLITE_MAGIC.length) }.decodeToString().startsWith(SQLITE_MAGIC)
    }.getOrDefault(false)

private const val SQLITE_MAGIC = "SQLite format 3"
