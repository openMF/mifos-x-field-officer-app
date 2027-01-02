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
 * Web — holds no key. [FieldEncryptor] is unsupported on web, and the real web key is the
 * non-extractable `CryptoKey` that [WebSecureCrypto] keeps in IndexedDB.
 */
actual class SecureKeyProvider {

    /** Web has no synchronous key. */
    actual fun hasKey(): Boolean = false

    /** Nothing to delete; [WebSecureCrypto] owns the web key. */
    actual fun deleteKey() = Unit
}
