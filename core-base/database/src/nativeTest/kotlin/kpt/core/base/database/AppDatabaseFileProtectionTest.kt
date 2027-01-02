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

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileProtectionCompleteUntilFirstUserAuthentication
import platform.Foundation.NSFileProtectionKey
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** KMPPT-105 (H6): the database, its journals and their directory carry an explicit protection class. */
@OptIn(ExperimentalForeignApi::class)
class AppDatabaseFileProtectionTest {

    private val manager = NSFileManager.defaultManager
    private val dir = NSTemporaryDirectory() + "kpt-protection-" + NSUUID().UUIDString

    @AfterTest
    fun cleanUp() {
        manager.removeItemAtPath(dir, error = null)
    }

    private fun protectionOf(path: String): Any? =
        manager.attributesOfItemAtPath(path, error = null)?.get(NSFileProtectionKey)

    @Test
    fun theDatabaseItsJournalsAndDirectoryAreProtected() {
        manager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        val db = "$dir/app.db"
        listOf(db, "$db-wal").forEach { manager.createFileAtPath(it, contents = null, attributes = null) }

        val protected = AppDatabaseFactory().protectUntilFirstUnlock(dir, db)

        // Every file that exists is protected; a journal that does not exist yet (-shm) is skipped.
        assertEquals(listOf(dir, db, "$db-wal"), protected)
        // A device reports the class back. A simulator test process runs on the Mac's file system, which
        // has no data protection and reports none, so the value is only checked where it is reported.
        protected.forEach { path ->
            val reported = protectionOf(path) ?: return@forEach
            assertEquals<Any?>(NSFileProtectionCompleteUntilFirstUserAuthentication, reported, path)
        }
    }
}
