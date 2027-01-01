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

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * KMPPT-102 (C2), on a real Android Keystore.
 *
 * Before the fix every [FieldEncryptor.encrypt] here threw: a Keystore key is non-exportable, so
 * `secretKey.encoded` is null, and the provider tried to return those bytes. Its caller caught the
 * exception and stored plaintext, so every "encrypted" column on Android was plaintext. Only a device
 * has a Keystore; a host test cannot catch this class of bug.
 */
@RunWith(AndroidJUnit4::class)
class AndroidKeystoreFieldEncryptorTest {

    private val keys = SecureKeyProvider()
    private val encryptor = FieldEncryptor(keys)

    @Before
    fun startClean() = keys.deleteKey()

    @After
    fun cleanUp() = keys.deleteKey()

    @Test
    fun roundTripsUnderAHardwareKeystoreKey() {
        val ciphertext = encryptor.encrypt("loan principal 250000")

        assertTrue(keys.hasKey())
        assertNotEquals("loan principal 250000", ciphertext)
        assertFalse("250000" in ciphertext)
        assertEquals("loan principal 250000", encryptor.decrypt(ciphertext))
    }

    @Test
    fun theKeyIsNeverExportable() {
        encryptor.encrypt("x")
        // The property the old code depended on: a Keystore key has no readable bytes.
        assertNull(keys.existingKey()?.encoded)
    }

    @Test
    fun anExistingKeyIsReusedAcrossInstances() {
        val ciphertext = encryptor.encrypt("kept")
        assertEquals("kept", FieldEncryptor(SecureKeyProvider()).decrypt(ciphertext))
    }

    @Test
    fun alteredCiphertextIsRejected() {
        val bytes = encryptor.encrypt("amount=100".encodeToByteArray())
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 1).toByte()
        assertFailsWith<Exception> { encryptor.decrypt(bytes) }
    }

    @Test
    fun deletingTheKeyMakesEarlierDataUnreadable() {
        val ciphertext = encryptor.encrypt("secret")
        keys.deleteKey()

        assertFalse(keys.hasKey())
        assertFailsWith<SecurityException> { encryptor.decrypt(ciphertext) }
    }
}
