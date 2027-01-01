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
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * KMPPT-107 F2 — the REAL macOS Keychain backend via the `security` CLI, proving a 32-byte key
 * round-trips through add -> find -> delete. Skips on any non-macOS host (where `security` is absent),
 * uses a unique throwaway service name, and clears the entry afterwards so the login keychain is left
 * exactly as it was.
 */
class MacosKeychainStoreTest {

    private val service = "org.openMF.kmp-project-template.test.${System.nanoTime()}"
    private val store = MacosKeychainStore(service = service)
    private val account = "field-key"

    @AfterTest
    fun cleanUp() {
        if (store.isAvailable()) store.delete(account)
    }

    @Test
    fun `a key round-trips through the real macOS keychain`() {
        if (!store.isAvailable()) return // not macOS — covered by SecureKeyProviderStoreTest's fake

        val key = ByteArray(32) { (it * 5 + 2).toByte() }
        assertTrue(store.put(account, key), "security add-generic-password should succeed")
        assertContentEquals(key, store.get(account), "the exact bytes come back out of the keychain")

        store.delete(account)
        assertNull(store.get(account), "the entry is gone after delete")
    }
}
