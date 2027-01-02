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
 * Owns the field-encryption key in the platform's key store. The key never leaves this class.
 *
 * There is deliberately no accessor for the key's bytes. It used to expose `getKey(): ByteArray?`,
 * which an Android Keystore key cannot honour (hardware-backed keys are non-exportable, so `encoded`
 * is null) — every Android encrypt threw and the caller stored plaintext instead (KMPPT-102). Each
 * platform's [FieldEncryptor] reaches the key through an `internal` member of its own actual.
 *
 * - Android: Android Keystore, non-exportable
 * - iOS: Keychain, `AfterFirstUnlockThisDeviceOnly` (never in backups, never migrated to another device)
 * - Desktop: a key file under the user's home directory, owner-only permissions
 * - Web: no persistent key; [FieldEncryptor.isSupported] is false there
 *
 * A key is created only when none exists. A key that exists but cannot be read right now (iOS before
 * first unlock) is an error, never a reason to create a new one — replacing it would make every
 * value written under the old key unreadable.
 */
expect class SecureKeyProvider {
    /** True if the key exists in the platform key store. */
    fun hasKey(): Boolean

    /** Deletes the key, making every value encrypted under it permanently unreadable. */
    fun deleteKey()
}
