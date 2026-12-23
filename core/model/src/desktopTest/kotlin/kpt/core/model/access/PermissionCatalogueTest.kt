/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.access

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The app's catalogue against the server's: `permission-catalogue/fineract-permissions.json` is
 * `GET /v1/permissions`. A row the server does not have, or a server row the app lost, fails here —
 * so a Fineract upgrade that renames a permission is caught by refreshing the snapshot, not by a
 * button that silently disappears.
 */
class PermissionCatalogueTest {

    @Serializable
    private data class ServerRow(
        val grouping: String,
        val entityName: String? = null,
        val actionName: String? = null,
        val code: String,
    )

    private val server: List<ServerRow> = Json.decodeFromString(
        File("permission-catalogue/fineract-permissions.json").readText(),
    )

    /**
     * Rows the server files under the wrong entity or action (two rows would share a pair); the
     * generator corrects each from its own code. Listed here so a new server mislabel fails loudly.
     */
    private val corrected = mapOf(
        "UPDATE_SHAREACCOUNT" to ("SHAREACCOUNT" to "UPDATE"),
        "UPDATE_SHAREPRODUCT" to ("SHAREPRODUCT" to "UPDATE"),
        "READ_RATE" to ("RATE" to "READ"),
        "DELETE_ACCOUNTNUMBERFORMAT" to ("ACCOUNTNUMBERFORMAT" to "DELETE"),
        "CREATE_PROVISIONJOURNALENTRIES" to ("PROVISIONINGENTRIES" to "CREATEJOURNALENTRY"),
        "REGISTER_SURVEY" to ("SURVEY" to "REGISTER"),
    )

    @Test
    fun everyAppRowIsAServerRowFieldForField() {
        val serverRows = server.associateBy { it.code }
        PermissionCatalogue.rows.forEach { row ->
            val match = serverRows[row.code]?.let { server ->
                val fix = corrected[server.code]
                if (fix == null) server else server.copy(entityName = fix.first, actionName = fix.second)
            }
            assertEquals(
                ServerRow(row.grouping.key, row.feature.entityName, row.action.actionName, row.code),
                match,
                "${row.code} does not match the server catalogue",
            )
        }
    }

    @Test
    fun theWholeServerCatalogueIsInTheApp() {
        // One source of truth for every permission, implemented or not: each server row is a
        // catalogue row, or — with no entity — a SpecialPermission.
        val appCodes = PermissionCatalogue.rows.map { it.code }.toSet()
        val specials = SpecialPermission.entries.map { it.code }.toSet()
        val missing = server.filter { row ->
            if (row.entityName == null) row.code !in specials else row.code !in appCodes
        }
        assertTrue(missing.isEmpty(), "server rows missing from the app catalogue — regenerate: $missing")
        assertEquals(server.size, appCodes.size + specials.size)
    }

    @Test
    fun aReportIsAFeatureNamedAfterIt() {
        // A report's permission is READ_<report name>; the enum keeps the server's name verbatim.
        assertEquals("Balance Sheet", AppFeature.BALANCE_SHEET.entityName)
        assertEquals("READ_Balance Sheet", PermissionCatalogue.find(AppFeature.BALANCE_SHEET, UserAction.READ)?.code)
    }

    @Test
    fun eachFeatureAndActionPairNamesOneRow() {
        val pairs = PermissionCatalogue.rows.groupBy { it.feature to it.action }
        assertTrue(pairs.values.all { it.size == 1 })
        assertEquals("APPROVE_LOAN", PermissionCatalogue.find(AppFeature.LOAN, UserAction.APPROVE)?.code)
    }

    @Test
    fun aPairTheServerDoesNotDefineIsNotFound() {
        assertNull(PermissionCatalogue.find(AppFeature.LOAN, UserAction.DEPOSIT))
    }
}
