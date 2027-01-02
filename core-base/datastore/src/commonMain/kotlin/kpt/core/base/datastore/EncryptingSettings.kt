/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.datastore

import com.russhwolf.settings.Settings

/** Marks a value as authenticated AES-GCM ciphertext written by [EncryptingSettings]. */
internal const val SETTINGS_ENC_PREFIX_V2 = "kpt.enc.v2:"

/**
 * The value-encryption seam, so [EncryptingSettings]'s LOGIC carries no platform crypto dependency
 * and can be tested on every target with a reversible fake — the same split that lets
 * [SecureStoreCore] be tested without a real WebCrypto. The Android actual adapts
 * `core-base/crypto`'s `FieldEncryptor` to this interface.
 */
internal interface SettingsValueCipher {
    /** Authenticated-encrypt [plaintext], binding [aad] (the setting's KEY) so a value is tied to its slot. */
    fun encrypt(plaintext: String, aad: String): String

    /** Decrypt a value from [encrypt]. MUST throw on any failure (wrong key, corruption, wrong [aad]). */
    fun decrypt(ciphertext: String, aad: String): String
}

/**
 * A [Settings] decorator that encrypts every VALUE at rest over a plain backing [Settings].
 *
 * This is the Android replacement for `androidx.security:security-crypto`
 * (`EncryptedSharedPreferences`), which Google deprecated as a whole with no drop-in successor
 * (KMPPT-99). It reuses the template's own [SettingsValueCipher] (AES-256-GCM via `FieldEncryptor`,
 * Keystore-held key) rather than a second crypto path, mirroring the desktop secure store.
 *
 * ## What is and isn't hidden
 * VALUES are ciphertext; KEY NAMES stay in the clear so the backing store can index them and the
 * store stays debuggable — the same trade-off the desktop actual documents. Each value is bound to
 * its key via AAD, so a ciphertext copied to another key fails to decrypt instead of being read.
 *
 * ## Every value is a String
 * Typed `putInt`/`putBoolean`/… are stored as their string form and parsed back on read, so the
 * persisted form is uniformly `key -> "kpt.enc.v2:<base64>"`. A stored value that is missing the
 * [SETTINGS_ENC_PREFIX_V2] marker, or that fails to decrypt (a rotated/cleared Keystore key, or
 * corruption), reads as ABSENT — never as plaintext, and never crashing the caller. Dropping one
 * such value leaves its siblings untouched.
 *
 * The backing store holds only values this class wrote, so there is no legacy-format discrimination
 * here: upgrading an OLDER on-device store (EncryptedSharedPreferences) is a one-time migration the
 * platform actual performs before handing values to this decorator.
 */
internal class EncryptingSettings(
    private val delegate: Settings,
    private val cipher: SettingsValueCipher,
) : Settings {

    override val keys: Set<String> get() = delegate.keys
    override val size: Int get() = delegate.size

    override fun clear() = delegate.clear()
    override fun remove(key: String) = delegate.remove(key)
    override fun hasKey(key: String): Boolean = delegate.hasKey(key)

    /** Encrypt [raw] bound to [key] and store it marked as v2 ciphertext. */
    private fun putRaw(key: String, raw: String) {
        delegate.putString(key, SETTINGS_ENC_PREFIX_V2 + cipher.encrypt(raw, aad = key))
    }

    /** Decrypt the value at [key], or null if absent / not v2 ciphertext / undecryptable. */
    private fun getRaw(key: String): String? {
        val stored = delegate.getStringOrNull(key)?.takeIf { it.startsWith(SETTINGS_ENC_PREFIX_V2) }
            ?: return null
        return runCatching { cipher.decrypt(stored.removePrefix(SETTINGS_ENC_PREFIX_V2), aad = key) }.getOrNull()
    }

    override fun putInt(key: String, value: Int) = putRaw(key, value.toString())
    override fun getInt(key: String, defaultValue: Int): Int = getIntOrNull(key) ?: defaultValue
    override fun getIntOrNull(key: String): Int? = getRaw(key)?.toIntOrNull()

    override fun putLong(key: String, value: Long) = putRaw(key, value.toString())
    override fun getLong(key: String, defaultValue: Long): Long = getLongOrNull(key) ?: defaultValue
    override fun getLongOrNull(key: String): Long? = getRaw(key)?.toLongOrNull()

    override fun putString(key: String, value: String) = putRaw(key, value)
    override fun getString(key: String, defaultValue: String): String = getRaw(key) ?: defaultValue
    override fun getStringOrNull(key: String): String? = getRaw(key)

    override fun putFloat(key: String, value: Float) = putRaw(key, value.toString())
    override fun getFloat(key: String, defaultValue: Float): Float = getFloatOrNull(key) ?: defaultValue
    override fun getFloatOrNull(key: String): Float? = getRaw(key)?.toFloatOrNull()

    override fun putDouble(key: String, value: Double) = putRaw(key, value.toString())
    override fun getDouble(key: String, defaultValue: Double): Double = getDoubleOrNull(key) ?: defaultValue
    override fun getDoubleOrNull(key: String): Double? = getRaw(key)?.toDoubleOrNull()

    override fun putBoolean(key: String, value: Boolean) = putRaw(key, value.toString())
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        getBooleanOrNull(key) ?: defaultValue
    override fun getBooleanOrNull(key: String): Boolean? = getRaw(key)?.toBooleanStrictOrNull()
}
