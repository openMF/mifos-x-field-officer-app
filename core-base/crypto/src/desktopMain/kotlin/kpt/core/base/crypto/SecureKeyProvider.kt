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

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.PosixFilePermission
import java.nio.file.attribute.PosixFilePermissions
import java.security.SecureRandom as JSecureRandom

private const val KEY_SIZE_BYTES = 32

/** Account the field key is filed under in the OS credential store (when one is used). */
private const val KEY_ACCOUNT = "field-key"

/**
 * Desktop — a 256-bit field-encryption key, kept either in the OS credential store or, by default, in
 * a file readable by its owner only (`0600`, in a `0700` directory).
 *
 * The file keeps the key out of backups, sync folders and other local accounts, but not away from a
 * process already running as this user. Passing a [DesktopSecretStore] ([resolveDesktopSecretStore])
 * moves the key into the OS's own protected store (macOS Keychain, Linux Secret Service) instead
 * (KMPPT-107 F2) — this is OPT-IN, so the neutral template keeps the file and its behaviour is
 * unchanged. When a store is supplied and a file key already exists, it is migrated into the store
 * once and the file is shredded, but only after the store is confirmed to round-trip it — so a key is
 * never lost to a half-done move.
 *
 * The directory keeps its historical name so existing installs keep decrypting their settings.
 *
 * @param dir where the key file lives. Tests pass a temporary directory.
 * @param secretStore the OS credential store to prefer, or null (default) to use the file only.
 */
actual class SecureKeyProvider(
    private val dir: File = File(System.getProperty("user.home"), ".kpt-secure"),
    private val secretStore: DesktopSecretStore? = null,
) {
    private val keyFile: File get() = File(dir, "field_key.bin")

    /** `hasKey` on Desktop — whether a key exists in the store (if used) or the file. */
    actual fun hasKey(): Boolean = secretStore?.get(KEY_ACCOUNT) != null || keyFile.exists()

    /** `deleteKey` on Desktop — removes it from the store (if used) and overwrites+deletes the file. */
    actual fun deleteKey() {
        secretStore?.delete(KEY_ACCOUNT)
        val file = keyFile
        if (!file.exists()) return
        runCatching { file.writeBytes(ByteArray(file.length().toInt())) }.onFailure { } // best-effort overwrite
        check(file.delete() || !file.exists()) { "Could not delete the encryption key at $file" }
    }

    /** The key bytes, or null if none exists yet. Prefers the store, migrating an existing file key in. */
    internal fun existingKeyBytes(): ByteArray? {
        val store = secretStore ?: return fileKeyBytes()
        // Prefer the store; otherwise migrate an existing file key into it, once.
        return store.get(KEY_ACCOUNT)?.validated()
            ?: fileKeyBytes()?.let { migrateFileToStore(store, it) }
    }

    /** The key, created on first use. Never replaces an existing key. */
    internal fun getOrCreateKeyBytes(): ByteArray = existingKeyBytes() ?: create()

    private fun create(): ByteArray {
        val key = ByteArray(KEY_SIZE_BYTES).also { JSecureRandom().nextBytes(it) }
        // Prefer the store; fall back to the file so key creation never fails outright.
        if (secretStore?.put(KEY_ACCOUNT, key) == true) return key
        writeKeyFile(key)
        return key
    }

    /** Move a file-held key into the store, then shred the file — but only once the store round-trips it. */
    private fun migrateFileToStore(store: DesktopSecretStore, fromFile: ByteArray): ByteArray {
        if (store.put(KEY_ACCOUNT, fromFile) && store.get(KEY_ACCOUNT)?.contentEquals(fromFile) == true) {
            shredKeyFile()
        }
        return fromFile
    }

    private fun fileKeyBytes(): ByteArray? {
        val file = keyFile
        if (!file.exists()) return null
        restrictToOwner(file)
        return file.readBytes().validated()
    }

    private fun ByteArray.validated(): ByteArray = also {
        check(it.size == KEY_SIZE_BYTES) { "Encryption key is corrupt" }
    }

    private fun shredKeyFile() {
        val file = keyFile
        if (!file.exists()) return
        runCatching { file.writeBytes(ByteArray(file.length().toInt())) }.onFailure { } // best-effort overwrite
        file.delete()
    }

    private fun writeKeyFile(key: ByteArray) {
        dir.mkdirs()
        restrictToOwner(dir, directory = true)
        val path = keyFile.toPath()
        if (supportsPosix(path.parent)) {
            Files.createFile(path, PosixFilePermissions.asFileAttribute(OWNER_FILE))
            Files.write(path, key, StandardOpenOption.WRITE)
        } else {
            Files.write(path, key, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
            restrictToOwner(keyFile)
        }
    }

    private fun restrictToOwner(file: File, directory: Boolean = false) {
        val path = file.toPath()
        if (supportsPosix(path)) {
            Files.setPosixFilePermissions(path, if (directory) OWNER_DIR else OWNER_FILE)
        } else {
            // Windows: no POSIX bits. Drop access for everyone, then grant it back to the owner only.
            file.setReadable(false, false)
            file.setWritable(false, false)
            file.setReadable(true, true)
            file.setWritable(true, true)
            if (directory) {
                file.setExecutable(false, false)
                file.setExecutable(true, true)
            }
        }
    }

    private fun supportsPosix(path: java.nio.file.Path): Boolean =
        runCatching { "posix" in path.fileSystem.supportedFileAttributeViews() }.getOrDefault(false)

    private companion object {
        val OWNER_FILE: Set<PosixFilePermission> = PosixFilePermissions.fromString("rw-------")
        val OWNER_DIR: Set<PosixFilePermission> = PosixFilePermissions.fromString("rwx------")
    }
}
