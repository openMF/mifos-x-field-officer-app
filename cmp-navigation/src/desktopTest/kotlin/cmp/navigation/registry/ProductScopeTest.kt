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

import kpt.core.model.access.AppFeature
import kpt.core.model.access.PermissionCatalogue
import kpt.core.model.access.PermissionGrouping
import kpt.core.model.access.ProductScope
import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

/**
 * Keeps the product scope list honest (`core/model/permission-catalogue/scope.tsv`, report `SCOPE.md`).
 *
 * Every Fineract permission — the whole server catalogue — has exactly one status. "Implemented" is
 * never written down: it is what the code asks access for — so a row cannot claim a status the code
 * has already overtaken, and a permission cannot be silently forgotten. `scope.py` applies the same
 * rules and writes the report.
 */
class ProductScopeTest {

    private val root = File("..").canonicalFile
    private val folder = File(root, "core/model/permission-catalogue")

    private val catalogue: Set<Pair<String, String>> =
        PermissionCatalogue.rows.map { it.feature.entityName to it.action.actionName }.toSet()

    /** What the code asks access for — the same shapes `scope.py` reads. */
    private val implemented: Set<Pair<String, String>> by lazy {
        val pair = Regex("""AppFeature\.([A-Z_]+)\s*,\s*UserAction\.([A-Z_]+)""")
        val read = Regex("""(?:FlowEntry|canView|\b[A-Z][A-Z_]+)\(AppFeature\.([A-Z_]+)\)""")
        val reports = Regex("""\bcanRunReports\(\)""")
        // The report list asks for each report by name: that one check implements every report's READ.
        val eachReport = Regex("""\bcanRunReport\(""")
        val reportReads = PermissionCatalogue.rows
            .filter { it.grouping == PermissionGrouping.REPORT && it.feature != AppFeature.REPORT }
            .map { it.feature.entityName to it.action.actionName }
        listOf("feature", "cmp-navigation/src/commonMain")
            .flatMap { File(root, it).walkTopDown().filter(::isSource).toList() }
            .flatMap { file ->
                val text = file.readText()
                pair.findAll(text).map { it.groupValues[1] to it.groupValues[2] }.toList() +
                    read.findAll(text).map { it.groupValues[1] to "READ" }.toList() +
                    (if (reports.containsMatchIn(text)) listOf("REPORT" to "READ") else emptyList()) +
                    (if (eachReport.containsMatchIn(text)) reportReads else emptyList())
            }
            .filter { it in catalogue }
            .toSet()
    }

    private data class Row(val line: Int, val key: Pair<String, String>, val status: String, val note: String)

    private val rows: List<Row> by lazy {
        File(folder, "scope.tsv").readLines().mapIndexedNotNull { index, line ->
            if (line.isBlank() || line.startsWith("#")) return@mapIndexedNotNull null
            val cells = line.split("\t") + List(4) { "" }
            Row(index + 1, cells[0] to cells[1], cells[2], cells[3].trim())
        }
    }

    @Test
    fun everyRowIsACataloguePermissionWithAValidStatusAndNote() {
        val problems = rows.mapNotNull { row ->
            val where = "scope.tsv:${row.line} ${row.key.second} ${row.key.first}"
            when {
                row.key !in catalogue -> "$where: not a catalogue permission"
                row.status !in LISTED -> "$where: status must be one of $LISTED"
                row.status == "planned" && !TICKET.containsMatchIn(row.note) -> "$where: planned needs a ticket or PR"
                row.status in NEEDS_NOTE && row.note.isEmpty() -> "$where: ${row.status} needs a note"
                else -> null
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun aRowTheCodeAlreadyImplementsIsRemoved() {
        val overtaken = rows.filter { it.key in implemented }.map { "scope.tsv:${it.line} ${it.key}" }
        assertTrue(overtaken.isEmpty(), "implemented in code — remove these rows:\n${overtaken.joinToString("\n")}")
    }

    @Test
    fun everyCataloguePermissionHasExactlyOneStatus() {
        val listed = rows.map { it.key }
        val duplicated = listed.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        val missing = catalogue - implemented - listed.toSet()
        assertTrue(duplicated.isEmpty(), "listed twice: $duplicated")
        assertTrue(missing.isEmpty(), "no status — implement or add a scope.tsv row: $missing")
    }

    @Test
    fun theReportIsCurrent() {
        // The totals table is the report's summary; a changed count means scope.py was not re-run.
        val report = File(folder, "SCOPE.md").readText()
        val counts = rows.groupingBy { it.status }.eachCount() + ("implemented" to implemented.size)
        LABELS.forEach { (status, label) ->
            val expected = "| $label | ${counts[status] ?: 0} |"
            assertTrue(expected in report, "SCOPE.md is out of date ($expected) — run permission-catalogue/scope.py")
        }
    }

    @Test
    fun theRunTimeScopeIsCurrent() {
        // The app reads the same statuses at run time (ProductScope, for All features); a change to
        // the code or scope.tsv without re-running scope.py would show users a stale flow.
        val listed = rows.associate { it.key to it.status }
        val stale = ProductScope.entries.mapNotNull { entry ->
            val key = entry.feature.entityName to entry.action.actionName
            val expected = if (key in implemented) "implemented" else listed[key]
            val actual = entry.status.name.lowercase().replace('_', '-')
            if (actual == expected) null else "$key: app has $actual, scope list says $expected"
        }
        assertTrue(
            stale.isEmpty(),
            "ProductScopeGenerated.kt is out of date — run scope.py:\n${stale.joinToString("\n")}",
        )
        assertTrue(ProductScope.entries.size == catalogue.size, "ProductScope must cover every catalogue permission")
    }

    private fun isSource(file: File): Boolean =
        file.isFile && file.extension == "kt" && "/build/" !in file.path && "/src/commonMain/" in file.path

    private companion object {
        val LISTED = setOf("built-ungated", "planned", "backlog", "not-in-app")
        val NEEDS_NOTE = setOf("built-ungated", "not-in-app")
        val TICKET = Regex("""MIFOSAC-\d+|#\d+""")
        val LABELS = mapOf(
            "implemented" to "Implemented",
            "built-ungated" to "Built, not gated",
            "planned" to "Planned",
            "backlog" to "Backlog",
            "not-in-app" to "Not in this app",
        )
    }
}
