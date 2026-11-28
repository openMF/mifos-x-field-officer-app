/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.documents.list

import androidx.compose.runtime.Composable
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.objects.noncoreobjects.Document
import kpt.core.model.objects.noncoreobjects.DocumentListPreferences
import kpt.feature.documents.profile.DefaultDocumentProfile
import kpt.feature.documents.profile.LoanDocumentProfile
import kpt.feature.documents.profile.present
import org.jetbrains.compose.ui.tooling.preview.Preview

/*
 * @Preview siblings for the device-free CMP render tier: `CommonComposablePreviewScanner`
 * discovers these from commonMain and renders them off `desktopTest`. The Koin-bound screen is not
 * previewed; its stateless `DocumentListContent` is, once per designed state
 * (idea-layer/mockups/documents/stitch/). Fixture values are server content, not app copy —
 * `// i18n:skip`. The ID prefix is synthetic.
 */

// i18n:skip — preview fixtures (idea-layer/screens/documents/demo-data.yaml)
private fun loanDoc(id: Int, suffix: String, size: Long, code: String) =
    Document(id = id, fileName = "AAAA800101HDFXXX01-$suffix", size = size, description = code)

// i18n:skip — preview fixtures
private val loanDocuments = listOf(
    loanDoc(101, "01-SOLICITUD_CREDITO.pdf", 482_133, "SOLICITUD"),
    loanDoc(102, "04-CONSULTA_BURO.pdf", 211_907, "CONSULTA"),
    loanDoc(103, "07-COMPROBANTE_DOMICILIO.jpg", 1_302_551, "COMPROBANTE"),
    loanDoc(104, "11-CARTA_AUTORIZACION.pdf", 98_422, "CARTA"),
    loanDoc(105, "18-CONTRATO_CREDITO_FIRMADO.pdf", 734_018, "FIRMA"),
    Document(
        id = 106,
        name = "Estado de cuenta marzo",
        fileName = "AAAA800101HDFXXX01-19-ESTADO_CUENTA_MIGRACIÃN.png",
        size = 655_360,
        description = "ESTADO_CUENTA",
    ),
).map(LoanDocumentProfile::present)

// i18n:skip — preview fixtures
private val groupDocuments = listOf(
    Document(id = 1, fileName = "acta_de_reunion.pdf", size = 182_000, type = "application/pdf"),
    Document(id = 2, name = "Group photo", fileName = "group.jpg", size = 940_000, type = "image/jpeg"),
).map(DefaultDocumentProfile::present)

private val loanCategories = LoanDocumentProfile.categories.map { it.name }

@Composable
private fun Preview(
    state: DocumentListState,
    documents: ScreenState<List<kpt.feature.documents.profile.DocumentItem>>,
    isOnline: Boolean = true,
    grid: Boolean = true,
    categories: List<String> = loanCategories,
) {
    KptTheme {
        DocumentListContent(
            state = state,
            documents = documents,
            preferences = DocumentListPreferences(grid = grid),
            isOnline = isOnline,
            categories = categories,
            onAction = {},
            onUpload = {},
            onReplace = {},
        )
    }
}

@Preview
@Composable
internal fun DocumentListContentPreview() = Preview(
    state = DocumentListState(entityType = "loans", entityId = 412),
    documents = ScreenState.Content(loanDocuments),
)

@Preview
@Composable
internal fun DocumentListListViewPreview() = Preview(
    state = DocumentListState(entityType = "loans", entityId = 412),
    documents = ScreenState.Content(loanDocuments),
    grid = false,
)

@Preview
@Composable
internal fun DocumentListOfflinePreview() = Preview(
    state = DocumentListState(entityType = "loans", entityId = 412, saved = setOf(101, 105)),
    documents = ScreenState.Content(loanDocuments),
    isOnline = false,
)

@Preview
@Composable
internal fun DocumentListContentEmptyPreview() = Preview(
    state = DocumentListState(entityType = "loans", entityId = 412),
    documents = ScreenState.Content(emptyList()),
)

@Preview
@Composable
internal fun DocumentListGroupPreview() = Preview(
    state = DocumentListState(entityType = "groups", entityId = 11),
    documents = ScreenState.Content(groupDocuments),
    categories = emptyList(),
)
