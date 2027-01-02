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

import com.russhwolf.settings.PropertiesSettings
import com.russhwolf.settings.Settings
import kpt.core.base.crypto.FieldEncryptor
import kpt.core.base.crypto.SecureKeyProvider
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Legacy v1 ciphertext (AES-GCM, no AAD, no version byte) — migrated to [ENC_PREFIX_V2] on next write. */
private const val ENC_PREFIX_V1 = "kpt.enc.v1:"

/**
 * v2 ciphertext: authenticated AES-GCM with AAD = the property NAME (KMPPT-107), so a value moved to
 * another key fails to decrypt. Its ABSENCE (and no v1 prefix) marks a pre-encryption cleartext value.
 */
private const val ENC_PREFIX_V2 = "kpt.enc.v2:"

/**
 * Desktop secure settings — every VALUE is AES-GCM encrypted at rest, with a one-time in-place
 * upgrade for stores written before encryption existed.
 *
 * This file previously claimed to be "an AES-encrypted properties file" while writing plain
 * `Properties`: the passcode and auth token sat in `~/.kpt-secure/secure_settings.properties` in
 * cleartext, under a type named `secureSettings`, with a KDoc asserting encryption that did not
 * exist. The claim was the dangerous part — a reader had no reason to look.
 *
 * Encryption reuses [FieldEncryptor] (AES-GCM, BouncyCastle) with the key from [SecureKeyProvider],
 * rather than a second crypto path. VALUES are encrypted; KEY NAMES stay clear so the file stays
 * debuggable and `PropertiesSettings` can index it.
 *
 * ## Why the prefix
 * Ciphertext here is Base64 and legacy cleartext is arbitrary JSON, so "did this decrypt?" cannot
 * distinguish a pre-encryption value from a corrupt one — an earlier cut of this class dropped both,
 * which silently signed every existing desktop user out. [ENC_PREFIX] makes the format
 * self-describing: prefixed means ciphertext (a decrypt failure is then genuinely corrupt or a
 * rotated key, and dropping it is right), unprefixed means legacy cleartext, which is read as-is and
 * re-encrypted. No secret is lost and no guess is made.
 *
 * The upgrade is eager: if any legacy value is present the whole file is rewritten encrypted on
 * first load, so the cleartext window is one launch rather than "until that preference is next
 * written". The rewrite goes through a temp file and an atomic move, because it is rewriting the
 * only copy of the user's secrets and a crash mid-write would destroy them.
 *
 * ## Threat model — read this before relying on it
 * The key lives in `~/.kpt-secure/field_key.bin`, protected by filesystem permissions alone. This
 * defends against casual disclosure — backups, sync folders, support bundles — and NOT against an
 * attacker who can already read arbitrary files as this user, since they can read the key too.
 * Genuine protection needs the OS credential store (macOS Keychain / Linux libsecret / Windows
 * DPAPI), which is the deferred Phase 4 (T18) work. A real limitation, stated rather than implied.
 */
actual class SecureSettingsFactory {
    private val secureDir: File by lazy {
        File(System.getProperty("user.home"), ".kpt-secure").apply { mkdirs() }
    }
    private val secureFile: File by lazy { File(secureDir, "secure_settings.properties") }
    private val encryptor: FieldEncryptor by lazy { FieldEncryptor(SecureKeyProvider()) }

    /** `create` on Desktop (JVM). */
    actual fun create(): Settings {
        val onDisk = Properties()
        if (secureFile.exists()) {
            secureFile.inputStream().use { onDisk.load(it) }
        }

        val plain = Properties()
        var needsUpgrade = false
        onDisk.stringPropertyNames().forEach { name ->
            val stored = onDisk.getProperty(name) ?: return@forEach
            when {
                stored.startsWith(ENC_PREFIX_V2) -> {
                    // v2 ciphertext, bound to this KEY via AAD. A failure is a rotated key, corruption,
                    // or a value carried over from another key — all cases where dropping beats returning it.
                    runCatching { encryptor.decrypt(stored.removePrefix(ENC_PREFIX_V2), aad = name) }
                        .getOrNull()?.let { plain.setProperty(name, it) }
                }

                stored.startsWith(ENC_PREFIX_V1) -> {
                    // Legacy v1 (no AAD): read via the migration path, then re-encrypt as v2 below.
                    runCatching { encryptor.decryptLegacyV1(stored.removePrefix(ENC_PREFIX_V1)) }
                        .getOrNull()?.let {
                            plain.setProperty(name, it)
                            needsUpgrade = true
                        }
                }

                else -> {
                    // Unprefixed => written before encryption existed. Keep it, do not drop it.
                    plain.setProperty(name, stored)
                    needsUpgrade = true
                }
            }
        }

        if (needsUpgrade) persist(plain)

        return PropertiesSettings(plain) { updated -> persist(updated) }
    }

    /** Encrypt every value and replace the file atomically. */
    private fun persist(values: Properties) {
        val encrypted = Properties()
        values.stringPropertyNames().forEach { name ->
            values.getProperty(name)?.let {
                encrypted.setProperty(name, ENC_PREFIX_V2 + encryptor.encrypt(it, aad = name))
            }
        }
        secureDir.mkdirs()
        val tmp = File(secureDir, "secure_settings.properties.tmp")
        tmp.outputStream().use { encrypted.store(it, "AES-GCM encrypted — do not hand-edit") }
        restrictToOwner(tmp)
        runCatching {
            Files.move(
                tmp.toPath(),
                secureFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        }.onFailure {
            // Filesystems without atomic move (some network mounts) — fall back to a plain replace.
            Files.move(tmp.toPath(), secureFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        restrictToOwner(secureFile)
    }

    /** Best-effort owner-only. POSIX-dependent, so it is a hardening step and not the defence. */
    private fun restrictToOwner(file: File) {
        runCatching {
            file.setReadable(false, false)
            file.setWritable(false, false)
            file.setReadable(true, true)
            file.setWritable(true, true)
        }.onFailure { } // best-effort POSIX hardening; a SecurityManager denial is tolerated
    }
}
