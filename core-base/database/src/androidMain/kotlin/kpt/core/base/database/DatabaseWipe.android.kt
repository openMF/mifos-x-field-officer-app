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
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Registers the database file as a security [WipeTarget]. `deleteDatabase` also removes the
 * journal, WAL and shared-memory files; the target then confirms the file is gone.
 */
fun databaseWipeModule(naming: DatabaseNaming): Module = module {
    single<WipeTarget>(named("wipe.database")) {
        val app = androidContext()
        WipeTarget("database") {
            app.deleteDatabase(naming.fileName)
            check(!app.getDatabasePath(naming.fileName).exists()) { "the database file is still present" }
        }
    }
}
