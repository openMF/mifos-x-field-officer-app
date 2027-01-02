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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SecureNavHandlerTest {

    private val handler = SecureNavHandler(DeepLinkValidator(setOf("https"), setOf("app.example.com")))

    @Test
    fun aDeclaredHostIsSafe() {
        assertTrue(handler.isDeepLinkSafe("https://app.example.com/path"))
    }

    @Test
    fun nothingIsSafeWithTheDefaultValidator() {
        // An app that declares no deep links routes none (KMPPT-105: deny by default).
        assertFalse(SecureNavHandler(DeepLinkValidator()).isDeepLinkSafe("https://app.example.com/path"))
    }

    @Test
    fun anUndeclaredSchemeIsRejected() {
        assertFalse(handler.isDeepLinkSafe("myapp://callback"))
    }

    @Test
    fun sanitizeDeepLinkReturnsUriForSafeLinks() {
        val uri = "https://app.example.com/v1/data"
        assertEquals(uri, handler.sanitizeDeepLink(uri))
    }

    @Test
    fun sanitizeDeepLinkReturnsNullForRejectedLinks() {
        assertNull(handler.sanitizeDeepLink("https://evil.example/steal"))
    }
}
