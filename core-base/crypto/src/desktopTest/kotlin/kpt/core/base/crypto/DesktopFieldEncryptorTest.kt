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

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * KMPPT-102: desktop field encryption round-trips, fails closed, and keeps its key owner-only.
 *
 * Each test uses its own temporary key directory, so nothing touches the real one in the home
 * directory.
 */
class DesktopFieldEncryptorTest {

    private val dir: File = createTempDirectory("kpt-crypto-test").toFile()
    private val keys = SecureKeyProvider(dir)
    private val encryptor = FieldEncryptor(keys)

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    @Test
    fun roundTripsAndNeverReturnsThePlaintext() {
        val ciphertext = encryptor.encrypt("loan principal 250000")

        assertNotEquals("loan principal 250000", ciphertext)
        assertFalse("250000" in ciphertext)
        assertEquals("loan principal 250000", encryptor.decrypt(ciphertext))
        assertTrue(encryptor.isSupported)
    }

    @Test
    fun theSameValueEncryptsDifferentlyEachTime() {
        // A fresh IV per write: equal values must not be linkable on disk.
        assertNotEquals(encryptor.encrypt("same"), encryptor.encrypt("same"))
    }

    @Test
    fun anExistingKeyIsReusedNotReplaced() {
        val ciphertext = encryptor.encrypt("kept")

        // A new process: new provider and encryptor over the same key directory.
        val reopened = FieldEncryptor(SecureKeyProvider(dir))

        assertEquals("kept", reopened.decrypt(ciphertext))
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
        val failure = assertFailsWith<FieldDecryptException> { encryptor.decrypt(ciphertext) }
        assertEquals(DecryptFailure.KEY_MISSING, failure.reason)
    }

    @Test
    fun theKeyFileIsReadableByItsOwnerOnly() {
        encryptor.encrypt("x")
        val keyFile = File(dir, "field_key.bin").toPath()
        if ("posix" !in keyFile.fileSystem.supportedFileAttributeViews()) return // Windows CI

        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(keyFile)))
        assertEquals("rwx------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dir.toPath())))
    }
}
