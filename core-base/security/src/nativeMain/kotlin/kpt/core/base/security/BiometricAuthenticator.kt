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

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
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
import platform.Foundation.NSError
import platform.Foundation.NSString
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import platform.Security.SecAccessControlCreateWithFlags
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.errSecUserCanceled
import platform.Security.kSecAccessControlBiometryCurrentSet
import platform.Security.kSecAttrAccessControl
import platform.Security.kSecAttrAccessibleWhenPasscodeSetThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecReturnData
import platform.Security.kSecUseAuthenticationContext
import platform.Security.kSecValueData
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * Apple: LocalAuthentication for the plain prompt.
 *
 * As a [BiometricKeyBinding] the secret goes into a Keychain item with `biometryCurrentSet` access
 * control and `WhenPasscodeSetThisDeviceOnly`: the OS shows Face ID / Touch ID when the item is read,
 * returns it only after a match, never backs it up or moves it to another device, and stops returning
 * it once a face or finger is added or removed. The app never sees a key — the Keychain is the lock.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual class BiometricAuthenticator actual constructor() : BiometricKeyBinding {

    /** `isAvailable` on Apple/native. */
    actual fun isAvailable(): Boolean {
        val context = LAContext()
        return context.canEvaluatePolicy(
            LAPolicyDeviceOwnerAuthenticationWithBiometrics,
            error = null,
        )
    }

    /** `authenticate` on Apple/native. */
    actual suspend fun authenticate(reason: String): BiometricResult {
        if (!isAvailable()) return BiometricResult.Unavailable

        return suspendCoroutine { continuation ->
            val context = LAContext()
            context.evaluatePolicy(
                LAPolicyDeviceOwnerAuthenticationWithBiometrics,
                localizedReason = reason,
            ) { success: Boolean, error: NSError? ->
                val result = when {
                    success -> BiometricResult.Success
                    error?.code == -2L -> BiometricResult.Cancelled // LAError.userCancel
                    else -> BiometricResult.Failure(error?.localizedDescription ?: "Unknown error")
                }
                continuation.resume(result)
            }
        }
    }

    /** Saves the device's `evaluatedPolicyDomainState` — an opaque value Apple changes when Face/Touch ID changes. */
    actual fun rememberEnrollment() {
        NSUserDefaults.standardUserDefaults.setObject(domainState(), forKey = ENROLLMENT_KEY)
    }

    /** True when the saved domain state no longer matches the device's. */
    actual fun enrollmentChanged(): Boolean {
        val saved = NSUserDefaults.standardUserDefaults.dataForKey(ENROLLMENT_KEY)
        val current = domainState()
        return saved != null && current != null && !saved.isEqual(current)
    }

    /** Face ID or Touch ID is enrolled. */
    actual override fun canBindKey(): Boolean = isAvailable()

    /** Stores [secret] in the biometry-protected Keychain item, replacing any earlier one. No prompt. */
    actual override suspend fun seal(secret: ByteArray, reason: String): BiometricSealResult = try {
        if (!canBindKey()) {
            BiometricSealResult.Unavailable
        } else {
            withContext(Dispatchers.IO) { add(secret) }
        }
    } finally {
        secret.fill(0)
    }

    /**
     * Reads the item; the OS shows the prompt with [reason]. A changed enrollment is caught first from
     * the policy domain state, and again by the Keychain itself, which no longer finds the item.
     */
    actual override suspend fun open(sealed: ByteArray, reason: String): BiometricOpenResult {
        if (enrollmentChangedSinceSeal()) {
            forget()
            return BiometricOpenResult.Invalidated
        }
        return withContext(Dispatchers.IO) { read(reason) }
    }

    /** Deletes the Keychain item. */
    actual override fun forget() {
        withQuery { SecItemDelete(it) }
        NSUserDefaults.standardUserDefaults.removeObjectForKey(VAULT_ENROLLMENT_KEY)
    }

    private fun add(secret: ByteArray): BiometricSealResult {
        forget()
        val access = SecAccessControlCreateWithFlags(
            null,
            kSecAttrAccessibleWhenPasscodeSetThisDeviceOnly,
            kSecAccessControlBiometryCurrentSet,
            null,
        ) ?: return BiometricSealResult.Failure("Biometric access control unavailable (is a device passcode set?)")
        val value = CFBridgingRetain(secret.toNSData())
        val status = try {
            withQuery(kSecValueData to value, kSecAttrAccessControl to access) { SecItemAdd(it, null) }
        } finally {
            CFRelease(value)
            CFRelease(access)
        }
        return if (status == errSecSuccess) {
            NSUserDefaults.standardUserDefaults.setObject(domainState(), forKey = VAULT_ENROLLMENT_KEY)
            BiometricSealResult.Sealed(MARKER)
        } else {
            BiometricSealResult.Failure("Keychain add failed: $status")
        }
    }

    private fun read(reason: String): BiometricOpenResult {
        val context = LAContext().apply { localizedReason = reason }
        val contextRef = CFBridgingRetain(context)
        return try {
            memScoped {
                val ref = alloc<CFTypeRefVar>()
                val status = withQuery(kSecReturnData to kCFBooleanTrue, kSecUseAuthenticationContext to contextRef) {
                    SecItemCopyMatching(it, ref.ptr)
                }
                val data = ref.value?.let { CFBridgingRelease(it) as? NSData }
                when {
                    status == errSecSuccess && data != null -> BiometricOpenResult.Opened(data.toByteArray())
                    status == errSecItemNotFound -> BiometricOpenResult.Invalidated
                    status == errSecUserCanceled -> BiometricOpenResult.Cancelled
                    else -> BiometricOpenResult.Failure("Keychain read failed: $status")
                }
            }
        } finally {
            CFRelease(contextRef)
        }
    }

    private fun enrollmentChangedSinceSeal(): Boolean {
        val saved = NSUserDefaults.standardUserDefaults.dataForKey(VAULT_ENROLLMENT_KEY)
        val current = domainState()
        return saved != null && current != null && !saved.isEqual(current)
    }

    private fun domainState(): NSData? {
        val context = LAContext()
        context.canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, error = null)
        return context.evaluatedPolicyDomainState
    }

    /** Runs [block] with a query for the vault item plus [extras], releasing every Core Foundation object after. */
    private fun <T> withQuery(vararg extras: Pair<CFStringRef?, CFTypeRef?>, block: (CFMutableDictionaryRef?) -> T): T {
        val service = CFBridgingRetain(NSString.create(string = SERVICE))
        val account = CFBridgingRetain(NSString.create(string = ACCOUNT))
        val query = CFDictionaryCreateMutable(
            null,
            0,
            kCFTypeDictionaryKeyCallBacks.ptr,
            kCFTypeDictionaryValueCallBacks.ptr,
        )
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

    private fun ByteArray.toNSData(): NSData =
        usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

    private fun NSData.toByteArray(): ByteArray = ByteArray(length.toInt()).also { bytes ->
        if (bytes.isNotEmpty()) bytes.usePinned { platform.posix.memcpy(it.addressOf(0), this.bytes, length) }
    }

    private companion object {
        const val ENROLLMENT_KEY = "kpt.biometric.enrollment"
        const val VAULT_ENROLLMENT_KEY = "kpt.vault.biometric.enrollment"
        const val SERVICE = "kpt.vault"
        const val ACCOUNT = "biometric.v1"

        /** What [seal] hands back: the Keychain holds the secret, so the caller stores only this marker. */
        val MARKER = byteArrayOf(1)
    }
}
