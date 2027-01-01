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

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import kpt.core.base.crypto.FieldEncryptor
import kpt.core.base.crypto.SecureKeyProvider
import java.io.File

/**
 * Android secure settings — every VALUE is authenticated AES-256-GCM at rest, encrypted by
 * `core-base/crypto`'s [FieldEncryptor] with a non-exportable Android Keystore key, over a plain
 * `SharedPreferences` backing. The shared [EncryptingSettings] decorator does the per-value crypto;
 * this actual only wires the backing store and performs the one-time legacy migration.
 *
 * ## Why this replaced EncryptedSharedPreferences (KMPPT-99)
 * The store was `androidx.security:security-crypto` (`EncryptedSharedPreferences` + `MasterKey`),
 * which Google deprecated as a whole with no drop-in replacement (9 build warnings, a permanent
 * `@Suppress`). It now uses the template's own crypto primitive — the same one the desktop, iOS and
 * web secure stores use — so there is one maintained crypto path and no deprecated steady-state
 * dependency. Key NAMES stay in the clear (so the prefs file stays indexable and debuggable); VALUES
 * are ciphertext bound to their key via AAD.
 *
 * ## Migration (upgrade with data)
 * On first launch after the upgrade, if the retired `secure_prefs` EncryptedSharedPreferences store
 * is present, its entries are read ONCE with the old API, re-written into the new store (so each is
 * re-encrypted under the Keystore key), and the old store is deleted — existing users keep their
 * session. A store the old master key can no longer decrypt (restored backup / reset Keystore) is
 * unrecoverable by design, so it is discarded rather than crashing app start on every launch — the
 * same disposition the old code already had for that case.
 *
 * ## Threat model
 * The field key lives in the Android Keystore (hardware-backed where available), non-exportable —
 * strictly stronger than the deprecated library's app-managed master key, and unchanged from how
 * `FieldEncryptor` already protects encrypted DB columns (KMPPT-102/107).
 */
actual class SecureSettingsFactory(private val context: Context) {

    /** `create` on Android. */
    actual fun create(): Settings {
        val backing = SharedPreferencesSettings(
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        )
        val settings = EncryptingSettings(backing, FieldEncryptorValueCipher(FieldEncryptor(SecureKeyProvider())))
        migrateLegacyIfPresent(settings)
        return settings
    }

    /** Read the retired EncryptedSharedPreferences store once and fold it into [target], then retire it. */
    private fun migrateLegacyIfPresent(target: Settings) {
        val legacyFile = File(File(context.applicationInfo.dataDir, "shared_prefs"), "$LEGACY_PREFS_NAME.xml")
        if (!legacyFile.exists()) return

        // A failure here means the master key that wrote the store is gone (restored backup / reset
        // Keystore) or the file is corrupt — unrecoverable by design, so discard rather than crash on
        // every launch (the behaviour the old factory already had for an undecryptable store).
        runCatching { copyLegacyInto(target) }.onFailure { } // unrecoverable legacy store: discard, don't crash

        // One-time: migrated OR unrecoverable, the legacy store is retired so this never runs again.
        context.deleteSharedPreferences(LEGACY_PREFS_NAME)
    }

    private fun copyLegacyInto(target: Settings) {
        openLegacyPrefs().all.forEach { (key, value) ->
            when (value) {
                is String -> target.putString(key, value)
                is Int -> target.putInt(key, value)
                is Long -> target.putLong(key, value)
                is Boolean -> target.putBoolean(key, value)
                is Float -> target.putFloat(key, value)
                else -> Unit // SharedPreferencesSettings never writes string-sets; skip anything exotic.
            }
        }
    }

    // One-time read of the retired store. This is the ONLY remaining use of the deprecated
    // androidx.security-crypto library; it exists solely for migration and can be deleted (with the
    // dependency) once every fork's users have upgraded past this release (KMPPT-99).
    @Suppress("DEPRECATION")
    private fun openLegacyPrefs(): SharedPreferences = EncryptedSharedPreferences.create(
        context,
        LEGACY_PREFS_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    private class FieldEncryptorValueCipher(private val encryptor: FieldEncryptor) : SettingsValueCipher {
        override fun encrypt(plaintext: String, aad: String): String = encryptor.encrypt(plaintext, aad = aad)
        override fun decrypt(ciphertext: String, aad: String): String = encryptor.decrypt(ciphertext, aad = aad)
    }

    private companion object {
        /** The new store — plain prefs holding FieldEncryptor-encrypted values. */
        const val PREFS_NAME = "secure_prefs_v2"

        /** The retired EncryptedSharedPreferences store, migrated once then deleted. */
        const val LEGACY_PREFS_NAME = "secure_prefs"
    }
}
