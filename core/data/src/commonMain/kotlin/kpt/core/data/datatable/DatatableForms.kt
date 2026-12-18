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
import kpt.core.model.datatable.ColumnHeader
import kpt.core.model.datatable.ColumnValue
import kpt.core.model.datatable.DataTable
import kpt.core.model.datatable.DatatableEntry
import kpt.core.model.datatable.DatatableField
import kpt.core.model.datatable.DatatableFieldError
import kpt.core.model.datatable.DatatableFieldType
import kpt.core.model.datatable.DatatableForm
import kpt.core.model.datatable.DatatableOption
import kpt.core.model.utils.ApiDateFormatter

/**
 * The form an officer fills in for this datatable, or null when it has no registered name.
 *
 * Leaves out the primary key, [foreignKeyColumn] (e.g. `loan_id`), the audit timestamps and any column
 * whose display type takes no input here (`DATETIME`, `TIME`, `BINARY`).
 */
fun DataTable.toForm(foreignKeyColumn: String): DatatableForm? {
    val name = registeredTableName?.takeIf { it.isNotBlank() } ?: return null
    val fields = columnHeaderData.mapNotNull { it.toField(foreignKeyColumn) }
    return DatatableForm(name = name, fields = fields.withDistinctLabels())
}

/**
 * These fields, with the code appended to every label two or more fields share, e.g.
 * `RANGO_ANIOS (EXPERIENCIA_EN_ANIOS)`.
 */
private fun List<DatatableField>.withDistinctLabels(): List<DatatableField> {
    val shared = groupingBy { it.label }.eachCount().filterValues { it > 1 }.keys
    return map { field ->
        if (field.label in shared && CODE_SUFFIX in field.name) {
            field.copy(label = "${field.label} (${field.name.substringAfter(CODE_SUFFIX)})")
        } else {
            field
        }
    }
}

/**
 * The refused fields by field name; empty when every value is acceptable.
 *
 * [values] holds raw input by field name: text and numbers as typed, a date as the epoch milliseconds
 * of UTC midnight on that day, a boolean as `true` or `false`, and a code as the chosen option's id.
 */
fun DatatableForm.validate(values: Map<String, String>): Map<String, DatatableFieldError> = buildMap {
    fields.forEach { field -> field.error(values.raw(field))?.let { put(field.name, it) } }
}

/**
 * The row to send for this form, from raw [values] in the format [validate] reads.
 *
 * Always carries `locale` and `dateFormat`, and leaves out empty or unparseable values. A form with no
 * values still yields an entry, because the server requires one per checked datatable.
 */
fun DatatableForm.toEntry(values: Map<String, String>): DatatableEntry = DatatableEntry(
    registeredTableName = name,
    data = buildMap {
        put(LOCALE_KEY, JsonPrimitive(ApiDateFormatter.LOCALE))
        put(DATE_FORMAT_KEY, JsonPrimitive(ApiDateFormatter.DATE_FORMAT))
        fields.forEach { field -> field.wireValue(values.raw(field))?.let { put(field.name, it) } }
    },
)

/** The outcome of re-checking saved datatable rows against the product's datatables as they are NOW. */
sealed interface DatatableReconcile {
    /** The saved rows still fit the current schema — pruned + re-ordered, ready to send. */
    data class Ready(
        /** The reconciled rows, in the server's current datatable order. */
        val entries: List<DatatableEntry>,
    ) : DatatableReconcile

    /** The datatables changed so the saved input no longer fits — the officer resumes to re-enter. */
    data class NeedsReview(
        /** How it no longer fits — names the datatable and the fields to fill. */
        val reason: String,
    ) : DatatableReconcile
}

/**
 * Re-check datatable rows [stored] in a kept application against [forms] — the product's required
 * datatables as the server reports them NOW, re-fetched at send time (an officer may have changed
 * the product's entity checks while the application waited offline).
 *
 * - A column that no longer exists is DROPPED (the server rejects an unknown column).
 * - A datatable that is new since the draft was saved is added as a blank row when it has no required
 *   field, or is a [NeedsReview] when it does.
 * - A column that has BECOME required but carries no saved value is a [NeedsReview].
 *
 * [NeedsReview] is not a failure — the kept application simply needs the officer to open it (which
 * re-fetches the template and re-renders the datatable pages) and fill what the new schema asks.
 */
fun reconcileDatatables(stored: List<DatatableEntry>, forms: List<DatatableForm>): DatatableReconcile {
    val byName = stored.associateBy { it.registeredTableName }
    val entries = forms.map { form ->
        val saved = byName[form.name]?.data
        val missing = form.fields.filter { it.required && (saved?.isBlankAt(it.name) != false) }
        if (missing.isNotEmpty()) {
            return DatatableReconcile.NeedsReview("“${form.name}” now needs ${missing.joinToString { it.label }}")
        }
        DatatableEntry(
            registeredTableName = form.name,
            data = buildMap {
                // Always carry locale + dateFormat, as the server requires on every checked row.
                put(LOCALE_KEY, saved?.get(LOCALE_KEY) ?: JsonPrimitive(ApiDateFormatter.LOCALE))
                put(DATE_FORMAT_KEY, saved?.get(DATE_FORMAT_KEY) ?: JsonPrimitive(ApiDateFormatter.DATE_FORMAT))
                // Keep only values for columns the schema STILL has — a vanished column is dropped.
                form.fields.forEach { field -> saved?.get(field.name)?.let { put(field.name, it) } }
            },
        )
    }
    return DatatableReconcile.Ready(entries)
}

