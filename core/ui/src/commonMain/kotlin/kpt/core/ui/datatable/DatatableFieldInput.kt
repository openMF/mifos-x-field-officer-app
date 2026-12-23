/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.datatable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.fieldofficer.component.AppDatePickerTextField
import kpt.core.designsystem.fieldofficer.component.AppOutlinedTextField
import kpt.core.designsystem.fieldofficer.component.AppTextFieldDropdown
import kpt.core.model.datatable.DatatableField
import kpt.core.model.datatable.DatatableFieldError
import kpt.core.model.datatable.DatatableFieldType
import kpt.core.model.datatable.DatatableForm
import kpt.core.model.utils.ApiDateFormatter
import kpt.core.ui.generated.resources.Res
import kpt.core.ui.generated.resources.core_ui_datatable_cancel
import kpt.core.ui.generated.resources.core_ui_datatable_clear
import kpt.core.ui.generated.resources.core_ui_datatable_none
import kpt.core.ui.generated.resources.core_ui_datatable_not_a_date
import kpt.core.ui.generated.resources.core_ui_datatable_not_a_number
import kpt.core.ui.generated.resources.core_ui_datatable_required
import kpt.core.ui.generated.resources.core_ui_datatable_select
import kpt.core.ui.generated.resources.core_ui_datatable_too_long
import kpt.core.ui.generated.resources.core_ui_datatable_unknown_option
import org.jetbrains.compose.resources.stringResource

/**
 * Every field of [form], one below another.
 *
 * [values] and [errors] are keyed by field name; [onValueChange] receives a field name and its new raw
 * value in the format `kpt.core.data.datatable.validate` reads.
 */
@Composable
fun DatatableFormFields(
    form: DatatableForm,
    values: Map<String, String>,
    errors: Map<String, DatatableFieldError>,
    onValueChange: (field: String, value: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
        form.fields.forEach { field ->
            DatatableFieldInput(
                field = field,
                value = values[field.name].orEmpty(),
                error = errors[field.name],
                onValueChange = { onValueChange(field.name, it) },
                modifier = Modifier.fillMaxWidth().testTag(DatatableTestTags.field(form.name, field.name)),
            )
        }
    }
}

/**
 * The input for one datatable [field]: a text field, number field, date picker, checkbox or dropdown.
 *
 * [value] is the raw value: text as typed, a date as the epoch milliseconds of UTC midnight, a boolean as
 * `true` or `false`, and a code as the chosen option's id.
 */
@Composable
fun DatatableFieldInput(
    field: DatatableField,
    value: String,
    error: DatatableFieldError?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val marked = field.required && field.type != DatatableFieldType.BOOLEAN
    val label = field.label.humanize() + if (marked) REQUIRED_MARK else ""
    val errorText = error?.let { errorMessage(it, field) }

    when (field.type) {
        DatatableFieldType.BOOLEAN -> Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = KptTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = value == "true",
                onCheckedChange = { onValueChange(it.toString()) },
            )
        }

        DatatableFieldType.CODE -> CodeInput(field, value, label, errorText, onValueChange, modifier)

        DatatableFieldType.DATE -> DatatableDateInput(
            value = value,
            label = label,
            errorText = errorText,
            clearable = !field.required,
            onValueChange = onValueChange,
            modifier = modifier,
        )

        DatatableFieldType.TEXT_LINE,
        DatatableFieldType.TEXT_BLOCK,
        DatatableFieldType.INTEGER,
        DatatableFieldType.DECIMAL,
        -> AppOutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            keyboardType = field.type.keyboardType(),
            singleLine = field.type != DatatableFieldType.TEXT_BLOCK,
            maxLines = if (field.type == DatatableFieldType.TEXT_BLOCK) TEXT_BLOCK_MAX_LINES else 1,
            isError = error != null,
            errorText = errorText,
            modifier = modifier,
        )
    }
}

/** Test tags for datatable inputs. */
object DatatableTestTags {
    /** The tag of the input for [column] of datatable [table], e.g. `datatable:DATOS_CONTACTO:TELEFONO_FIJO`. */
    fun field(table: String, column: String): String = "datatable:$table:$column"
}

/** A code lookup dropdown; an optional field offers a first "None" entry that clears the value. */
@Composable
private fun CodeInput(
    field: DatatableField,
    value: String,
    label: String,
    errorText: String?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val noneLabel = stringResource(Res.string.core_ui_datatable_none)
    val labels = field.options.map { it.label }
    val offered = if (field.required) labels else listOf(noneLabel) + labels
    val offset = if (field.required) 0 else 1
    AppTextFieldDropdown(
        value = field.options.firstOrNull { it.id.toString() == value }?.label.orEmpty(),
        onOptionSelected = { index, _ ->
            if (index < offset) {
                onValueChange("")
            } else {
                field.options.getOrNull(index - offset)?.let { onValueChange(it.id.toString()) }
            }
        },
        options = offered,
        label = label,
        errorMessage = errorText,
        modifier = modifier,
    )
}

/** A date field; when [clearable], the picker offers Clear, which empties the value, besides Cancel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatatableDateInput(
    value: String,
    label: String,
    errorText: String?,
    clearable: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    AppDatePickerTextField(
        value = value.toLongOrNull()?.let(ApiDateFormatter::formatUtcDayForApi).orEmpty(),
        label = label,
        errorMessage = errorText,
        openDatePicker = { open = true },
        modifier = modifier,
    )
    if (open) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = value.toLongOrNull())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picker.selectedDateMillis?.let { onValueChange(it.toString()) }
                        open = false
                    },
                ) { Text(stringResource(Res.string.core_ui_datatable_select)) }
            },
            dismissButton = {
                Row {
                    if (clearable && value.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                onValueChange("")
                                open = false
                            },
                        ) { Text(stringResource(Res.string.core_ui_datatable_clear)) }
                    }
                    TextButton(onClick = { open = false }) {
                        Text(stringResource(Res.string.core_ui_datatable_cancel))
                    }
                }
            },
        ) { DatePicker(state = picker) }
    }
}

@Composable
private fun errorMessage(error: DatatableFieldError, field: DatatableField): String = when (error) {
    DatatableFieldError.REQUIRED -> stringResource(Res.string.core_ui_datatable_required)
    DatatableFieldError.NOT_A_NUMBER -> stringResource(Res.string.core_ui_datatable_not_a_number)
    DatatableFieldError.NOT_A_DATE -> stringResource(Res.string.core_ui_datatable_not_a_date)
    DatatableFieldError.TOO_LONG -> stringResource(Res.string.core_ui_datatable_too_long, field.maxLength ?: 0)
    DatatableFieldError.UNKNOWN_OPTION -> stringResource(Res.string.core_ui_datatable_unknown_option)
}

private fun DatatableFieldType.keyboardType(): KeyboardType = when (this) {
    DatatableFieldType.INTEGER -> KeyboardType.Number
    DatatableFieldType.DECIMAL -> KeyboardType.Decimal
    else -> KeyboardType.Text
}

/** `NOMBRE_RAZON_SOCIAL` -> `Nombre razon social` — M3 sentence case for an UPPER snake_case name. */
private fun String.humanize(): String {
    val spaced = replace('_', ' ').trim()
    if (spaced.isEmpty()) return spaced
    return spaced.lowercase().replaceFirstChar { it.uppercase() }
}

/** Appended to the label of a field that must be filled in. */
private const val REQUIRED_MARK = " *"

/** The visible lines of a multi-line text field. */
private const val TEXT_BLOCK_MAX_LINES = 4
