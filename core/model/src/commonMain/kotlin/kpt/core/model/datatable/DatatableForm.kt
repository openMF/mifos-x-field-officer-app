/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.datatable

/** A datatable an officer fills in: its registered name and the fields that take input. */
data class DatatableForm(
    /** The datatable's registered name, e.g. `DATOS_CONTACTO`. */
    val name: String,
    /** The fields to fill in, in the server's column order; empty when every column is server-filled. */
    val fields: List<DatatableField>,
)

/** One fillable column of a [DatatableForm]. */
data class DatatableField(
    /** The column name the value is sent under, e.g. `STATE_cd_ESTADO`. */
    val name: String,
    /**
     * The column name without its code suffix, e.g. `STATE`; when two columns would share it, the code
     * follows in parentheses, e.g. `RANGO_ANIOS (EXPERIENCIA_EN_ANIOS)`.
     */
    val label: String,
    /** The kind of input the column takes. */
    val type: DatatableFieldType,
    /** True when the column is `NOT NULL`. */
    val required: Boolean,
    /** The maximum number of characters for [DatatableFieldType.TEXT_LINE]; null when unbounded. */
    val maxLength: Int?,
    /** The choices for [DatatableFieldType.CODE]; empty for every other type. */
    val options: List<DatatableOption>,
)

/** The kinds of input a datatable column takes. */
enum class DatatableFieldType {
    /** A single line of text (`STRING`). */
    TEXT_LINE,

    /** Free text over several lines (`TEXT`). */
    TEXT_BLOCK,

    /** A whole number (`INTEGER`). */
    INTEGER,

    /** A decimal number (`DECIMAL`, `FLOAT`). */
    DECIMAL,

    /** A calendar date (`DATE`). */
    DATE,

    /** A yes or no switch (`BOOLEAN`). */
    BOOLEAN,

    /** One of the column's code values (`CODELOOKUP`, `CODEVALUE`). */
    CODE,
}

/** One choice of a [DatatableFieldType.CODE] field. */
data class DatatableOption(
    /** The code value id sent to the server, e.g. `373`. */
    val id: Int,
    /** The code value's display text. */
    val label: String,
)

/** Why a datatable field value is refused. */
enum class DatatableFieldError {
    /** A required field is empty. */
    REQUIRED,

    /** An [DatatableFieldType.INTEGER] or [DatatableFieldType.DECIMAL] value does not parse. */
    NOT_A_NUMBER,

    /** A [DatatableFieldType.DATE] value is not epoch milliseconds. */
    NOT_A_DATE,

    /** A [DatatableFieldType.TEXT_LINE] value is longer than [DatatableField.maxLength]. */
    TOO_LONG,

    /** A [DatatableFieldType.CODE] value is not one of the field's option ids. */
    UNKNOWN_OPTION,
}
