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
 * Pins the `access_points[].pins` parse (KMPPT-105). A pin set that would break the app on every device —
 * malformed, single (no backup), or on plain http — must fail `syncForkConfig`, not ship.
 */
class CertificatePinsTest {

    private val current = "sha256/" + "A".repeat(43) + "="
    private val backup = "sha256/" + "B".repeat(43) + "="

    private fun point(vararg pins: String, baseUrl: String = "https://api.example.com/") =
        mapOf("id" to "api", "base_url" to baseUrl, "pins" to pins.toList())

    @Test
    fun noPinsMeansNoPinning() {
        assertEquals(emptyList(), certificatePins(mapOf("id" to "api", "base_url" to "https://api.example.com/")))
        assertEquals(emptyList(), certificatePins(point()))
    }

    @Test
    fun aCurrentAndBackupPinAreAccepted() {
        assertEquals(listOf(current, backup), certificatePins(point(current, backup, current)))
    }

    @Test
    fun aSinglePinIsRefused() {
        // The next certificate rotation would lock every installed app out.
        assertFailsWith<IllegalArgumentException> { certificatePins(point(current)) }
    }

    @Test
    fun malformedPinsAreRefused() {
        listOf("sha1/" + "A".repeat(27) + "=", "AAAA", "sha256/short=", "sha256/" + "A".repeat(44)).forEach { bad ->
            assertFailsWith<IllegalArgumentException>(bad) { certificatePins(point(bad, backup)) }
        }
    }

    @Test
    fun pinsNeedHttps() {
        assertFailsWith<IllegalArgumentException> { certificatePins(point(current, backup, baseUrl = "http://api.example.com/")) }
    }
}
