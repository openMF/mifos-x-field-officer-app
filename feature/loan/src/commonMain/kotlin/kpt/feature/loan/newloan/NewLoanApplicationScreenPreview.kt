/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.newloan

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.datatable.DatatableField
import kpt.core.model.datatable.DatatableFieldType
import kpt.core.model.datatable.DatatableForm
import kpt.core.model.datatable.DatatableOption

/*
 * @Preview siblings for the device-free CMP render tier: `AndroidComposablePreviewScanner`
 * discovers these from commonMain and renders them off `desktopTest`. The Koin-bound screen is not
 * previewed; its stateless `*Content` half is. Values are server content, not app copy —
 * `// i18n:skip`.
 */

// i18n:skip — preview fixtures below
private val previewProducts = listOf(
    LoanProductOption(id = 1, name = "Business Loan"),
    LoanProductOption(id = 2, name = "Housing Loan"),
)

@Preview
@Composable
internal fun NewLoanApplicationContentPreview() {
    KptTheme {
        NewLoanApplicationContent(
            state = NewLoanApplicationState(clientId = 42, step = LoanStep.DETAILS),
            products = ScreenState.Content(previewProducts),
            onAction = {},
        )
    }
}

@Preview
@Composable
internal fun NewLoanApplicationContentProductsLoadingPreview() {
    KptTheme {
        NewLoanApplicationContent(
            state = NewLoanApplicationState(clientId = 42),
            products = ScreenState.Loading,
            onAction = {},
        )
    }
}

// Preview fixture: a sample entity datatable the loan product requires at creation. Fineract
// datatable names, column labels and code values are SERVER content (not app copy) — the same
// reason previewProducts above carries server strings. This fixture is the device-free proof that
// the datatable step renders when the loaded template DOES carry one.
// i18n:skip — preview fixtures below (server content)
private const val PREVIEW_CONTACT_NAME = "Contact name"
private const val PREVIEW_RELATIONSHIP = "Relationship"
private const val PREVIEW_YEARS_KNOWN = "Years known"
private const val PREVIEW_SPOUSE = "Spouse"
private const val PREVIEW_PARENT = "Parent"
private const val PREVIEW_SIBLING = "Sibling"

private val previewDatatable = DatatableForm(
    name = "DATOS_CONTACTO",
    fields = listOf(
        DatatableField(
            name = "CONTACT_NAME",
            label = PREVIEW_CONTACT_NAME,
            type = DatatableFieldType.TEXT_LINE,
            required = true,
            maxLength = 120,
            options = emptyList(),
        ),
        DatatableField(
            name = "RELATIONSHIP_cd",
            label = PREVIEW_RELATIONSHIP,
            type = DatatableFieldType.CODE,
            required = true,
            maxLength = null,
            options = listOf(
                DatatableOption(id = 1, label = PREVIEW_SPOUSE),
                DatatableOption(id = 2, label = PREVIEW_PARENT),
                DatatableOption(id = 3, label = PREVIEW_SIBLING),
            ),
        ),
        DatatableField(
            name = "YEARS_KNOWN",
            label = PREVIEW_YEARS_KNOWN,
            type = DatatableFieldType.INTEGER,
            required = false,
            maxLength = null,
            options = emptyList(),
        ),
    ),
)

@Preview
@Composable
internal fun NewLoanApplicationDatatableStepPreview() {
    KptTheme {
        NewLoanApplicationContent(
            state = NewLoanApplicationState(
                clientId = 42,
                step = DatatableStep(previewDatatable.name),
                datatables = listOf(previewDatatable),
            ),
            products = ScreenState.Content(previewProducts),
            onAction = {},
        )
    }
}
