/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import com.russhwolf.settings.Settings

/**
 * The [VaultStore] over the app's `secure` [Settings] — plain SharedPreferences with values AES-GCM
 * encrypted by `FieldEncryptor` under a Keystore key on Android (KMPPT-99), the Keychain on Apple, an
 * AES-GCM file on desktop, WebCrypto on the web.
 * Each of those encrypts and authenticates what it stores with a device key the app cannot export,
 * which is what puts the vault record "under the device key" and makes the attempt ledger tamper-evident.
 *
 * The secure settings are a wipe target of their own, so a wipe clears the vault record twice over.
 */
class SettingsVaultStore(private val settings: Settings) : VaultStore {
    override fun get(key: String): String? = settings.getStringOrNull(key)

    override fun put(key: String, value: String) = settings.putString(key, value)

    override fun remove(key: String) = settings.remove(key)
}
