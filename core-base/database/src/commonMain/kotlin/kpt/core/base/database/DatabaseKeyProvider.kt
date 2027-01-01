/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.database

/**
 * Supplies the 32-byte key the SQLCipher (Sealite) driver opens the database under (KMPPT-107).
 *
 * This is the SEAM, and it is OPT-IN. The template-owned `platformDatabaseModule<T>` resolves it from
 * Koin with `getOrNull()`:
 * - **not bound** → the database opens on the plaintext `BundledSQLiteDriver`, exactly as before. The
 *   neutral template ships no binding, so its behaviour is unchanged.
 * - **bound** → the database opens on a SQLCipher driver keyed by [key]. A fork turns encryption on by
 *   binding one (the stock binding in `core/data` keys it off the `SecureVault` data key), with no edit
 *   to any platform builder.
 *
 * [key] is `suspend` on purpose: the real implementation reads the key from the `SecureVault`, whose
 * state is mutex-guarded. The platform builders live on the JVM/native, where they bridge this to the
 * synchronous Room `build()` with `runBlocking` — so `commonMain` never needs a blocking primitive.
 *
 * ### Fork contract for app-lock
 * When a fork puts the vault in credential mode (an app-lock passcode), [key] throws
 * `VaultLockedException` while the vault is locked. The database singleton is lazy, so this only fires
 * if something reads the database before the user unlocks — which is the fork's gate to get right (open
 * the unlock screen first). The neutral template has no credential, so its key is always available and
 * the database opens at startup as it always has, just encrypted once a binding is present.
 *
 * Web (js/wasmJs) has no Sealite target, so its builder ignores any binding — see KMPPT-107 F3.
 */
fun interface DatabaseKeyProvider {
    /** The install's 32-byte data key. The caller owns the returned array and zeroes it after use. */
    suspend fun key(): ByteArray
}
