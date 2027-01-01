/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kpt.core.base.crypto.pbkdf2DefaultIterations
import kpt.core.base.crypto.pbkdf2HmacSha256
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private const val KEY_BYTES = 32
private const val SALT_BYTES = 16
private val CHECK_LABEL = "kpt.vault.check.v1".encodeToByteArray()

/**
 * Holds the app's data key: one random 256-bit key per install, which local data is encrypted under
 * (the database adopts it in KMPPT-107).
 *
 * **With a credential** — the app-lock passcode in the template, the account password in a fork with
 * sign-in — the key is stored only as `dataKey XOR PBKDF2(credential, salt)`, inside the secure store,
 * which the platform encrypts and authenticates with a non-exportable device key (Android Keystore,
 * Apple Keychain). So reading the key needs both the device and the credential. The credential is
 * never stored: [unlock] derives a key from what was typed and accepts it only if the result matches
 * a check value made from the real data key. A wrong credential therefore never yields the data key.
 *
 * A short passcode has little entropy, so its strength comes from the device key (an offline guess
 * needs the device's secure store) and from the attempt limit, which is persisted with the record:
 * restarting the app does not reset it. At the policy's wipe threshold every [kpt.core.base.common.security.WipeTarget]
 * is destroyed, the data key with them.
 *
 * **Without a credential** (app lock off) the key is held by the device key alone and the vault is
 * always open; [setCredential] adds one without changing the key, so nothing has to be re-encrypted.
 *
 * **Forgotten credential:** [reset] destroys every wipe target. Local data is unreadable from then on;
 * a fork re-syncs it from its server after sign-in, and anything only stored locally is lost.
 *
 * **Biometric unlock** keeps a second copy of the data key sealed by a key the OS releases only after a
 * biometric match and invalidates when a fingerprint or face is added or removed (see [BiometricKeyBinding]).
 *
 * Modules above `core-base` observe [state] and call this class; they never see the data key.
 */