/** True when this row has no usable value for [column] — absent, or a blank string. */
private fun Map<String, JsonPrimitive>.isBlankAt(column: String): Boolean =
    this[column].let { it == null || it.content.isBlank() }

private fun Map<String, String>.raw(field: DatatableField): String = this[field.name]?.trim().orEmpty()

private fun ColumnHeader.toField(foreignKeyColumn: String): DatatableField? {
    val column = dataTableColumnName?.takeIf { it.isNotBlank() && !isServerFilled(it, foreignKeyColumn) }
    val type = fieldTypeOf(columnDisplayType)
    return if (column == null || type == null) {
        null
    } else {
        DatatableField(
            name = column,
            label = column.substringBefore(CODE_SUFFIX),
            type = type,
            required = columnNullable == false,
            maxLength = columnLength?.takeIf { type == DatatableFieldType.TEXT_LINE && it > 0 },
            options = if (type == DatatableFieldType.CODE) columnValues.mapNotNull { it.toOption() } else emptyList(),
        )
    }
}

private fun ColumnHeader.isServerFilled(column: String, foreignKeyColumn: String): Boolean =
    columnPrimaryKey == true ||
        column.equals(foreignKeyColumn, ignoreCase = true) ||
        column.lowercase() in AUDIT_COLUMNS

private fun ColumnValue.toOption(): DatatableOption? {
    val id = id ?: return null
    return DatatableOption(id = id, label = value ?: id.toString())
}

private fun fieldTypeOf(displayType: String?): DatatableFieldType? = when (displayType?.uppercase()) {
    "STRING" -> DatatableFieldType.TEXT_LINE
    "TEXT" -> DatatableFieldType.TEXT_BLOCK
    "INTEGER" -> DatatableFieldType.INTEGER
    "DECIMAL", "FLOAT" -> DatatableFieldType.DECIMAL
    "DATE" -> DatatableFieldType.DATE
    "BOOLEAN" -> DatatableFieldType.BOOLEAN
    "CODELOOKUP", "CODEVALUE" -> DatatableFieldType.CODE
    else -> null
}

private fun DatatableField.error(raw: String): DatatableFieldError? = if (raw.isEmpty()) {
    DatatableFieldError.REQUIRED.takeIf { required && type != DatatableFieldType.BOOLEAN }
} else {
    when (type) {
        DatatableFieldType.TEXT_LINE ->
            DatatableFieldError.TOO_LONG.takeIf { maxLength?.let { raw.length > it } == true }
        DatatableFieldType.TEXT_BLOCK, DatatableFieldType.BOOLEAN -> null
        DatatableFieldType.INTEGER ->
            DatatableFieldError.NOT_A_NUMBER.takeUnless { INTEGER_PATTERN.matches(raw) && raw.toLongOrNull() != null }
        DatatableFieldType.DECIMAL -> DatatableFieldError.NOT_A_NUMBER.takeUnless { DECIMAL_PATTERN.matches(raw) }
        DatatableFieldType.DATE -> DatatableFieldError.NOT_A_DATE.takeIf { raw.toLongOrNull() == null }
        DatatableFieldType.CODE ->
            DatatableFieldError.UNKNOWN_OPTION.takeUnless { options.any { it.id.toString() == raw } }
    }
}

private fun DatatableField.wireValue(raw: String): JsonPrimitive? = when (type) {
    DatatableFieldType.BOOLEAN -> JsonPrimitive(raw == "true")
    DatatableFieldType.TEXT_LINE, DatatableFieldType.TEXT_BLOCK -> raw.ifEmpty { null }?.let { JsonPrimitive(it) }
    DatatableFieldType.INTEGER -> raw.toLongOrNull()?.let { JsonPrimitive(it) }
    DatatableFieldType.DECIMAL -> raw.takeIf { DECIMAL_PATTERN.matches(it) }?.let { JsonPrimitive(it) }
    DatatableFieldType.DATE -> raw.toLongOrNull()?.let { JsonPrimitive(ApiDateFormatter.formatUtcDayForApi(it)) }
    DatatableFieldType.CODE -> raw.toIntOrNull()?.let { JsonPrimitive(it) }
}

/** The key the row's number and date locale is sent under. */
private const val LOCALE_KEY = "locale"

/** The key the row's date pattern is sent under. */
private const val DATE_FORMAT_KEY = "dateFormat"

/** The separator between a code column's name and its code, as in `STATE_cd_ESTADO`. */
private const val CODE_SUFFIX = "_cd_"

/** The timestamp columns Fineract fills on every row. */
private val AUDIT_COLUMNS = setOf("created_at", "updated_at")

/** A whole number with an optional sign, e.g. `-12`. */
private val INTEGER_PATTERN = Regex("^-?\\d+$")

/** A plain decimal with an optional sign and fraction, e.g. `1500.75`. */
private val DECIMAL_PATTERN = Regex("^-?\\d+(\\.\\d+)?$")
