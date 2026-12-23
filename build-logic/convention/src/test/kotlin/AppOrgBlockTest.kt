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
import kotlin.test.assertTrue

/**
 * Pins the `AppOrg` block `syncForkConfig` generates from `app-profile/app.yaml#org.name` — the organisation a
 * brand line shows next to the app name ("{app} · {organisation}").
 */
class AppOrgBlockTest {

    @Test
    fun theNameComesFromOrgName() {
        val block = appOrgBlock(mapOf("org" to mapOf("name" to "Mifos Initiative")))
        assertTrue(block.contains("const val NAME: String = \"Mifos Initiative\""), block)
    }

    @Test
    fun aMissingOrBlankNameIsEmptyNotAPlaceholder() {
        // A profile with no organisation must not ship "Organization" or the template's name: callers drop the
        // separator on an empty name.
        listOf(
            emptyMap(),
            mapOf("org" to null),
            mapOf("org" to mapOf<String, Any?>()),
            mapOf("org" to mapOf("name" to "   ")),
        ).forEach { profile ->
            assertTrue(appOrgBlock(profile).contains("const val NAME: String = \"\""), profile.toString())
        }
    }

    @Test
    fun theNameIsTrimmedAndEscaped() {
        val block = appOrgBlock(mapOf("org" to mapOf("name" to "  Banco \"Arin\" \$Coop\\  ")))
        assertTrue(block.contains("const val NAME: String = \"Banco \\\"Arin\\\" \\\$Coop\\\\\""), block)
    }

    @Test
    fun theBlockIsDelimitedBySentinels() {
        val block = appOrgBlock(mapOf("org" to mapOf("name" to "Mifos Initiative")))
        assertTrue(block.startsWith(APP_ORG_BEGIN), block)
        assertTrue(block.trimEnd().endsWith(APP_ORG_END), block)
        assertEquals(1, Regex("const val NAME").findAll(block).count())
    }
}
