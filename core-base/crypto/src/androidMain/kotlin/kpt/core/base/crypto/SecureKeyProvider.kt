/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Keystore alias. Brand-neutral and versioned. The previous alias (`mifos_field_encryptor`) never
 * encrypted anything — every encrypt failed before KMPPT-102 — so it is deleted, not migrated.
 */
private const val KEYSTORE_ALIAS = "kpt.field_encryptor.v1"
private const val LEGACY_ALIAS = "mifos_field_encryptor"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"

/**
 * Android — an AES-256-GCM key generated inside the Android Keystore; its bytes are never exported.
 *
 * This field key is deliberately NOT `setUserAuthenticationRequired` (KMPPT-107 F4): it decrypts the
 * secure settings — including the vault record that says whether an app-lock is even set — at startup,
 * before the user can authenticate, so requiring auth here would deadlock launch. Per-use biometric
 * binding belongs on the biometric-unlock key, where it already lives
 * ([kpt.core.base.security.BiometricAuthenticator] — `setUserAuthenticationRequired(true)` +
 * `setInvalidatedByBiometricEnrollment(true)` + per-use `AUTH_BIOMETRIC_STRONG`). Hardware-backed and
 * non-exportable is the right protection for this root key.
 */
actual class SecureKeyProvider {
    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    /** `hasKey` on Android — whether the Keystore holds the field-encryption key. */
    actual fun hasKey(): Boolean = keyStore().containsAlias(KEYSTORE_ALIAS)

    /** `deleteKey` on Android — removes the key (and the unused legacy one) from the Keystore. */
    actual fun deleteKey() {
        val store = keyStore()
        listOf(KEYSTORE_ALIAS, LEGACY_ALIAS).forEach { if (store.containsAlias(it)) store.deleteEntry(it) }
    }

    /** The key as a Keystore handle, or null if none exists yet. Used for decryption. */
    internal fun existingKey(): SecretKey? = keyStore().getKey(KEYSTORE_ALIAS, null) as? SecretKey

    /** The key, created on first use. Never replaces an existing key. */
    internal fun getOrCreateKey(): SecretKey = existingKey() ?: generate()

    private fun generate(): SecretKey {
        keyStore().let { if (it.containsAlias(LEGACY_ALIAS)) it.deleteEntry(LEGACY_ALIAS) }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }
}
