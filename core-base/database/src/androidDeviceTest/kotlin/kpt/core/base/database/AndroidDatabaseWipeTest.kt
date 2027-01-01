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

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kpt.core.base.common.security.WipeTarget
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * KMPPT-102 (C4), on a device: the database wipe target registered by [databaseWipeModule] deletes a
 * real SQLite database with rows in it, plus the journal files SQLite keeps beside it.
 */
@RunWith(AndroidJUnit4::class)
class AndroidDatabaseWipeTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val naming = DatabaseNaming(fileName = "kmppt102_wipe_test.db", desktopDirName = "unused")

    @Test
    fun theWipeTargetDeletesARealDatabaseAndItsJournalFiles() {
        val path = context.getDatabasePath(naming.fileName)
        path.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(path, null).use { db ->
            db.enableWriteAheadLogging()
            db.execSQL("CREATE TABLE loan (principal INTEGER)")
            db.execSQL("INSERT INTO loan VALUES (250000)")
        }
        File(path.path + "-journal").writeText("x")
        assertTrue(path.exists())

        val koin = koinApplication {
            androidContext(context)
            modules(databaseWipeModule(naming))
        }.koin
        koin.get<WipeTarget>(named("wipe.database")).wipe()

        listOf("", "-wal", "-shm", "-journal").forEach {
            assertFalse(File(path.path + it).exists(), "${path.name}$it must be deleted by the wipe")
        }
    }
}
