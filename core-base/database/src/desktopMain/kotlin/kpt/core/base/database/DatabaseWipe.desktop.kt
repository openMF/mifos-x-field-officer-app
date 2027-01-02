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
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.io.File

/** Registers the database file and its SQLite sidecar files as a security [WipeTarget]. */
fun databaseWipeModule(naming: DatabaseNaming): Module = module {
    single<WipeTarget>(named("wipe.database")) {
        val db = AppDatabaseFactory(databaseDirName = naming.desktopDirName).getDatabasePath(naming.fileName)
        WipeTarget("database") {
            SQLITE_FILE_SUFFIXES.map { File(db.path + it) }.forEach { if (it.exists()) it.delete() }
            check(SQLITE_FILE_SUFFIXES.none { File(db.path + it).exists() }) { "a database file is still present" }
        }
    }
}
