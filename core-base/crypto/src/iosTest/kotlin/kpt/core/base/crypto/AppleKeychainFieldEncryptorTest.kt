/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.crypto

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * KMPPT-102 (C5), against the real Keychain on the iOS simulator.
 *
 * The provider used to delete and regenerate the key on ANY Keychain read failure, so one failed read
 * destroyed every value written before it. These pin the behaviour that replaced it: the key is created
 * once, reused by every later instance, and only an explicit delete makes old data unreadable.
 *
 * Ignored in the default `iosSimulatorArm64Test` run: Kotlin/Native runs tests as a bare process, which
 * the Keychain refuses with `errSecNotAvailable`. Run it from a hosted runner (an app or XCTest bundle);
 * KMPPT-102 verified the same checks inside the iOS app on a simulator.
 */
@Ignore // Needs an app host: a Kotlin/Native test process gets errSecNotAvailable (-25291) from the Keychain.
class AppleKeychainFieldEncryptorTest {

    private val keys = SecureKeyProvider()
    private val encryptor = FieldEncryptor(keys)

    @BeforeTest
    fun startClean() = keys.deleteKey()

    @AfterTest
    fun cleanUp() = keys.deleteKey()

    @Test
    fun roundTripsUnderAKeychainKey() {
        val ciphertext = encryptor.encrypt("loan principal 250000")

        assertTrue(keys.hasKey())
        assertNotEquals("loan principal 250000", ciphertext)
        assertFalse("250000" in ciphertext)
        assertEquals("loan principal 250000", encryptor.decrypt(ciphertext))
    }

    @Test
    fun anExistingKeyIsReusedNeverReplaced() {
        val ciphertext = encryptor.encrypt("kept")
        val firstKey = keys.existingKeyBytes()

        // Every later instance — a new launch, a background task — must find and reuse the same key.
        val again = FieldEncryptor(SecureKeyProvider())
        again.encrypt("another write")

        assertEquals(firstKey?.toList(), SecureKeyProvider().existingKeyBytes()?.toList())
        assertEquals("kept", again.decrypt(ciphertext))
    }

    @Test
    fun deletingTheKeyMakesEarlierDataUnreadable() {
        val ciphertext = encryptor.encrypt("secret")
        keys.deleteKey()

        assertFalse(keys.hasKey())
        assertFailsWith<IllegalStateException> { encryptor.decrypt(ciphertext) }
    }
}
