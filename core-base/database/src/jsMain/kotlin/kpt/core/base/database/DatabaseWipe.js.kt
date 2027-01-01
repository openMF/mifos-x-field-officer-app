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

import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Web registers no database wipe target. The web database lives in the browser's origin-private
 * file system behind an async worker, which a synchronous wipe cannot reach. Sensitive data must not
 * be kept in the web database until an async wipe exists.
 */
@Suppress("UnusedParameter")
fun databaseWipeModule(naming: DatabaseNaming): Module = module { }
