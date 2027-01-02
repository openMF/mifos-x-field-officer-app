/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Pins the two `app.yaml#security` parses `syncForkConfig` generates `AppSecurityConfig` from. They
 * have OPPOSITE missing-key rules, so copying one into the other is the regression this guards.
 */
class SecurityDefaultsTest {

    @Test
    fun signedInMissingKeyIsTrue() {
        // A fork whose app.yaml predates the key must stay signed in.
        assertEquals(true, signedInByDefault(mapOf<String, Any?>()))
        assertEquals(true, signedInByDefault(null))
        assertEquals(true, signedInByDefault(mapOf("signed_in_by_default" to null)))
    }

    @Test
    fun signedInExplicitValues() {
        assertEquals(false, signedInByDefault(mapOf("signed_in_by_default" to false)))
        assertEquals(false, signedInByDefault(mapOf("signed_in_by_default" to " FALSE ")))
        assertEquals(true, signedInByDefault(mapOf("signed_in_by_default" to true)))
        assertEquals(true, signedInByDefault(mapOf("signed_in_by_default" to "true")))
    }

    @Test
    fun screenCaptureMissingKeyIsFalse() {
        assertEquals(false, screenCaptureAllowedByDefault(mapOf<String, Any?>()))
        assertEquals(false, screenCaptureAllowedByDefault(null))
        assertEquals(false, screenCaptureAllowedByDefault(mapOf("screen_capture_allowed_by_default" to "yes")))
        assertEquals(true, screenCaptureAllowedByDefault(mapOf("screen_capture_allowed_by_default" to true)))
    }

    @Test
    fun deepLinksMissingBlockMeansNone() {
        // KMPPT-105: deny by default — an app.yaml without the block routes no deep links.
        assertEquals(emptyList<String>() to emptyList(), deepLinkPolicy(null))
        assertEquals(emptyList<String>() to emptyList(), deepLinkPolicy(mapOf<String, Any?>()))
        assertEquals(emptyList<String>() to emptyList(), deepLinkPolicy(mapOf("deep_links" to mapOf<String, Any?>())))
    }

    @Test
    fun deepLinksAreNormalised() {
        val block = mapOf("deep_links" to mapOf("schemes" to listOf("MyApp", "https", "myapp"), "hosts" to listOf(" Example.com ", "*.example.org")))
        assertEquals(listOf("https", "myapp") to listOf("*.example.org", "example.com"), deepLinkPolicy(block))
    }

    @Test
    fun malformedDeepLinkEntriesFailTheSync() {
        listOf(
            mapOf("schemes" to listOf("my app")),
            mapOf("schemes" to listOf("https"), "hosts" to listOf("https://example.com")),
            mapOf("schemes" to listOf("https"), "hosts" to listOf("*")),
            mapOf("schemes" to listOf("https"), "hosts" to listOf("localhost")),
            // Hosts only apply to http/https links.
            mapOf("schemes" to listOf("myapp"), "hosts" to listOf("example.com")),
        ).forEach { block ->
            assertFailsWith<IllegalArgumentException>("$block") { deepLinkPolicy(mapOf("deep_links" to block)) }
        }
    }

    @Test
    fun firstRunOnboardingMissingKeyIsFalse() {
        // Onboarding is opt-in: an app.yaml without the key must not route a fresh install to it.
        assertEquals(false, firstRunOnboarding(mapOf<String, Any?>()))
        assertEquals(false, firstRunOnboarding(null))
        assertEquals(false, firstRunOnboarding(mapOf("first_run_onboarding" to "yes")))
        assertEquals(true, firstRunOnboarding(mapOf("first_run_onboarding" to true)))
        assertEquals(true, firstRunOnboarding(mapOf("first_run_onboarding" to " TRUE ")))
    }
}
