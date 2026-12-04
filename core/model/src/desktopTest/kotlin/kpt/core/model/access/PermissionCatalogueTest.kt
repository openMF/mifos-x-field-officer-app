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
 * `GET /v1/permissions`. A row the server does not have, or a server row for a covered feature the
 * app lost, fails here — so a Fineract upgrade that renames a permission is caught by refreshing
 * the snapshot, not by a button that silently disappears.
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

    @Test
    fun everyAppRowIsAServerRowFieldForField() {
        val serverRows = server.associateBy { it.code }
        PermissionCatalogue.rows.forEach { row ->
            val match = serverRows[row.code]
            assertEquals(
                ServerRow(row.grouping.key, row.feature.entityName, row.action.actionName, row.code),
                match,
                "${row.code} does not match the server catalogue",
            )
        }
    }

    @Test
    fun everyServerRowForACoveredFeatureIsInTheApp() {
        val covered = AppFeature.entries.map { it.entityName }.toSet()
        val appCodes = PermissionCatalogue.rows.map { it.code }.toSet()
        val missing = server.filter { it.entityName in covered }
            // The server mislabels some rows (UPDATE_SHAREACCOUNT says actionName CREATE); where a
            // pair repeats, the generator keeps the ACTION_ENTITY row and skips the other.
            .filterNot { it.isMislabelledDuplicate() }
            .map { it.code }
            .filterNot { it in appCodes }
        assertTrue(missing.isEmpty(), "server rows missing from the app catalogue — regenerate: $missing")
    }

    private fun ServerRow.isMislabelledDuplicate(): Boolean =
        code != "${actionName}_$entityName" &&
            server.count { it.entityName == entityName && it.actionName == actionName } > 1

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
