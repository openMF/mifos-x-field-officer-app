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

import java.util.concurrent.TimeUnit
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * The OS credential store, where the desktop field key can live instead of a `0600` file (KMPPT-107
 * F2). The file keeps the key off backups and sync folders but not away from a process already
 * running as this user; the credential store is the OS's own protected home for it (macOS Keychain,
 * Linux Secret Service). It supersedes the file via a one-way migration in [SecureKeyProvider].
 *
 * It is OPT-IN: [SecureKeyProvider] uses a store only when one is passed to it, so the neutral
 * template's behaviour (the file) is unchanged. A fork enables it by constructing the provider with
 * [resolveDesktopSecretStore].
 *
 * Values are the raw key bytes, Base64-encoded for the string-oriented CLIs. Implementations shell out
 * to the platform tool rather than take a JNI/JNA dependency, and report [isAvailable] honestly so the
 * provider can fall back to the file when the tool is absent (headless Linux, Windows).
 */
interface DesktopSecretStore {
    /** Whether this store can be used on the current machine right now. */
    fun isAvailable(): Boolean

    /** The stored bytes for [account], or null if none (or on any failure — the caller falls back). */
    fun get(account: String): ByteArray?

    /** Stores [value] under [account], replacing any existing entry. Returns whether it succeeded. */
    fun put(account: String, value: ByteArray): Boolean

    /** Removes [account]. Best-effort; a missing entry is success. */
    fun delete(account: String)
}

/**
 * The credential store for this OS, or null when none is usable (so the caller keeps the file):
 * macOS → Keychain (`security`), Linux → Secret Service (`secret-tool`), Windows → null until a DPAPI
 * backend lands (it needs native interop, tracked as the remaining F2 work).
 */
fun resolveDesktopSecretStore(): DesktopSecretStore? {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    return when {
        "mac" in os -> MacosKeychainStore().takeIf { it.isAvailable() }
        "nux" in os || "nix" in os -> LinuxSecretToolStore().takeIf { it.isAvailable() }
        else -> null
    }
}

/** Service name the entries are filed under, so they are identifiable in the OS store. */
internal const val SECRET_STORE_SERVICE = "org.openMF.kmp-project-template.secure"

/** macOS Keychain generic passwords via the `security` CLI. */
@OptIn(ExperimentalEncodingApi::class)
internal class MacosKeychainStore(
    private val service: String = SECRET_STORE_SERVICE,
    private val runner: CommandRunner = ProcessCommandRunner,
) : DesktopSecretStore {

    override fun isAvailable(): Boolean = runner.run(listOf("/usr/bin/which", "security")).exitCode == 0

    override fun get(account: String): ByteArray? {
        val result = runner.run(
            listOf("security", "find-generic-password", "-a", account, "-s", service, "-w"),
        )
        if (result.exitCode != 0) return null
        return runCatching { Base64.decode(result.stdout.trim()) }.getOrNull()
    }

    override fun put(account: String, value: ByteArray): Boolean = runner.run(
        // -U updates in place if the item already exists; the value is Base64 (the CLI is text-only).
        listOf(
            "security", "add-generic-password", "-U",
            "-a", account, "-s", service, "-w", Base64.encode(value),
        ),
    ).exitCode == 0

    override fun delete(account: String) {
        runner.run(listOf("security", "delete-generic-password", "-a", account, "-s", service))
    }
}

/** Linux Secret Service (GNOME Keyring / KWallet) via the `secret-tool` CLI. */
@OptIn(ExperimentalEncodingApi::class)
internal class LinuxSecretToolStore(
    private val service: String = SECRET_STORE_SERVICE,
    private val runner: CommandRunner = ProcessCommandRunner,
) : DesktopSecretStore {

    override fun isAvailable(): Boolean = runner.run(listOf("which", "secret-tool")).exitCode == 0

    override fun get(account: String): ByteArray? {
        val result = runner.run(listOf("secret-tool", "lookup", "service", service, "account", account))
        if (result.exitCode != 0 || result.stdout.isBlank()) return null
        return runCatching { Base64.decode(result.stdout.trim()) }.getOrNull()
    }

    override fun put(account: String, value: ByteArray): Boolean = runner.run(
        listOf("secret-tool", "store", "--label=App Toolkit field key", "service", service, "account", account),
        stdin = Base64.encode(value),
    ).exitCode == 0

    override fun delete(account: String) {
        runner.run(listOf("secret-tool", "clear", "service", service, "account", account))
    }
}

/** A shell-out boundary, so stores can be unit-tested with a fake instead of the real OS tool. */
internal interface CommandRunner {
    fun run(command: List<String>, stdin: String? = null): CommandResult
}

/** The captured outcome of a command — [stdout] stays inside the process, never logged. */
internal data class CommandResult(val exitCode: Int, val stdout: String)

/** Runs commands with [ProcessBuilder], feeding [stdin] when given and capturing stdout. */
internal object ProcessCommandRunner : CommandRunner {
    private const val TIMEOUT_SECONDS = 10L

    override fun run(command: List<String>, stdin: String?): CommandResult = runCatching {
        val process = ProcessBuilder(command).redirectErrorStream(false).start()
        stdin?.let { process.outputStream.use { os -> os.write(it.encodeToByteArray()) } }
        val output = process.inputStream.bufferedReader().use { it.readText() }
        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            return CommandResult(exitCode = -1, stdout = "")
        }
        CommandResult(exitCode = process.exitValue(), stdout = output)
    }.getOrElse { CommandResult(exitCode = -1, stdout = "") }
}
