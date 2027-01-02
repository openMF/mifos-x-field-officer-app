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

/**
 * KMPPT-105 (M3): deep links are denied by default and parsed strictly. Each rejection case here is a
 * link the previous hand-split parse accepted, or a shape it read wrongly.
 */
class DeepLinkValidatorTest {

    private val appLinks = DeepLinkValidator(
        allowedSchemes = setOf("https", "myapp"),
        allowedHosts = setOf("app.example.com", "*.example.org"),
    )

    @Test
    fun nothingIsAcceptedByDefault() {
        val validator = DeepLinkValidator()
        assertFalse(validator.isValid("https://app.example.com/"))
        assertFalse(validator.isValid("myapp://focus"))
    }

    @Test
    fun aDeclaredHostAndCustomSchemeAreAccepted() {
        assertTrue(appLinks.isValid("https://app.example.com/loans/7?tab=history#top"))
        assertTrue(appLinks.isValid("HTTPS://APP.Example.COM/loans"))
        assertTrue(appLinks.isValid("https://app.example.com:443/"))
        assertTrue(appLinks.isValid("myapp://focus/42"))
    }

    @Test
    fun aWildcardMatchesSubdomainsOnly() {
        assertTrue(appLinks.isValid("https://pay.example.org/"))
        assertTrue(appLinks.isValid("https://a.b.example.org/"))
        assertFalse(appLinks.isValid("https://example.org/"))
        assertFalse(appLinks.isValid("https://notexample.org/"))
    }

    @Test
    fun anEmptyHostListAcceptsNoWebLink() {
        // It used to mean "every host".
        val validator = DeepLinkValidator(allowedSchemes = setOf("https"))
        assertFalse(validator.isValid("https://anything.example/"))
    }

    @Test
    fun userInfoCannotDisguiseTheHost() {
        // The old parse read the host of this link as app.example.com.
        assertEquals("user info in the authority", appLinks.rejection("https://app.example.com@evil.example/"))
        assertFalse(appLinks.isValid("https://user:pass@app.example.com/"))
    }

    @Test
    fun ambiguousHostsAreRejected() {
        assertFalse(appLinks.isValid("https://app%2Eexample.com/"))
        assertFalse(appLinks.isValid("https://[::1]/"))
        assertFalse(appLinks.isValid("https://127.0.0.1/"))
        assertFalse(appLinks.isValid("https://app.example.com.evil.example/"))
        assertFalse(appLinks.isValid("https://xn--app-.example.com/"))
        assertFalse(appLinks.isValid("https:///path"))
        assertFalse(appLinks.isValid("https:app.example.com"))
    }

    @Test
    fun malformedLinksAreRejected() {
        assertEquals("backslash", appLinks.rejection("https://app.example.com\\@evil.example/"))
        assertFalse(appLinks.isValid("https://app.example.com/a b"))
        assertFalse(appLinks.isValid("https://app.example.com/\n"))
        assertFalse(appLinks.isValid("https://app.example.com/é"))
        assertFalse(appLinks.isValid("https://app.example.com:http/"))
        assertFalse(appLinks.isValid("https://app.example.com/" + "a".repeat(2100)))
        assertFalse(appLinks.isValid(""))
        assertFalse(appLinks.isValid("app.example.com/loans"))
    }

    @Test
    fun aSchemeMustBeDeclaredEvenWithAMatchingHost() {
        assertEquals("scheme not allowed", appLinks.rejection("http://app.example.com/"))
        assertEquals("scheme not allowed", appLinks.rejection("javascript:alert(1)"))
        assertEquals("scheme not allowed", appLinks.rejection("file:///etc/passwd"))
        assertNull(appLinks.rejection("https://app.example.com/"))
    }
}
