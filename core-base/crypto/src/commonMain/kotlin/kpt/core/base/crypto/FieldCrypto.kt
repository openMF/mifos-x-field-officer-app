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

/**
 * The shared constants and failure types for [FieldEncryptor]. They live in their own file so the
 * common `FieldEncryptor.kt` holds ONLY the `expect class` — a top-level member there would compile
 * to a `FieldEncryptorKt` JVM file-class that collides with the android/desktop actuals' own.
 */

/** The empty AAD — the default when a caller binds no context to the ciphertext. */
val EMPTY_AAD: ByteArray = ByteArray(0)

/**
 * Envelope version byte that PREFIXES every [FieldEncryptor] v2 ciphertext: `[0x02][iv:12][ct||tag]`,
 * authenticated AES-256-GCM. The byte lets [FieldEncryptor.decrypt] reject a blob that is not a v2
 * envelope; migration of the pre-version `v1` format is driven by the store's own `kpt.enc.v1:` /
 * `kpt.enc.v2:` prefix (core-base/datastore), which routes v1 reads to [FieldEncryptor.decryptLegacyV1].
 */
const val ENVELOPE_V2: Byte = 0x02

/** The 12-byte IV length AES-GCM uses. */
const val GCM_IV_LENGTH: Int = 12

/** Why a [FieldEncryptor.decrypt] failed — surfaced to the store layer instead of an empty value. */
enum class DecryptFailure {
    /** The GCM tag did not verify: the bytes were altered, OR the AAD (e.g. the key/row) did not match. */
    TAMPERED_OR_WRONG_CONTEXT,

    /** The key that encrypted this value is gone (wiped / re-installed) — the data is unrecoverable. */
    KEY_MISSING,

    /** The bytes are not a valid v2 envelope (wrong version byte / too short). */
    BAD_FORMAT,
}

/**
 * A decrypt failed for a KNOWN reason. Thrown by [FieldEncryptor.decrypt] so the store layer can tell
 * a tamper/wrong-context (fail loudly) from a missing key (unrecoverable) from a bad format — instead
 * of the old `runCatching { … }` that turned every failure into an empty value (audit M8/M9).
 *
 * @property reason the typed cause of the failure, for the store layer to act on.
 */
class FieldDecryptException(
    val reason: DecryptFailure,
    cause: Throwable? = null,
) : Exception("field decrypt failed: $reason", cause)
