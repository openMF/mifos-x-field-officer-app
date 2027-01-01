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

import com.russhwolf.settings.MapSettings
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Reversible stand-in for AES-GCM that also binds the AAD, so "wrong slot fails" and "cleartext is
 * gone" assertions pass or fail for the right reason. Base64 (not `reversed()`) so the plaintext
 * never survives verbatim; the [aad] is folded in and checked on decrypt.
 */
@OptIn(ExperimentalEncodingApi::class)
private class FakeValueCipher : SettingsValueCipher {
    override fun encrypt(plaintext: String, aad: String): String =
        Base64.encode("$aad\u0000$plaintext".encodeToByteArray())

    override fun decrypt(ciphertext: String, aad: String): String {
        val decoded = Base64.decode(ciphertext).decodeToString()
        val sep = decoded.indexOf('\u0000')
        require(sep >= 0 && decoded.substring(0, sep) == aad) { "AAD mismatch" }
        return decoded.substring(sep + 1)
    }
}

class EncryptingSettingsTest {

    private fun newStore(backing: MapSettings = MapSettings()) =
        backing to EncryptingSettings(backing, FakeValueCipher())

    @Test
    fun values_are_encrypted_at_rest() {
        val (backing, settings) = newStore()
        settings.putString("passcode", "1234")

        val stored = backing.getStringOrNull("passcode")
        assertTrue(stored != null && stored.startsWith(SETTINGS_ENC_PREFIX_V2), "value should be v2 ciphertext")
        assertFalse("1234" in stored, "cleartext passcode must not survive in the backing store")
        assertEquals("1234", settings.getStringOrNull("passcode"))
    }

    @Test
    fun all_typed_accessors_round_trip() {
        val (_, settings) = newStore()
        settings.putInt("i", 42)
        settings.putLong("l", 9_000_000_000L)
        settings.putFloat("f", 1.5f)
        settings.putDouble("d", 2.5)
        settings.putBoolean("b", true)
        settings.putString("s", "hello")

        assertEquals(42, settings.getInt("i", -1))
        assertEquals(9_000_000_000L, settings.getLong("l", -1))
        assertEquals(1.5f, settings.getFloat("f", -1f))
        assertEquals(2.5, settings.getDouble("d", -1.0))
        assertEquals(true, settings.getBoolean("b", false))
        assertEquals("hello", settings.getString("s", ""))
    }

    @Test
    fun a_value_bound_to_one_key_cannot_be_read_from_another() {
        val (backing, settings) = newStore()
        settings.putString("auth_token", "tok-abc")

        // Copy the ciphertext verbatim to a different key. AAD = key, so it must not decrypt there.
        backing.putString("other", backing.getStringOrNull("auth_token")!!)
        assertNull(settings.getStringOrNull("other"))
        // The original still reads under its own key.
        assertEquals("tok-abc", settings.getStringOrNull("auth_token"))
    }

    @Test
    fun a_corrupt_or_foreign_value_is_dropped_without_taking_its_siblings() {
        val (backing, settings) = newStore()
        settings.putString("passcode", "1234")
        settings.putString("auth_token", "tok-abc")

        // Undecryptable v2 ciphertext (rotated/cleared key or corruption).
        backing.putString("passcode", SETTINGS_ENC_PREFIX_V2 + "not-valid-base64-@@@")
        assertNull(settings.getStringOrNull("passcode"))
        assertEquals("tok-abc", settings.getStringOrNull("auth_token"))

        // An unprefixed value (no v2 marker) is never read as plaintext.
        backing.putString("leaked", "plaintext-secret")
        assertNull(settings.getStringOrNull("leaked"))
    }

    @Test
    fun keys_remove_and_clear_operate_on_clear_key_names() {
        val (_, settings) = newStore()
        settings.putString("a", "x")
        settings.putString("b", "y")

        assertTrue(settings.hasKey("a"))
        assertEquals(setOf("a", "b"), settings.keys)
        assertEquals(2, settings.size)

        settings.remove("a")
        assertFalse(settings.hasKey("a"))
        assertEquals("y", settings.getStringOrNull("b"))

        settings.clear()
        assertEquals(0, settings.size)
    }

    @Test
    fun missing_keys_return_the_default() {
        val (_, settings) = newStore()
        assertNull(settings.getStringOrNull("absent"))
        assertEquals(7, settings.getInt("absent", 7))
        assertEquals("fallback", settings.getString("absent", "fallback"))
    }
}