@OptIn(ExperimentalEncodingApi::class)
// 20-function detekt ceiling: F1 (KMPPT-107) adds databaseKey() + its shared resolver to an already
// cohesive vault; splitting the single mutex-guarded key lifecycle across classes would hurt it.
@Suppress("TooManyFunctions")
class SecureVault(
    private val store: VaultStore,
    private val tracker: FailedAttemptTracker,
    private val biometric: BiometricKeyBinding,
    private val secureWiper: SecureWiper,
    private val randomBytes: (Int) -> ByteArray,
    private val iterations: Int = pbkdf2DefaultIterations,
    private val kdfDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val mutex = Mutex()

    /** The data key while unlocked (credential mode) — zeroed and dropped by [lock]. */
    private var dataKey: ByteArray? = null

    private val mutableState = MutableStateFlow(stateFor(read()))

    /** Whether the vault is set up, locked or open. The UI decides what to show from this alone. */
    val state: StateFlow<VaultState> = mutableState.asStateFlow()

    /**
     * Sets the credential, or changes it. Allowed when there is none yet or the vault is unlocked; a
     * locked vault must be unlocked first, or a passer-by could replace the passcode. Leaves the vault
     * unlocked. Slow on purpose (PBKDF2).
     */
    suspend fun setCredential(credential: ByteArray) {
        require(credential.isNotEmpty()) { "credential must not be empty" }
        mutex.withLock {
            val current = read()
            val key = when {
                current == null -> randomBytes(KEY_BYTES)
                current.mode == Mode.DEVICE -> current.secret.copyOf()
                else -> dataKey?.copyOf() ?: throw VaultLockedException()
            }
            val salt = randomBytes(SALT_BYTES)
            val wrapped = withContext(kdfDispatcher) { xor(key, derive(credential, salt, iterations)) }
            write(Record(Mode.CREDENTIAL, iterations, salt, wrapped, checkOf(key), current?.biometric))
            tracker.reset()
            dataKey?.fill(0)
            dataKey = key
            publish()
        }
    }

    /** [setCredential] for a credential typed as text. */
    suspend fun setCredential(credential: String) = credential.encodeToByteArray().useThenZero { setCredential(it) }

    /**
     * Opens the vault with [credential]. A wrong credential is counted toward the persisted lockout;
     * one arriving while a lockout delay runs is refused without being checked.
     */
    suspend fun unlock(credential: ByteArray): UnlockResult = mutex.withLock {
        val record = read()
        if (record == null || record.mode == Mode.DEVICE) return@withLock UnlockResult.NotSetUp
        if (dataKey != null) return@withLock UnlockResult.Unlocked
        if (tracker.isLockedOut) return@withLock UnlockResult.LockedOut(tracker.lockedUntilMillis)
        val key = withContext(kdfDispatcher) { unwrap(record, credential) }
        if (key != null) {
            tracker.reset()
            dataKey = key
            publish()
            return@withLock UnlockResult.Unlocked
        }
        val action = try {
            tracker.recordFailure()
        } finally {
            publish()
        }
        if (action == FailureAction.DATA_WIPED) {
            forgetInMemory()
            UnlockResult.Wiped
        } else {
            UnlockResult.WrongCredential(tracker.attemptsBeforeWipe, tracker.lockedUntilMillis)
        }
    }

    /** [unlock] for a credential typed as text. */
    suspend fun unlock(credential: String): UnlockResult = credential.encodeToByteArray().useThenZero { unlock(it) }

    /**
     * Opens the vault with the biometric-sealed copy of the data key. A biometric enrollment change
     * makes the OS destroy the sealing key: the copy is deleted and the user must enter the credential
     * ([BiometricUnlockResult.Invalidated]) — whoever enrolled a new finger cannot get in with it.
     */
    suspend fun unlockWithBiometric(reason: String): BiometricUnlockResult = mutex.withLock {
        val record = read()
        val sealed = record?.biometric
        if (record == null || record.mode == Mode.DEVICE || sealed == null) {
            return@withLock BiometricUnlockResult.NotEnabled
        }
        if (dataKey != null) return@withLock BiometricUnlockResult.Unlocked
        when (val opened = biometric.open(sealed, reason)) {
            is BiometricOpenResult.Opened -> {
                if (constantTimeEquals(checkOf(opened.secret), record.check)) {
                    tracker.reset()
                    dataKey = opened.secret
                    publish()
                    BiometricUnlockResult.Unlocked
                } else {
                    opened.secret.fill(0)
                    dropBiometric(record)
                    BiometricUnlockResult.Invalidated
                }
            }
            BiometricOpenResult.Invalidated -> {
                dropBiometric(record)
                BiometricUnlockResult.Invalidated
            }
            BiometricOpenResult.Cancelled -> BiometricUnlockResult.Cancelled
            BiometricOpenResult.Unavailable -> BiometricUnlockResult.NotEnabled
            is BiometricOpenResult.Failure -> BiometricUnlockResult.Failed(opened.message)
        }
    }

    /**
     * Turns biometric unlock on: seals a copy of the data key with the biometric-bound key. Needs an
     * unlocked vault with a credential. Android shows the biometric prompt to seal; iOS does not.
     */
    suspend fun enableBiometric(reason: String): BiometricSealResult = mutex.withLock {
        val record = read()
        val key = dataKey
        if (record == null || record.mode == Mode.DEVICE || key == null) throw VaultLockedException()
        val result = biometric.seal(key.copyOf(), reason)
        if (result is BiometricSealResult.Sealed) {
            write(record.copy(biometric = result.sealed))
            publish()
        }
        result
    }

    /** Turns biometric unlock off and destroys the sealed copy. */
    suspend fun disableBiometric() = mutex.withLock {
        read()?.let { dropBiometric(it) }
    }

    /**
     * Removes the credential (app lock turned off): the data key is kept, held by the device key alone.
     * Needs an unlocked vault, so turning the lock off needs the passcode.
     */
    suspend fun removeCredential() = mutex.withLock {
        val record = read() ?: return@withLock
        if (record.mode == Mode.DEVICE) return@withLock
        val key = dataKey ?: throw VaultLockedException()
        biometric.forget()
        write(Record(Mode.DEVICE, 0, ByteArray(0), key.copyOf(), checkOf(key), null))
        tracker.reset()
        forgetInMemory()
        publish()
    }

    /** Locks the vault: the data key is zeroed in memory. A no-op without a credential. */
    fun lock() {
        if (read()?.mode != Mode.CREDENTIAL) return
        forgetInMemory()
        publish()
    }

    /**
     * Forgotten credential: destroys every wipe target — this vault, the secure settings, the database
     * files — so the app starts over. Throws [WipeIncompleteException] if any target survived.
     */
    suspend fun reset() = mutex.withLock {
        try {
            secureWiper.wipeSecureStorage()
        } finally {
            shred()
        }
    }

    /**
     * Runs [block] with a copy of the data key, zeroed afterwards. The block must not keep it. Creates
     * the key on first use when there is no credential; throws [VaultLockedException] while locked.
     */
    suspend fun <T> withDataKey(block: suspend (ByteArray) -> T): T {
        val key = mutex.withLock { resolveDataKeyLocked() }
        return try {
            block(key)
        } finally {
            key.fill(0)
        }
    }

    /**
     * The 32-byte data key, for `core-base/database` to key the SQLCipher (Sealite) driver when it
     * opens the database (KMPPT-107 F1). The caller OWNS the returned copy and must zero it once the
     * driver is torn down; because the driver holds the key for the whole connection lifetime, the
     * scoped [withDataKey] block does not fit it, so this hands the key out directly. It stays inside
     * the `core-base` trust boundary — modules above it still never see the key.
     *
     * Creates the key on first use in device mode (app lock off), returns it when unlocked, and throws
     * [VaultLockedException] while a credential vault is locked — which is the database layer's signal
     * to send the user to the unlock screen before the database is opened.
     */
    suspend fun databaseKey(): ByteArray = mutex.withLock { resolveDataKeyLocked() }

    /**
     * Resolves the data key under [mutex]: the in-memory copy if unlocked, the device-mode secret if
     * there is no credential, a freshly created key on first use, else [VaultLockedException]. The one
     * place the key-state decision lives, shared by [withDataKey] and [databaseKey].
     */
    private fun resolveDataKeyLocked(): ByteArray {
        val record = read()
        return when {
            dataKey != null -> dataKey!!.copyOf()
            record == null -> randomBytes(KEY_BYTES).also { created ->
                write(Record(Mode.DEVICE, 0, ByteArray(0), created.copyOf(), checkOf(created), null))
            }
            record.mode == Mode.DEVICE -> record.secret.copyOf()
            else -> throw VaultLockedException()
        }
    }

    /**
     * Deletes the vault record and the biometric key, and forgets the key in memory. Registered as a
     * wipe target, so a wipe for any reason takes the data key with it.
     */
    internal fun shred() {
        store.remove(RECORD_KEY)
        runCatching { biometric.forget() }.onFailure { Logger.w(it, tag = TAG) { "Biometric key not deleted" } }
        forgetInMemory()
        publish()
    }

    private fun dropBiometric(record: Record) {
        biometric.forget()
        write(record.copy(biometric = null))
        publish()
    }

    private fun forgetInMemory() {
        dataKey?.fill(0)
        dataKey = null
    }

    private fun publish() {
        mutableState.value = stateFor(read())
    }

    private fun stateFor(record: Record?): VaultState = when {
        record == null || record.mode == Mode.DEVICE -> VaultState.NoCredential
        dataKey != null -> VaultState.Unlocked(biometricEnabled = record.biometric != null)
        else -> VaultState.Locked(
            failedAttempts = tracker.currentFailedCount,
            lockedUntilMillis = tracker.lockedUntilMillis,
            biometricEnabled = record.biometric != null,
        )
    }

    private fun unwrap(record: Record, credential: ByteArray): ByteArray? {
        val candidate = xor(record.secret, derive(credential, record.salt, record.iterations))
        if (constantTimeEquals(checkOf(candidate), record.check)) return candidate
        candidate.fill(0)
        return null
    }

    private fun read(): Record? = store.get(RECORD_KEY)?.let { Record.parse(it) }

    private fun write(record: Record) = store.put(RECORD_KEY, record.encode())

    private enum class Mode { DEVICE, CREDENTIAL }

    /**
     * The persisted vault. [secret] is the data key XOR the credential-derived key, or — in device mode —
     * the data key itself; either way it sits only in the device-key-encrypted secure store.
     */
    private data class Record(
        val mode: Mode,
        val iterations: Int,
        val salt: ByteArray,
        val secret: ByteArray,
        val check: ByteArray,
        val biometric: ByteArray?,
    ) {
        fun encode(): String = listOf(
            VERSION,
            mode.name,
            iterations.toString(),
            Base64.encode(salt),
            Base64.encode(secret),
            Base64.encode(check),
            biometric?.let { Base64.encode(it) }.orEmpty(),
        ).joinToString(SEPARATOR)

        companion object {
            fun parse(value: String): Record? = runCatching {
                val parts = value.split(SEPARATOR)
                require(parts.size == FIELDS && parts[0] == VERSION)
                Record(
                    mode = Mode.valueOf(parts[1]),
                    iterations = parts[2].toInt(),
                    salt = Base64.decode(parts[3]),
                    secret = Base64.decode(parts[4]).also { require(it.size == KEY_BYTES) },
                    check = Base64.decode(parts[5]),
                    biometric = parts[6].takeIf { it.isNotEmpty() }?.let { Base64.decode(it) },
                )
            }.getOrNull()
        }

        // Arrays compare by content, so a re-read record equals the one written.
        override fun equals(other: Any?): Boolean = other is Record && encode() == other.encode()

        override fun hashCode(): Int = encode().hashCode()
    }

    private companion object {
        const val TAG = "SecureVault"
        const val RECORD_KEY = "kpt.vault.v1"
        const val VERSION = "1"
        const val SEPARATOR = "|"
        const val FIELDS = 7
    }
}

