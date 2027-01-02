/*
 * Copyright 2024 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.ui.util

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Platform-specific utility for sharing content with other applications.
 * This expect class requires platform-specific implementations.
 */
expect object ShareUtils {

    /**
     * Shares text content with other applications.
     *
     * @param text The text content to be shared
     */
    suspend fun shareText(text: String)

    /**
     * Shares an image with other applications.
     *
     * @param title The title to use when sharing the image
     * @param image The ImageBitmap to be shared
     */
    suspend fun shareImage(title: String, image: ImageBitmap)

    /**
     * Shares an image with other applications using raw byte data.
     *
     * @param title The title to use when sharing the image
     * @param byte The raw image data as ByteArray
     */
    suspend fun shareImage(title: String, byte: ByteArray)

    /**
     * Opens the specified URL in the device's default web browser.
     *
     * @param url The URL to open.
     */
    fun openUrl(url: String)

    /**
     * Opens the application info screen in the device settings.
     *
     * Typically used to allow users to manage app permissions,
     * storage, or other app-specific settings.
     */
    fun openAppInfo()

    /**
     * Initiates a phone call using the platform dialer UI.
     *
     * @param number The phone number to dial, digits only or including country code.
     */
    fun callPhone(number: String)

    /**
     * Opens the platform email composer with the given parameters.
     *
     * @param to Recipient email address
     * @param subject Optional subject line
     * @param body Optional email body
     */
    fun sendEmail(to: String, subject: String? = null, body: String? = null)

    /**
     * Opens the platform SMS composer with the given parameters.
     *
     * @param number Recipient phone number (can be empty to let user choose)
     * @param message The SMS message body
     */
    fun sendViaSMS(number: String, message: String)

    /**
     * Copies the given text to the system clipboard. On Android, release builds clear it after 60
     * seconds unless something else was copied meanwhile. For anything secret use [copySensitiveText].
     *
     * @param text The text to copy to clipboard
     */
    fun copyText(text: String)

    /**
     * Copies a secret (an account number, a one-time code, a recovery key) so that it does not linger
     * where other apps, keyboards or other devices can read it (KMPPT-105):
     * - Android: marked sensitive, so Android 13+ hides it from the clipboard preview and keyboard
     *   suggestions; cleared after [clearAfterSeconds] in every build type.
     * - iOS: kept on this device only (not synced to the user's other devices by Universal Clipboard)
     *   and expired by the system after [clearAfterSeconds].
     * - Desktop: cleared after [clearAfterSeconds].
     * - Web: copied, but not cleared — a page cannot tell whether the user copied something since
     *   without asking for clipboard-read permission, and clearing blindly would erase their own copy.
     *
     * Clearing never erases something the user copied after this call, where the platform lets the
     * app check. Pass `SecurityPolicy.clipboardWipeSeconds` to follow the app's policy.
     */
    fun copySensitiveText(text: String, clearAfterSeconds: Int = 60)

    /**
     * Shares the app store link with a custom message.
     *
     * Opens the platform share sheet with the store link and message combined,
     * allowing users to share the app with others via various apps.
     *
     * @param storeLink The app store URL (Play Store, App Store, etc.)
     * @param message Optional promotional message to include with the link
     */
    suspend fun shareApp(storeLink: String, message: String = "")
}
