/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.crypto

import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * KMPPT-107 — the authenticated-field-crypto contract on the desktop (javax AES-GCM) actual: the v2
 * envelope round-trips, the version byte is present, a tamper fails, and — the acceptance criterion —
 * a value bound to one key (AAD) fails to decrypt under another key.
 */
class FieldEncryptorAadTest {

    private val encryptor = FieldEncryptor(SecureKeyProvider())

    @Test
    fun v2_round_trips_with_matching_aad() {
        val cipher = encryptor.encrypt("passcode-1234", aad = "user.passcode")
        assertEquals("passcode-1234", encryptor.decrypt(cipher, aad = "user.passcode"))
    }

    @Test
    fun ciphertext_is_a_v2_envelope() {
        val raw = Base64.getDecoder().decode(encryptor.encrypt("x", aad = "k"))
        assertEquals(ENVELOPE_V2, raw[0], "a v2 ciphertext starts with the version byte")
    }

    @Test
    fun a_value_moved_to_another_key_fails_to_decrypt() {
        val cipher = encryptor.encrypt("secret", aad = "loan.123")
        val failure = assertFailsWith<FieldDecryptException> {
            encryptor.decrypt(cipher, aad = "loan.456")
        }
        assertEquals(DecryptFailure.TAMPERED_OR_WRONG_CONTEXT, failure.reason)
    }

    @Test
    fun a_tampered_ciphertext_fails_to_decrypt() {
        val cipher = encryptor.encrypt("secret", aad = "k")
        val raw = Base64.getDecoder().decode(cipher)
        raw[raw.size - 1] = (raw[raw.size - 1] + 1).toByte() // flip a bit in the GCM tag
        val tampered = Base64.getEncoder().encodeToString(raw)
        assertFailsWith<FieldDecryptException> { encryptor.decrypt(tampered, aad = "k") }
    }
}
