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
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kpt.core.base.crypto.SecureKeyProvider
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * KMPPT-99 on a real Android Keystore: the one-time EncryptedSharedPreferences → FieldEncryptor
 * migration. A host (JVM) test has no Keystore, so neither the old `EncryptedSharedPreferences` nor
 * the new `FieldEncryptor` works there — the migration can only be proven on a device/emulator. The
 * cross-platform decorator logic is proven in `EncryptingSettingsTest` (commonTest).
 *
 * Run: `./gradlew :core-base:datastore:connectedAndroidDeviceTest`
 */
// The test deliberately drives the retired EncryptedSharedPreferences API to stand up a pre-upgrade
// store; the deprecation is the very thing under migration (KMPPT-99).
@Suppress("DEPRECATION")
@RunWith(AndroidJUnit4::class)
class SecureSettingsMigrationTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun newStoreXml() = File(File(context.applicationInfo.dataDir, "shared_prefs"), "secure_prefs_v2.xml")

    @Before
    fun startClean() = reset()

    @After
    fun cleanUp() = reset()

    private fun reset() {
        context.deleteSharedPreferences("secure_prefs")
        context.deleteSharedPreferences("secure_prefs_v2")
        SecureKeyProvider().deleteKey()
    }

    @Suppress("DEPRECATION")
    private fun writeLegacyStore(vararg entries: Pair<String, String>) {
        val prefs = EncryptedSharedPreferences.create(
            context,
            "secure_prefs",
            MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
        prefs.edit().apply { entries.forEach { (k, v) -> putString(k, v) } }.commit()
    }

    @Test
    fun freshInstallEncryptsValuesAtRest() {
        val settings = SecureSettingsFactory(context).create()
        settings.putString("passcode", "1234")
        settings.putString("auth_token", "tok-abc")

        assertEquals("1234", settings.getStringOrNull("passcode"))
        val onDisk = newStoreXml().readText()
        assertFalse("1234" in onDisk, "cleartext passcode must not survive on disk")
        assertFalse("tok-abc" in onDisk, "cleartext token must not survive on disk")
        assertTrue(SETTINGS_ENC_PREFIX_V2 in onDisk, "values should be marked v2 ciphertext")
    }

    @Test
    fun upgradeWithDataMigratesExistingSecrets() {
        writeLegacyStore("passcode" to "1234", "auth_token" to "tok-abc")

        val settings = SecureSettingsFactory(context).create()

        // Existing users keep their session across the upgrade.
        assertEquals("1234", settings.getStringOrNull("passcode"))
        assertEquals("tok-abc", settings.getStringOrNull("auth_token"))

        // The legacy store is retired, and the new store holds ciphertext, not cleartext.
        val legacy = File(File(context.applicationInfo.dataDir, "shared_prefs"), "secure_prefs.xml")
        assertFalse(legacy.exists(), "legacy EncryptedSharedPreferences file must be deleted after migration")
        val onDisk = newStoreXml().readText()
        assertFalse("1234" in onDisk && "tok-abc" in onDisk, "migrated values must be encrypted at rest")

        // And it survives the next launch, when nothing is legacy any more.
        assertEquals("1234", SecureSettingsFactory(context).create().getStringOrNull("passcode"))
    }

    @Test
    fun upgradeWithAnUnreadableLegacyFileDoesNotCrashAndDiscardsIt() {
        writeLegacyStore("passcode" to "1234")
        // Simulate a restored backup / reset Keystore: the master key that wrote the store is gone.
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            .deleteEntry(MasterKey.DEFAULT_MASTER_KEY_ALIAS)

        val settings = SecureSettingsFactory(context).create()

        // Unrecoverable data is discarded, not fatal — the store is empty but usable.
        assertNull(settings.getStringOrNull("passcode"))
        val legacy = File(File(context.applicationInfo.dataDir, "shared_prefs"), "secure_prefs.xml")
        assertFalse(legacy.exists(), "an unreadable legacy store must be deleted, not left to fail every launch")

        settings.putString("passcode", "5678")
        assertEquals("5678", settings.getStringOrNull("passcode"))
    }
}
