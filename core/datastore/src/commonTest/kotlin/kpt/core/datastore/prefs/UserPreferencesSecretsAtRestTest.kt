/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(ExperimentalSerializationApi::class, ExperimentalSettingsApi::class)

package kpt.core.datastore.prefs

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.serialization.encodeValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kpt.core.base.common.manager.DispatcherManager
import kpt.core.model.user.UserData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * KMPPT-102 (C1): the app-lock passcode and the signed-in identity never reach the PLAIN store.
 *
 * The plain store is unencrypted (SharedPreferences, NSUserDefaults, desktop prefs, localStorage).
 * Every preference write used to put the whole [UserData] there, passcode included, so the passcode
 * was readable on disk whatever the encrypted store did. These tests read what is actually stored,
 * key by key, rather than what the repository returns: a repository can return the right value while
 * the disk still holds the wrong one.
 */
class UserPreferencesSecretsAtRestTest {

    private val plain = MapSettings()
    private val secure = MapSettings()

    private val dispatchers = object : DispatcherManager {
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val main: MainCoroutineDispatcher = Dispatchers.Main
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        override val appScope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined)
    }

    // Each repo() gets a fresh vault over the same stores: what a restarted app sees.
    private fun repo() = UserPreferencesRepositoryImpl(plain, secure, dispatchers, testVault(secure))

    /** Every string value the store holds, whatever its key. */
    private fun MapSettings.storedStrings(): List<String> = keys.mapNotNull { getStringOrNull(it) }

    private val signedIn = UserData.DEFAULT.copy(
        activeUserId = "user-7731",
        passcode = "4711",
        isAuthenticated = true,
        isUnlocked = true,
    )

    @Test
    fun aPasscodeWriteNeverReachesThePlainStore() = runTest {
        val repo = repo()
        repo.setPasscode("9182")
        repo.setThemeBrand(UserData.DEFAULT.themeBrand) // any later preference write re-saves the record

        assertFalse("9182" in plain.storedStrings(), "passcode must not be on disk in the plain store")
        assertFalse("9182" in secure.storedStrings(), "nor in the encrypted store: the vault keeps no copy")
        assertEquals("", repo().userData.value.passcode, "the record carries no passcode, not even a hash")
        assertTrue(repo().verifyPasscode("9182"), "the vault, restarted, still checks it")
        assertFalse(repo().verifyPasscode("0000"))
    }

    @Test
    fun aLegacySingleStoreRecordIsMovedAndItsPasscodePurged() = runTest {
        // Before the split, everything lived in the plain store only.
        plain.encodeValue(key = USER_DATA_KEY, serializer = UserData.serializer(), value = signedIn)

        val repo = repo()
        val data = repo.userData.value

        assertEquals("user-7731", data.activeUserId)
        assertEquals("", data.passcode, "the old passcode is deleted, not kept")
        assertFalse(repo.hasPasscode, "the user sets a new one, which the vault holds")
        val onDisk = plain.storedStrings() + secure.storedStrings()
        assertFalse(onDisk.any { "4711" in it }, "the old passcode is gone from both stores")
        assertFalse("user-7731" in plain.storedStrings(), "the user id must be purged from the plain store")
    }

    @Test
    fun anUpgradedInstallLosesEveryStoredCopyOfThePasscode() = runTest {
        // What installs before KMPPT-102 hold: the record written to BOTH stores.
        plain.encodeValue(key = USER_DATA_KEY, serializer = UserData.serializer(), value = signedIn)
        secure.encodeValue(key = SECURE_DATA_KEY, serializer = UserData.serializer(), value = signedIn)

        repo()

        assertFalse(plain.storedStrings().any { "4711" in it }, "the plaintext copy must not survive the upgrade")
        assertFalse(secure.storedStrings().any { "4711" in it }, "nor the encrypted copy")
        assertFalse(repo().verifyPasscode("4711"), "only the vault checks passcodes now")
    }

    @Test
    fun aLostEncryptedStoreDoesNotResurrectSecretsFromThePlainStore() = runTest {
        repo().apply {
            setPasscode("9182")
            setIsAuthenticated(true)
        }
        secure.clear() // e.g. the Keystore key was reset and the encrypted file recreated empty

        val reloaded = repo()
        val data = reloaded.userData.value

        assertEquals(UserData.DEFAULT.passcode, data.passcode)
        assertFalse(data.isUnlocked, "a lost encrypted store must not leave the app unlocked")
        assertFalse(reloaded.hasPasscode, "the vault record went with the store; nothing to unlock")
    }
}
