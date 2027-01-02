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

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecDuplicateItem
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

private const val SERVICE_NAME = "kpt.secure"
private const val ACCOUNT_NAME = "field_encryptor_key"
private const val KEY_SIZE_BYTES = 32

/**
 * Apple — a 256-bit key in the Keychain, `AfterFirstUnlockThisDeviceOnly`: never included in
 * iCloud or device backups, never restored onto another device, and readable by background work
 * once the device has been unlocked after boot.
 *
 * A key is created ONLY when the Keychain reports `errSecItemNotFound`. Any other failure — most
 * often `errSecInteractionNotAllowed` before first unlock — throws. This class used to delete and
 * regenerate the key on ANY read failure, so a background write before first unlock destroyed the
 * key and every value encrypted under it (KMPPT-102).
 *
 * Queries are real `CFDictionary`s built with Core Foundation. The previous version cast a Kotlin
 * `Map` to `CFDictionaryRef`, which compiles but throws `ClassCastException` at runtime — so every
 * Keychain call failed on iOS and every "encrypted" value was stored as plaintext by its caller.
 * `AppleKeychainFieldEncryptorTest` runs against the simulator's Keychain to keep it that way.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual class SecureKeyProvider {

    /** `hasKey` on Apple — whether the Keychain holds the key. Throws if the Keychain cannot be read. */
    actual fun hasKey(): Boolean = readKey() != null

    /** `deleteKey` on Apple — removes the key from the Keychain. */
    actual fun deleteKey() {
        val status = withQuery { SecItemDelete(it) }
        check(status == errSecSuccess || status == errSecItemNotFound) { "Keychain delete failed: $status" }
    }

    /** The key bytes, or null if the Keychain has none. Throws on any other Keychain failure. */
    internal fun existingKeyBytes(): ByteArray? = readKey()

    /** The key, created on first use. Never replaces an existing key. */
    internal fun getOrCreateKeyBytes(): ByteArray = readKey() ?: create()

    private fun readKey(): ByteArray? {
        val (status, data) = withQuery(kSecReturnData to kCFBooleanTrue) { query ->
            memScoped {
                val ref = alloc<CFTypeRefVar>()
                val status = SecItemCopyMatching(query, ref.ptr)
                status to ref.value?.let { CFBridgingRelease(it) as? NSData }
            }
        }
        return when (status) {
            errSecSuccess -> {
                upgradeAccessibility()
                data?.toByteArray()?.also { check(it.size == KEY_SIZE_BYTES) { "Keychain key is corrupt" } }
            }
            errSecItemNotFound -> null
            else -> error("Keychain read failed ($status); the existing key is kept and nothing is written")
        }
    }

    private fun create(): ByteArray {
        val key = SecureRandom().nextBytes(KEY_SIZE_BYTES)
        val value = key.usePinned { NSData.create(bytes = it.addressOf(0), length = key.size.toULong()) }
        val valueRef = CFBridgingRetain(value)
        val status = try {
            withQuery(
                kSecValueData to valueRef,
                kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
            ) { SecItemAdd(it, null) }
        } finally {
            CFRelease(valueRef)
        }
        return when (status) {
            errSecSuccess -> key
            // Another thread created it first: use theirs, never overwrite it.
            errSecDuplicateItem -> readKey() ?: error("Keychain reported a duplicate key it cannot return")
            else -> error("Failed to store key in Keychain: $status")
        }
    }

    /**
     * Keys created before KMPPT-102 carry the default accessibility, which allows backup. Move them
     * to `ThisDeviceOnly` in place; the key value itself is unchanged.
     */
    private fun upgradeAccessibility() {
        val attributes = newDictionary().also {
            CFDictionaryAddValue(it, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
        }
        try {
            withQuery { SecItemUpdate(it, attributes) }
        } finally {
            CFRelease(attributes)
        }
    }

    /** Runs [block] with a query for this key plus [extras], releasing every Core Foundation object after. */
    private fun <T> withQuery(vararg extras: Pair<CFStringRef?, CFTypeRef?>, block: (CFMutableDictionaryRef?) -> T): T {
        val service = CFBridgingRetain(NSString.create(string = SERVICE_NAME))
        val account = CFBridgingRetain(NSString.create(string = ACCOUNT_NAME))
        val query = newDictionary()
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, service)
            CFDictionaryAddValue(query, kSecAttrAccount, account)
            extras.forEach { (key, value) -> CFDictionaryAddValue(query, key, value) }
            return block(query)
        } finally {
            CFRelease(query)
            CFRelease(service)
            CFRelease(account)
        }
    }

    private fun newDictionary(): CFMutableDictionaryRef? =
        CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)

    private fun NSData.toByteArray(): ByteArray = ByteArray(length.toInt()).also { bytes ->
        if (bytes.isNotEmpty()) bytes.usePinned { platform.posix.memcpy(it.addressOf(0), this.bytes, length) }
    }
}
