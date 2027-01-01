/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security.di

import android.app.Application
import kpt.core.base.common.security.WipeTarget
import kpt.core.base.crypto.FieldEncryptor
import kpt.core.base.crypto.SecureKeyProvider
import kpt.core.base.crypto.SecureRandom
import kpt.core.base.security.CertificatePinConfig
import kpt.core.base.security.ForegroundActivity
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** `platformSecurityModule` on Android. */
actual val platformSecurityModule: Module = module {
    single { SecureKeyProvider() }
    single<WipeTarget>(named("wipe.field-key")) {
        val keys = get<SecureKeyProvider>()
        WipeTarget("field encryption key") {
            keys.deleteKey()
            check(!keys.hasKey()) { "the field encryption key is still present" }
        }
    }
    single { FieldEncryptor(get()) }
    single { SecureRandom() }
    single { CertificatePinConfig.default() }
    // The biometric prompt needs the foreground activity; start tracking it with the app (before any activity).
    single(createdAtStart = true) { ForegroundActivity.apply { register(get<Application>()) } }
}
