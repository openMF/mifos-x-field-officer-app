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
import kpt.core.model.access.SpecialPermission
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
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
    fun theBarIsHomeClientsCollectInboxReportsInThatOrder() {
        // D4 (MIFOSAC-860, ui.yaml#navigation): Centers and Groups left the bar; search reaches them.
        assertEquals(
            listOf(AuthenticatedNavBarTabItem.HomeTab.testTag, "ClientTab", "CollectTab", "InboxTab", "ReportsTab"),
            ForkTabRegistry.tabs.map { it.testTag },
        )
    }

    @Test
    fun everyTabStartsOnARouteWithoutArguments() {
        // The shell draws the bar only on a tab root, matched by route string. A start destination with an argument
        // registers as `Route?arg={arg}` and never matches, so the bar vanished on that tab (device-found 2026-12-09:
        // the Inbox tab, whose start was CheckerInboxRoute(reschedules)).
        val withArguments = ForkTabRegistry.tabs.filter { tab ->
            val route = Class.forName(tab.startDestinationRoute).kotlin
            route.objectInstance == null
        }.map { it.testTag }
        assertEquals(emptyList(), withArguments, "tabs whose start destination takes arguments")
    }

    @Test
    fun aTabTheUserCannotReadIsNotShown() {
        val tags = ForkTabRegistry.visibleTabs(Access(setOf("READ_CLIENT"))).map { it.testTag }
        assertEquals(listOf(AuthenticatedNavBarTabItem.HomeTab.testTag, "ClientTab"), tags)
    }

    @Test
    fun aFieldOfficerSeesCollectAndReportsButNoInbox() {
        val officer = Access(setOf("READ_CLIENT", "READ_COLLECTIONSHEET", "READ_REPORT", "READ_Active Loans"))
        assertEquals(
            listOf(AuthenticatedNavBarTabItem.HomeTab.testTag, "ClientTab", "CollectTab", "ReportsTab"),
            ForkTabRegistry.visibleTabs(officer).map { it.testTag },
        )
    }

    @Test
    fun anyCheckerRightShowsTheInbox() {
        val supervisor = Access(setOf("READ_CLIENT", "APPROVE_LOAN_CHECKER"))
        assertTrue("InboxTab" in ForkTabRegistry.visibleTabs(supervisor).map { it.testTag })
    }

    @Test
    fun anAdministratorSeesEveryTab() {
        assertTrue(ForkTabRegistry.visibleTabs(Access(setOf("ALL_FUNCTIONS"))) == ForkTabRegistry.tabs)
    }

    @Test
    fun noFeatureNamesARawPermissionCode() {
        // Access is decided by catalogue feature + action, never by a string a typo can break.
        val codes = PermissionCatalogue.rows.map { it.code }.toSet() +
            SpecialPermission.entries.map { it.code }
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
