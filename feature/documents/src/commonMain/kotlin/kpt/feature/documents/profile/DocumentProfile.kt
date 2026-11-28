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

import kpt.core.common.utils.Constants
import kpt.core.model.objects.noncoreobjects.Document

/**
 * How one entity type's documents are presented — the ONLY place entity-specific behaviour lives.
 *
 * The documents screen is generic (loans, groups, savings). Everything here is derived at display
 * time by pure functions; Fineract storage is unchanged (MIFOSAC-785 "derived-not-stored").
 * [DefaultDocumentProfile] keeps the plain readable list; [LoanDocumentProfile] adds categories,
 * number badges and the known-code title dictionary.
 */
internal interface DocumentProfile {
    /** Categories this entity groups documents into, in chip order; empty = no chips, no tags. */
    val categories: List<DocumentCategory>

    /** Known file-name codes → readable words (applied before sentence-casing). */
    val knownCodes: Map<String, String>

    /** The category of [document], or null when the profile has none. */
    fun categoryOf(document: Document): DocumentCategory?
}

/** One category: [name] is shown verbatim; [slot] picks its colour, so order is stable. */
internal data class DocumentCategory(
    val name: String,
    val slot: Int,
    val keywords: Set<String> = emptySet(),
)

/** A document as the list shows it. Never stored. */
internal data class DocumentItem(
    val document: Document,
    val title: String,
    val number: String?,
    val fileType: String,
    val fileName: String,
    val category: DocumentCategory?,
) {
    val id: Int get() = document.id
    val sizeBytes: Long get() = document.size
}

internal object DefaultDocumentProfile : DocumentProfile {
    override val categories: List<DocumentCategory> = emptyList()
    override val knownCodes: Map<String, String> = emptyMap()
    override fun categoryOf(document: Document): DocumentCategory? = null
}

internal object LoanDocumentProfile : DocumentProfile {
    private val OTHER = DocumentCategory("Otros", slot = 6)

    override val categories: List<DocumentCategory> = listOf(
        DocumentCategory("Contrato", 0, setOf("FIRMA", "CONTRATO", "COMPROMISO")),
        DocumentCategory("Autorización", 1, setOf("AUTORIZACION", "CARTA")),
        DocumentCategory("Consulta", 2, setOf("CONSULTA", "REPORTE")),
        DocumentCategory("Evaluación", 3, setOf("RESULTADO", "EVALUACION")),
        DocumentCategory("Financiero", 4, setOf("CARATULA", "ESTADO_CUENTA", "ESTADO")),
        DocumentCategory("Identidad y domicilio", 5, setOf("COMPROBANTE", "CONSTANCIA")),
        OTHER,
    )

    override val knownCodes: Map<String, String> = mapOf(
        "CREDITO" to "crédito",
        "BURO" to "buró",
        "AUTORIZACION" to "autorización",
        "EVALUACION" to "evaluación",
        "CARATULA" to "carátula",
        "MIGRACION" to "migración",
    )

    /** First category whose keyword appears in the description, else in the file name; else Otros. */
    override fun categoryOf(document: Document): DocumentCategory {
        val haystacks = listOfNotNull(document.description, document.fileName).map { it.uppercase() }
        for (text in haystacks) {
            categories.firstOrNull { cat -> cat.keywords.any { text.contains(it) } }?.let { return it }
        }
        return OTHER
    }
}

/** Loans get the loan profile; every other entity keeps the plain list. */
internal fun documentProfileFor(entityType: String): DocumentProfile = when {
    entityType.equals(Constants.ENTITY_TYPE_LOANS, ignoreCase = true) -> LoanDocumentProfile
    else -> DefaultDocumentProfile
}

/** `{ID}-{NN}-REST.ext`: an 8+ char alphanumeric ID, a 1–3 digit number, then the code. */
private val NUMBERED = Regex("""^[A-Za-z0-9]{8,}-(\d{1,3})-(.+)$""")

internal fun DocumentProfile.present(document: Document): DocumentItem {
    val rawFileName = repairEncoding(document.fileName.orEmpty())
    val stem = rawFileName.substringBeforeLast('.', rawFileName)
    val match = NUMBERED.find(stem)
    val number = match?.groupValues?.get(1)?.padStart(2, '0')
    val code = match?.groupValues?.get(2) ?: stem
    val title = document.name?.takeIf { it.isNotBlank() }?.let(::repairEncoding) ?: deriveTitle(code, knownCodes)
    return DocumentItem(
        document = document,
        title = title.ifBlank { rawFileName },
        number = number,
        fileType = fileTypeOf(rawFileName, document.type),
        fileName = rawFileName,
        category = categoryOf(document),
    )
}

/**
 * The title a file name stands for, with the `{ID}-NN-` prefix stripped — the same title [present]
 * derives, so an uploaded document is NAMED what its card would have shown.
 */
internal fun DocumentProfile.titleForFileStem(stem: String): String =
    deriveTitle(NUMBERED.find(stem)?.groupValues?.get(2) ?: stem, knownCodes)

/** `CONTRATO_CREDITO_FIRMADO` → "Contrato crédito firmado" (known codes keep their accents). */
internal fun deriveTitle(code: String, knownCodes: Map<String, String> = emptyMap()): String {
    val words = code.split('_', '-', ' ').filter { it.isNotBlank() }
        .map { word -> knownCodes[word.uppercase()] ?: word.lowercase() }
    return words.joinToString(" ").replaceFirstChar { it.uppercase() }
}

internal fun fileTypeOf(fileName: String, mimeType: String?): String {
    val ext = fileName.substringAfterLast('.', "").uppercase()
    if (ext.isNotEmpty() && ext.length <= 4) return if (ext == "JPEG") "JPG" else ext
    return mimeType?.substringAfterLast('/')?.uppercase()?.let { if (it == "JPEG") "JPG" else it } ?: "FILE"
}

/**
 * Undo a UTF-8 → Latin-1 mis-decode ("MIGRACIÃ\u0093N" → "MIGRACIÓN"). When the decoded bytes are
 * not valid UTF-8, the text is returned unchanged.
 *
 * Fineract also stores the case where the second byte was lost entirely ("MIGRACIÃN"); for the
 * upper-case vowels that is unambiguous, so it is mapped back too.
 */
internal fun repairEncoding(text: String): String {
    if (!text.contains('Ã') && !text.contains('Â')) return text
    val decoded = if (text.all { it.code < 256 }) {
        ByteArray(text.length) { text[it].code.toByte() }.decodeToString().takeUnless { it.contains('�') }
    } else {
        null
    }
    return decoded ?: LOST_SECOND_BYTE.entries.fold(text) { acc, (bad, good) -> acc.replace(bad, good) }
}

/** "ÃN" etc.: Ó/Ú/Í/É/Á whose continuation byte was dropped, recognised by the uppercase context. */
private val LOST_SECOND_BYTE = mapOf("ÃN" to "ÓN", "ÃA" to "ÍA", "ÃS" to "ÉS")
