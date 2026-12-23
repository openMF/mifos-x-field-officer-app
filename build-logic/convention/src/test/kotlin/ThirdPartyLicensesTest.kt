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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** AboutLibraries export → the committed `THIRD_PARTY_LICENSES.md` inventory. */
class ThirdPartyLicensesTest {

    private fun export(version: String = "1.0.0") = """
        {
          "libraries": [
            { "uniqueId": "org.zed:zed", "artifactVersion": "$version", "name": "Zed", "licenses": ["MIT"] },
            { "uniqueId": "org.alpha:alpha", "artifactVersion": "$version", "name": "Alpha | Core",
              "licenses": ["LGPL-2.1-or-later", "Apache-2.0"] }
          ],
          "licenses": {
            "MIT": { "name": "MIT License", "url": "https://spdx.org/licenses/MIT.html" },
            "Apache-2.0": { "name": "Apache License 2.0", "url": "https://spdx.org/licenses/Apache-2.0.html" },
            "LGPL-2.1-or-later": { "name": "LGPL 2.1 or later" }
          }
        }
    """

    @Test
    fun listsEveryLibraryWithItsLicenceSortedByArtifact() {
        val text = renderThirdPartyLicenses(export())
        assertTrue("## Libraries (2)" in text)
        assertTrue(text.indexOf("`org.alpha:alpha`") < text.indexOf("`org.zed:zed`"))
        assertTrue("| Zed | `org.zed:zed` | [MIT License](https://spdx.org/licenses/MIT.html) |" in text)
    }

    @Test
    fun dualLicensedLibraryReadsAsEitherAndCountsUnderBoth() {
        val text = renderThirdPartyLicenses(export())
        assertTrue("LGPL 2.1 or later or [Apache License 2.0](https://spdx.org/licenses/Apache-2.0.html)" in text)
        assertTrue("| LGPL 2.1 or later | 1 |" in text)
        assertTrue("| [Apache License 2.0](https://spdx.org/licenses/Apache-2.0.html) | 1 |" in text)
    }

    @Test
    fun aPipeInALibraryNameDoesNotBreakTheTable() {
        assertTrue("| Alpha \\| Core |" in renderThirdPartyLicenses(export()))
    }

    // A version bump alone must not move the committed file — only a library or licence change does.
    @Test
    fun versionIsNotPartOfTheInventory() {
        assertEquals(renderThirdPartyLicenses(export("1.0.0")), renderThirdPartyLicenses(export("2.0.0")))
        assertFalse("1.0.0" in renderThirdPartyLicenses(export()))
    }

    // Compose Desktop resolves a runtime for the machine running the build. The inventory must read
    // the same on a macOS laptop and the Linux CI runner, or the check can only pass on one of them.
    @Test
    fun hostSpecificDesktopRuntimeReadsTheSameOnEveryBuildMachine() {
        fun export(os: String, osName: String) = """
            {
              "libraries": [
                { "uniqueId": "org.jetbrains.skiko:skiko-awt-runtime-$os", "name": "Skiko JVM Runtime for $osName",
                  "licenses": ["Apache-2.0"] },
                { "uniqueId": "org.jetbrains.compose.desktop:desktop-jvm-$os", "name": "Compose Desktop",
                  "licenses": ["Apache-2.0"] }
              ],
              "licenses": { "Apache-2.0": { "name": "Apache License 2.0" } }
            }
        """
        val mac = renderThirdPartyLicenses(export("macos-arm64", "MacOS Arm64"))
        assertEquals(mac, renderThirdPartyLicenses(export("linux-x64", "Linux X64")))
        assertEquals(mac, renderThirdPartyLicenses(export("windows-x64", "Windows X64")))
        assertTrue("| Skiko JVM Runtime | `org.jetbrains.skiko:skiko-awt-runtime-<host>` |" in mac)
    }

    @Test
    fun differenceNamesTheLinesThatMoved() {
        val text = inventoryDifference(committed = "a\nold\nb\n", current = "a\nnew\nb\n")
        assertTrue("- old" in text && "+ new" in text)
        assertFalse("a" in text.lines())
    }
}
