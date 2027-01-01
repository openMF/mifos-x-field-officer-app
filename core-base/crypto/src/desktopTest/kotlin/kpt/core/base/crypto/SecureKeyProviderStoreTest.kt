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
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * KMPPT-107 F2 — [SecureKeyProvider]'s OS-credential-store resolution, against an in-memory
 * [DesktopSecretStore] fake so the logic (store-first, one-way file -> store migration, safe
 * fallbacks) is proven deterministically on every platform. The real macOS Keychain backend is
 * round-tripped separately in MacosKeychainStoreTest.
 */
class SecureKeyProviderStoreTest {

    private val dir: File = File.createTempFile("kpt-keyprov-", "").also {
        it.delete()
        it.mkdirs()
    }
    private val keyFile get() = File(dir, "field_key.bin")

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    @Test
    fun `a store-backed provider creates the key in the store, not on disk`() {
        val store = FakeSecretStore()
        val key = SecureKeyProvider(dir, store).getOrCreateKeyBytes()

        assertContentEquals(key, store.map["field-key"], "the new key lives in the store")
        assertFalse(keyFile.exists(), "no key file is written when a store is used")
        assertContentEquals(key, SecureKeyProvider(dir, store).existingKeyBytes(), "and it is read back stably")
    }

    @Test
    fun `an existing file key is migrated into the store and the file is shredded`() {
        val fileKey = SecureKeyProvider(dir).getOrCreateKeyBytes() // file-only provider seeds a legacy key
        assertTrue(keyFile.exists(), "precondition: a legacy file key exists")

        val store = FakeSecretStore()
        val migrated = SecureKeyProvider(dir, store).existingKeyBytes()

        assertContentEquals(fileKey, migrated, "the same key is returned")
        assertContentEquals(fileKey, store.map["field-key"], "and it now lives in the store")
        assertFalse(keyFile.exists(), "the plaintext key file is shredded after a verified migration")
    }

    @Test
    fun `migration keeps the file when the store write fails`() {
        SecureKeyProvider(dir).getOrCreateKeyBytes()
        val store = FakeSecretStore(putSucceeds = false)

        assertTrue(SecureKeyProvider(dir, store).existingKeyBytes() != null, "the file key is still returned")
        assertTrue(keyFile.exists(), "a failed store write must not lose the key — the file stays")
        assertNull(store.map["field-key"], "nothing landed in the store")
    }

    @Test
    fun `with no store the provider is file-only, unchanged`() {
        val key = SecureKeyProvider(dir).getOrCreateKeyBytes()
        assertTrue(keyFile.exists(), "the key file is written")
        assertContentEquals(key, SecureKeyProvider(dir).existingKeyBytes())
    }

    @Test
    fun `deleteKey clears both the store and the file`() {
        val store = FakeSecretStore()
        SecureKeyProvider(dir).getOrCreateKeyBytes() // legacy file
        store.map["field-key"] = ByteArray(32) { 9 } // and a store entry

        SecureKeyProvider(dir, store).deleteKey()

        assertNull(store.map["field-key"], "store entry removed")
        assertFalse(keyFile.exists(), "key file removed")
    }

    private class FakeSecretStore(private val putSucceeds: Boolean = true) : DesktopSecretStore {
        val map = mutableMapOf<String, ByteArray>()
        override fun isAvailable() = true
        override fun get(account: String): ByteArray? = map[account]?.copyOf()
        override fun put(account: String, value: ByteArray): Boolean {
            if (!putSucceeds) return false
            map[account] = value.copyOf()
            return true
        }

        override fun delete(account: String) {
            map.remove(account)
        }
    }
}
