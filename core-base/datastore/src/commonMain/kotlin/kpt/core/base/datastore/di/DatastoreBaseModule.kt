/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.datastore.di

import com.russhwolf.settings.Settings
import kpt.core.base.common.security.WipeTarget
import kpt.core.base.datastore.SecureSettingsFactory
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Platform-specific module that provides [SecureSettingsFactory].
 * Android needs Context; other platforms use no-arg constructors.
 */
expect val datastoreBasePlatformModule: Module

/**
 * Provides two [Settings] instances via Koin named qualifiers:
 * - `named("plain")`: Standard unencrypted settings
 * - `named("secure")`: Encrypted settings backed by platform secure storage
 */
val DatastoreBaseModule = module {
    includes(datastoreBasePlatformModule)
    single<Settings>(named("plain")) { Settings() }
    single<Settings>(named("secure")) { get<SecureSettingsFactory>().create() }

    // A security wipe empties the encrypted store: the auth token, the passcode, the signed-in user.
    single<WipeTarget>(named("wipe.secure-settings")) {
        val secure = get<Settings>(named("secure"))
        WipeTarget("secure settings") {
            secure.clear()
            check(secure.keys.isEmpty()) { "the secure settings still hold ${secure.keys.size} entries" }
        }
    }
}