private fun derive(credential: ByteArray, salt: ByteArray, rounds: Int): ByteArray =
    pbkdf2HmacSha256(credential, salt, rounds, KEY_BYTES)

/** HMAC-SHA256(key, label) — one PBKDF2 round is exactly that. Reveals nothing about the key. */
private fun checkOf(key: ByteArray): ByteArray = pbkdf2HmacSha256(key, CHECK_LABEL, 1, KEY_BYTES)

/** [a] XOR [b]; [b] (a derived key) is zeroed afterwards. */
private fun xor(a: ByteArray, b: ByteArray): ByteArray =
    ByteArray(a.size) { (a[it].toInt() xor b[it].toInt()).toByte() }.also { b.fill(0) }

private inline fun <T> ByteArray.useThenZero(block: (ByteArray) -> T): T = try {
    block(this)
} finally {
    fill(0)
}

/** What the vault is doing now. */
sealed interface VaultState {
    /** No credential is set (app lock off). Local data is held by the device key alone; nothing to unlock. */
    data object NoCredential : VaultState

    /**
     * A credential is set and has not been entered since the app started or the vault was locked.
     *
     * @property failedAttempts consecutive wrong entries, kept across restarts.
     * @property lockedUntilMillis when the current lockout delay ends (epoch ms), or 0.
     * @property biometricEnabled whether biometric unlock is on.
     */
    data class Locked(
        val failedAttempts: Int,
        val lockedUntilMillis: Long,
        val biometricEnabled: Boolean,
    ) : VaultState

