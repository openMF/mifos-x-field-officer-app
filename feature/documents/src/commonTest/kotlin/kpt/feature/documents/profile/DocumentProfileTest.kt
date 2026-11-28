/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.documents.profile

import kpt.core.model.objects.noncoreobjects.Document
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DocumentProfileTest {

    private fun doc(fileName: String, name: String? = null, description: String? = null, type: String? = null) =
        Document(id = 1, fileName = fileName, name = name, description = description, type = type)

    @Test
    fun loanFileNameBecomesReadableTitleWithNumberAndCategory() {
        val item = LoanDocumentProfile.present(
            doc("AAAA800101HDFXXX01-18-CONTRATO_CREDITO_FIRMADO.pdf", description = "FIRMA"),
        )
        assertEquals("Contrato crédito firmado", item.title)
        assertEquals("18", item.number)
        assertEquals("PDF", item.fileType)
        assertEquals("Contrato", item.category?.name)
        assertFalse(item.title.contains("AAAA800101"), "the ID prefix must never reach the title")
    }

    @Test
    fun fineractNameWinsOverDerivation() {
        val item = LoanDocumentProfile.present(
            doc("AAAA800101HDFXXX01-19-ESTADO_CUENTA.png", name = "Estado de cuenta marzo"),
        )
        assertEquals("Estado de cuenta marzo", item.title)
        assertEquals("Financiero", item.category?.name)
        assertEquals("PNG", item.fileType)
    }

    @Test
    fun unknownCodeFallsBackToOtros() {
        assertEquals("Otros", LoanDocumentProfile.present(doc("AAAA800101HDFXXX01-01-SOLICITUD.pdf")).category?.name)
    }

    @Test
    fun descriptionDecidesCategoryBeforeFileName() {
        val item = LoanDocumentProfile.present(doc("AAAA800101HDFXXX01-04-ANEXO.pdf", description = "CONSULTA"))
        assertEquals("Consulta", item.category?.name)
    }

    @Test
    fun defaultProfileHasNoCategoriesButStillReadableTitles() {
        val item = DefaultDocumentProfile.present(doc("acta_de_reunion.pdf"))
        assertNull(item.category)
        assertNull(item.number)
        assertEquals("Acta de reunion", item.title)
        assertTrue(DefaultDocumentProfile.categories.isEmpty())
    }

    @Test
    fun profileIsChosenByEntityType() {
        assertSame(LoanDocumentProfile, documentProfileFor("loans"))
        assertSame(DefaultDocumentProfile, documentProfileFor("groups"))
        assertSame(DefaultDocumentProfile, documentProfileFor("savings"))
    }

    @Test
    fun mojibakeIsRepaired() {
        assertEquals("MIGRACIÓN", repairEncoding("MIGRACIÃ\u0093N"))
        assertEquals("MIGRACIÓN", repairEncoding("MIGRACIÃN"))
        assertEquals("Plain text", repairEncoding("Plain text"))
    }

    @Test
    fun fileTypeFallsBackToMimeType() {
        assertEquals("JPG", fileTypeOf("photo.jpeg", null))
        assertEquals("PDF", fileTypeOf("noextension", "application/pdf"))
        assertEquals("FILE", fileTypeOf("noextension", null))
    }

    @Test
    fun anUploadIsNamedWhatItsCardShows() {
        val stem = "AAAA800101HDFXXX01-04-CONSULTA_BURO"
        assertEquals("Consulta buró", LoanDocumentProfile.titleForFileStem(stem))
        assertEquals("Acta reunion", DefaultDocumentProfile.titleForFileStem("acta_reunion"))
    }
}
