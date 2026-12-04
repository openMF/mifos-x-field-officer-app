/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.registry

import cmp.navigation.authenticatednavbar.AuthenticatedNavBarTabItem
import kpt.core.model.access.Access
import kpt.core.model.access.PermissionCatalogue
import org.junit.Test
import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Keeps the app flow honest: every entry names a permission the server defines, every fork tab is
 * gated, and no feature decides access with a raw permission string instead of the catalogue.
 */
class AppFlowTest {

    @Test
    fun everyEntryIsAPermissionTheServerDefines() {
        AppFlow.entries.forEach { flow ->
            assertNotNull(
                PermissionCatalogue.find(flow.feature, flow.action),
                "$flow needs ${flow.action} on ${flow.feature}, which the Fineract catalogue does not define",
            )
        }
    }

    @Test
    fun everyForkTabIsGated() {
        // Home is the backbone tab every signed-in user has.
        val backbone = setOf(AuthenticatedNavBarTabItem.HomeTab.testTag)
        val ungated = ForkTabRegistry.tabs.map { it.testTag }
            .filterNot { it in backbone || it in ForkTabRegistry.tabAccess }
        assertTrue(ungated.isEmpty(), "tabs without an AppFlow entry in ForkTabRegistry.tabAccess: $ungated")
    }

    @Test
    fun aTabTheUserCannotReadIsNotShown() {
        val tags = ForkTabRegistry.visibleTabs(Access(setOf("READ_CLIENT"))).map { it.testTag }
        assertTrue(AuthenticatedNavBarTabItem.HomeTab.testTag in tags)
        assertTrue("ClientTab" in tags)
        assertFalse("CenterTab" in tags)
        assertFalse("GroupsTab" in tags)
    }

    @Test
    fun anAdministratorSeesEveryTab() {
        assertTrue(ForkTabRegistry.visibleTabs(Access(setOf("ALL_FUNCTIONS"))) == ForkTabRegistry.tabs)
    }

    @Test
    fun noFeatureNamesARawPermissionCode() {
        // Access is decided by catalogue feature + action, never by a string a typo can break.
        val codes = PermissionCatalogue.rows.map { it.code }.toSet() +
            setOf("ALL_FUNCTIONS", "ALL_FUNCTIONS_READ", "CHECKER_SUPER_USER", "REPORTING_SUPER_USER")
        val literal = Regex("\"([A-Z][A-Z_]+)\"")
        val root = File("..").canonicalFile
        val offenders = listOf("feature", "cmp-navigation/src/commonMain")
            .flatMap { dir -> File(root, dir).walkTopDown().filter { it.isSource() }.toList() }
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    literal.findAll(line).map { it.groupValues[1] }.firstOrNull { it in codes }
                        ?.let { "${file.relativeTo(root)}:${index + 1} \"$it\"" }
                }
            }
        assertTrue(
            offenders.isEmpty(),
            "raw permission codes — use AppFeature + UserAction:\n${offenders.joinToString("\n")}",
        )
    }

    private fun File.isSource(): Boolean =
        isFile && extension == "kt" && "/build/" !in path && "/src/commonMain/" in path
}
