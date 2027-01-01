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

import kpt.core.base.common.security.WipeTarget
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * KMPPT-102 (C4): the database registers itself with the security wipe, and the wipe removes the
 * database file AND the WAL/shared-memory/journal files beside it, which hold recent rows too.
 */
class DatabaseWipeTest {

    private val home = createTempDirectory("kpt-db-wipe").toFile()
    private val realHome = System.getProperty("user.home")

    @AfterTest
    fun restore() {
        System.setProperty("user.home", realHome)
        home.deleteRecursively()
    }

    @Test
    fun theWipeTargetDeletesTheDatabaseAndItsSidecarFiles() {
        System.setProperty("user.home", home.path)
        val naming = DatabaseNaming(fileName = "wipe_test.db", desktopDirName = "KptWipeTest")
        val db = AppDatabaseFactory(databaseDirName = naming.desktopDirName).getDatabasePath(naming.fileName)
        db.parentFile.mkdirs()
        val files = listOf("", "-wal", "-shm", "-journal").map { File(db.path + it).apply { writeText("rows") } }
        assertTrue(files.all { it.exists() })

        val koin = koinApplication { modules(databaseWipeModule(naming)) }.koin
        koin.get<WipeTarget>(named("wipe.database")).wipe()

        files.forEach { assertFalse(it.exists(), "${it.name} must be deleted by the wipe") }
    }
}
