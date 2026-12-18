/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.newloan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kpt.core.designsystem.theme.AppTypography
import kpt.core.ui.datatable.DatatableFormFields

/** The page for one checked datatable: its name, then one input per field the officer fills in. */
@Composable
internal fun DatatablePage(
    state: NewLoanApplicationState,
    table: String,
    onAction: (NewLoanApplicationAction) -> Unit,
) {
    val form = state.form(table) ?: return

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        FieldGap()
        Text(
            text = table.humanized(),
            style = AppTypography.titleMedium,
            modifier = Modifier.testTag(NewLoanApplicationTestTags.datatable(table)),
        )
        FieldGap()
        DatatableFormFields(
            form = form,
            values = state.datatableValues(table),
            errors = state.datatableErrors[table].orEmpty(),
            onValueChange = { column, value ->
                onAction(NewLoanApplicationAction.OnDatatableValueChanged(table, column, value))
            },
            modifier = Modifier.fillMaxWidth(),
        )
        FieldGap()
    }
}

/** `DATOS_DE_LA_PERSONA` becomes `DATOS DE LA PERSONA`; datatable names are snake_case identifiers. */
internal fun String.humanized(): String = replace('_', ' ').trim()
