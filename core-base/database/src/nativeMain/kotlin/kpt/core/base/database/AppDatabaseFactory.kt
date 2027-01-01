/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileProtectionCompleteUntilFirstUserAuthentication
import platform.Foundation.NSFileProtectionKey
import platform.Foundation.NSUserDomainMask

/**
 * Native (iOS/macOS) factory for creating Room 3 database instances.
 *
 * Stores the database in the app's `NSDocumentDirectory`, which is the standard
 * location for user-generated data on Apple platforms.
 */
class AppDatabaseFactory {

    /**
     * Creates a [RoomDatabase.Builder] for the given database type.
     *
     * @param T The concrete [RoomDatabase] subclass.
     * @param databaseName On-disk file name for the database.
     * @return A pre-configured builder.
     */
    inline fun <reified T : RoomDatabase> createDatabase(
        databaseName: String,
    ): RoomDatabase.Builder<T> {
        val directory = documentDirectory()
        val dbFilePath = "$directory/$databaseName"
        protectUntilFirstUnlock(directory, dbFilePath)
        return Room.databaseBuilder<T>(
            name = dbFilePath,
        )
    }

    /**
     * Sets `NSFileProtectionCompleteUntilFirstUserAuthentication` on [directory] (files created in it
     * inherit the class) and on the database file and its journals if they already exist: the files are
     * encrypted with a key the system only has after the user's first unlock since boot (KMPPT-105, H6).
     *
     * That is iOS's default for third-party apps; setting it explicitly keeps it if an app's
     * `default-data-protection` entitlement lowers the default. `Complete` (locked whenever the device
     * is) is stronger but would break background sync while the phone is locked.
     *
     * The database is still included in device backups — excluding it would erase the user's local-only
     * data on a phone restore. Encrypting the database itself (KMPPT-107) is what protects a backup.
     *
     * @return the paths the system accepted the protection class for.
     */
    @PublishedApi
    @OptIn(ExperimentalForeignApi::class)
    internal fun protectUntilFirstUnlock(directory: String, dbFilePath: String): List<String> {
        val attributes = mapOf<Any?, Any?>(NSFileProtectionKey to NSFileProtectionCompleteUntilFirstUserAuthentication)
        val manager = NSFileManager.defaultManager
        return (listOf(directory) + SQLITE_FILE_SUFFIXES.map { dbFilePath + it })
            .filter { manager.fileExistsAtPath(it) }
            .filter { manager.setAttributes(attributes, ofItemAtPath = it, error = null) }
    }

    /**
     * Returns the absolute path to the app's document directory on Apple platforms.
     *
     * @throws IllegalArgumentException if the document directory cannot be resolved.
     */
    @OptIn(ExperimentalForeignApi::class)
    fun documentDirectory(): String {
        val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )
        return requireNotNull(documentDirectory?.path)
    }
}
