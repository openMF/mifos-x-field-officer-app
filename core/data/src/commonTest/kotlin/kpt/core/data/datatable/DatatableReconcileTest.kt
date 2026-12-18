/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.datatable

import kotlinx.serialization.json.JsonPrimitive
import kpt.core.model.datatable.DatatableEntry
import kpt.core.model.datatable.DatatableField
import kpt.core.model.datatable.DatatableFieldType
import kpt.core.model.datatable.DatatableForm
import kpt.core.model.datatable.DatatableOption
import kpt.core.model.utils.ApiDateFormatter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [reconcileDatatables] re-checks a kept loan application's datatable rows against the product's
 * CURRENT schema at send time — the guard behind "auto-send, re-fetch at replay".
 */
class DatatableReconcileTest {

    private fun field(
        name: String,
        type: DatatableFieldType = DatatableFieldType.TEXT_LINE,
        required: Boolean = false,
        options: List<DatatableOption> = emptyList(),
    ) = DatatableField(name = name, label = name, type = type, required = required, maxLength = null, options = options)

    private fun stored(table: String, vararg values: Pair<String, JsonPrimitive>) = DatatableEntry(
        registeredTableName = table,
        data = buildMap {
            put("locale", JsonPrimitive(ApiDateFormatter.LOCALE))
            put("dateFormat", JsonPrimitive(ApiDateFormatter.DATE_FORMAT))
            values.forEach { (k, v) -> put(k, v) }
        },
    )

    @Test
    fun unchangedSchemaKeepsEveryValueAndStaysReadyToSend() {
        val forms = listOf(DatatableForm("CONTACT", listOf(field("PHONE"), field("CITY"))))
        val result = reconcileDatatables(
            listOf(stored("CONTACT", "PHONE" to JsonPrimitive("999"), "CITY" to JsonPrimitive("Pune"))),
            forms,
        )
        val ready = assertReady(result)
        assertEquals(JsonPrimitive("999"), ready.single().data["PHONE"])
        assertEquals(JsonPrimitive("Pune"), ready.single().data["CITY"])
    }

    @Test
    fun aColumnTheProductNoLongerHasIsDropped() {
        val forms = listOf(DatatableForm("CONTACT", listOf(field("PHONE"))))
        val result = reconcileDatatables(
            listOf(stored("CONTACT", "PHONE" to JsonPrimitive("999"), "REMOVED" to JsonPrimitive("x"))),
            forms,
        )
        val row = assertReady(result).single()
        assertEquals(JsonPrimitive("999"), row.data["PHONE"])
        assertTrue("REMOVED" !in row.data, "a column the server no longer has must not be sent")
        assertEquals(JsonPrimitive(ApiDateFormatter.LOCALE), row.data["locale"], "locale is always carried")
    }

    @Test
    fun aColumnThatBecameRequiredWithNoSavedValueNeedsReview() {
        val forms = listOf(
            DatatableForm("CONTACT", listOf(field("PHONE"), field("EMAIL", required = true))),
        )
        // The saved row predates EMAIL being required, so it has no value for it.
        val result = reconcileDatatables(listOf(stored("CONTACT", "PHONE" to JsonPrimitive("999"))), forms)
        val review = result as? DatatableReconcile.NeedsReview
        assertTrue(review != null, "a now-required empty column must send the officer back to the form")
        assertTrue("EMAIL" in review.reason, "the reason names the field to fill: ${review.reason}")
    }

    @Test
    fun aWholeNewRequiredDatatableNeedsReviewButANewOptionalOneIsSentBlank() {
        val required = reconcileDatatables(
            emptyList(),
            listOf(DatatableForm("NEW", listOf(field("CODE", required = true)))),
        )
        assertTrue(required is DatatableReconcile.NeedsReview, "a new required datatable, no saved row → review")

        val optional = reconcileDatatables(
            emptyList(),
            listOf(DatatableForm("NOTES", listOf(field("MEMO")))),
        )
        val row = assertReady(optional).single()
        assertEquals("NOTES", row.registeredTableName)
        assertEquals(
            JsonPrimitive(ApiDateFormatter.DATE_FORMAT),
            row.data["dateFormat"],
            "a blank row still carries dateFormat",
        )
    }

    private fun assertReady(result: DatatableReconcile): List<DatatableEntry> {
        assertTrue(result is DatatableReconcile.Ready, "expected Ready but was $result")
        return result.entries
    }
}
