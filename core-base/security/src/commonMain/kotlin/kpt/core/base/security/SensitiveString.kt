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

/**
 * A secret (password, passcode, token) held in a [CharArray] that [close] overwrites with zeros.
 *
 * A JVM `String` is immutable: once a secret is in one, it stays in memory until garbage collection
 * happens to reclaim it, and it can surface in a heap dump. So this class never hands out a `String`.
 * Read the characters inside [read], or take UTF-8 bytes with [toUtf8Bytes] for a key derivation and
 * wipe them after. Compare with [matches], which takes the same time wherever the values differ.
 *
 * Before KMPPT-105, `value()` returned a `String` (undoing the point of the class), `equals` stopped at
 * the first differing character, and a closed instance still answered with a string of NULs.
 *
 * Use it with `use { }` so it is zeroed even when an exception is thrown:
 * ```kotlin
 * SensitiveString.fromChars(passwordField).use { secret ->
 *     val bytes = secret.toUtf8Bytes()
 *     try { vault.unlock(bytes) } finally { bytes.fill(0) }
 * }
 * ```
 *
 * @param chars the secret. It is used as-is, not copied: the caller must not keep or reuse the array.
 */
class SensitiveString(private val chars: CharArray) : AutoCloseable {

    /** True once [close] has run; every read after that throws. */
    var isClosed: Boolean = false
        private set

    /**
     * Runs [block] with the secret's characters. The array is the live buffer, not a copy: do not keep a
     * reference to it, and do not turn it into a `String`.
     */
    fun <T> read(block: (CharArray) -> T): T {
        check(!isClosed) { "SensitiveString is closed" }
        return block(chars)
    }

    /** The secret as UTF-8 bytes, for a key derivation or hash. The copy is the caller's to `fill(0)`. */
    fun toUtf8Bytes(): ByteArray = read { it.concatToString().encodeToByteArray() }

    /** True when both hold the same secret. Takes the same time wherever the two differ. */
    fun matches(other: SensitiveString): Boolean = read { mine ->
        other.read { theirs -> constantTimeEquals(mine, theirs) }
    }

    /**
     * The secret as a `String`, which cannot be wiped — prefer [read] or [toUtf8Bytes].
     */
    @Deprecated(
        "Returns an immutable String that stays in memory after close(); use read { } or toUtf8Bytes()",
        ReplaceWith("read { it.concatToString() }"),
    )
    fun value(): String = read { it.concatToString() }

    /** Overwrites the secret with zeros. Safe to call more than once. */
    override fun close() {
        chars.fill('\u0000')
        isClosed = true
    }

    /** Never prints the secret, so it cannot leak through logs or crash reports. */
    override fun toString(): String = "SensitiveString[REDACTED]"

    /** Same secret, compared in constant time; a closed instance equals nothing. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SensitiveString || isClosed || other.isClosed) return false
        return matches(other)
    }

    /** The length only: a content hash would let a hash table reveal what the secret is. */
    override fun hashCode(): Int = chars.size

    /** Construction helpers. */
    companion object {
        /**
         * Wraps [value]. The original `String` still exists and cannot be wiped, so prefer [fromChars]
         * when the secret arrives as characters (a password field's buffer).
         */
        fun fromString(value: String): SensitiveString = SensitiveString(value.toCharArray())

        /** Wraps a COPY of [chars] and zeroes [chars], so the secret lives in exactly one place. */
        fun fromChars(chars: CharArray): SensitiveString = SensitiveString(chars.copyOf()).also { chars.fill('\u0000') }
    }
}

/** Compares without returning early, so the time taken does not reveal where the arrays differ. */
private fun constantTimeEquals(a: CharArray, b: CharArray): Boolean {
    if (a.size != b.size) return false
    var diff = 0
    for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
    return diff == 0
}
