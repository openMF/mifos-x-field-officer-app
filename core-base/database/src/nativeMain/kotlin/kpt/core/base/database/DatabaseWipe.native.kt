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

import kotlinx.cinterop.ExperimentalForeignApi
import kpt.core.base.common.security.WipeTarget
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSFileManager

/** Registers the database file and its SQLite sidecar files as a security [WipeTarget]. */
@OptIn(ExperimentalForeignApi::class)
fun databaseWipeModule(naming: DatabaseNaming): Module = module {
    single<WipeTarget>(named("wipe.database")) {
        val path = AppDatabaseFactory().documentDirectory() + "/" + naming.fileName
        WipeTarget("database") {
            val files = NSFileManager.defaultManager
            SQLITE_FILE_SUFFIXES.map { path + it }
                .filter { files.fileExistsAtPath(it) }
                .forEach { files.removeItemAtPath(it, null) }
            check(SQLITE_FILE_SUFFIXES.none { files.fileExistsAtPath(path + it) }) {
                "a database file is still present"
            }
        }
    }
}