    /**
     * Open: the data key is in memory.
     *
     * @property biometricEnabled whether biometric unlock is on.
     */
    data class Unlocked(val biometricEnabled: Boolean) : VaultState
}

/** The outcome of [SecureVault.unlock]. */
sealed interface UnlockResult {
    /** The credential was right; the vault is open. */
    data object Unlocked : UnlockResult

    /**
     * The credential was wrong and the attempt was counted.
     *
     * @property attemptsBeforeWipe wrong entries left before local data is wiped.
     * @property lockedUntilMillis when the user may try again (epoch ms), or 0 if they may now.
     */
    data class WrongCredential(val attemptsBeforeWipe: Int, val lockedUntilMillis: Long) : UnlockResult

    /**
     * A lockout delay is running; the credential was not checked.
     *
     * @property lockedUntilMillis when the delay ends (epoch ms).
     */
    data class LockedOut(val lockedUntilMillis: Long) : UnlockResult

    /** That was the last permitted attempt: local data has been destroyed. Terminal. */
    data object Wiped : UnlockResult

    /** There is no credential to check. */
    data object NotSetUp : UnlockResult
}

/** The outcome of [SecureVault.unlockWithBiometric]. */
sealed interface BiometricUnlockResult {
    /** The biometric matched; the vault is open. */
    data object Unlocked : BiometricUnlockResult

    /** The user dismissed the prompt. Not an attempt. */
    data object Cancelled : BiometricUnlockResult

    /** Biometric unlock is off, or the device has no usable biometric. */
    data object NotEnabled : BiometricUnlockResult

    /** The enrolled biometrics changed, so biometric unlock was turned off. The credential is needed. */
    data object Invalidated : BiometricUnlockResult

    /**
     * The prompt ended in an error, e.g. the OS's own biometric lockout.
     *
     * @property message the platform's reason, for logs.
     */
    data class Failed(val message: String) : BiometricUnlockResult
}

/** The vault holds a credential and has not been unlocked. */
class VaultLockedException : IllegalStateException("The vault is locked")

/**
 * Where the vault keeps its record and attempt ledger. Must be encrypted and integrity-protected by a
 * device key — in the app it is the secure settings ([SettingsVaultStore]).
 */
interface VaultStore {
    /** The value stored under [key], or null. */
    fun get(key: String): String?

    /** Stores [value] under [key], replacing any earlier value. */
    fun put(key: String, value: String)

    /** Deletes [key]. */
    fun remove(key: String)
}

/**
 * The attempt ledger kept in the [VaultStore], beside the vault record. Persisted and integrity-protected,
 * so killing the app does not reset the count and editing the file does not either.
 */
class VaultAttemptLedger(private val store: VaultStore) : AttemptLedger {
    override val failedCount: Int get() = read().first
    override val lockedUntilMillis: Long get() = read().second

    override fun save(failedCount: Int, lockedUntilMillis: Long) {
        if (failedCount == 0 && lockedUntilMillis == 0L) {
            store.remove(KEY)
        } else {
            store.put(KEY, "$failedCount|$lockedUntilMillis")
        }
    }

    private fun read(): Pair<Int, Long> {
        val parts = store.get(KEY)?.split('|') ?: return 0 to 0L
        val count = parts.getOrNull(0)?.toIntOrNull()
        val until = parts.getOrNull(1)?.toLongOrNull()
        // A damaged entry must not read as "no attempts": count it as the lockout threshold's worth.
        return if (count == null || until == null) DAMAGED to 0L else count to until
    }

    private companion object {
        const val KEY = "kpt.vault.v1.attempts"
        const val DAMAGED = 5
    }
}
