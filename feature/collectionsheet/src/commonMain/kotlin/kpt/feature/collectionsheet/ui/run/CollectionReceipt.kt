/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.ui.run

import co.touchlab.kermit.Logger
import com.mobilebytelabs.kmptoolkit.pdfgenerator.Alignment
import com.mobilebytelabs.kmptoolkit.pdfgenerator.ImageSource
import com.mobilebytelabs.kmptoolkit.pdfgenerator.PdfDocument
import com.mobilebytelabs.kmptoolkit.pdfgenerator.PdfManager
import com.mobilebytelabs.kmptoolkit.pdfgenerator.PdfOutput
import com.mobilebytelabs.kmptoolkit.pdfgenerator.PdfResult
import com.mobilebytelabs.kmptoolkit.pdfgenerator.TextStyle
import com.mobilebytelabs.kmptoolkit.pdfgenerator.pdf
import kpt.core.base.store.screen.ScreenState
import kpt.feature.collectionsheet.BuildKonfig
import kpt.feature.collectionsheet.ui.today.Amount
import kpt.feature.collectionsheet.ui.today.merged

/**
 * A sent run's receipt, as content: who issued it, the run, one line per loan repaid, the total per currency (never
 * added across currencies) and who was marked Not paid. [document] lays it out as a PDF.
 *
 * @property issuer the organisation (app-profile)
 * @property place the run's place ("Rampur Centre", "Individual clients")
 * @property day the collection day, written out ("Thu 10 Dec 2026")
 * @property reference the run's key
 * @property lines what was taken, one per loan
 * @property totals one total per currency
 * @property notPaid the people marked Not paid
 */
internal data class CollectionReceipt(
    val issuer: ReceiptIssuer,
    val place: String,
    val day: String,
    val reference: String,
    val lines: List<ReceiptLine>,
    val totals: List<String>,
    val notPaid: List<String>,
)

/**
 * One loan repaid.
 *
 * @property client the person
 * @property loan the product and account ("Business loan #000004518")
 * @property paidBy the payment type, and the receipt number when one was written
 * @property amount the amount, in the loan's currency
 */
internal data class ReceiptLine(val client: String, val loan: String, val paidBy: String, val amount: String)

/**
 * Who issues the receipt — the organisation from app-profile (white-label: a fork replaces it).
 *
 * @property name the organisation's name
 * @property contact phone and email, as one line
 */
internal data class ReceiptIssuer(val name: String, val contact: String) {
    companion object {
        /** The organisation app-profile names (`org.name`, `org.phone`, `org.email`). */
        fun fromProfile() = ReceiptIssuer(
            name = BuildKonfig.ORG_NAME,
            contact = listOf(BuildKonfig.ORG_PHONE, BuildKonfig.ORG_EMAIL)
                .filter { it.isNotBlank() }
                .joinToString(" · "),
        )
    }
}

/** The receipt's words, in the device's language. */
internal data class ReceiptLabels(
    val title: String,
    val place: String,
    val date: String,
    val reference: String,
    val status: String,
    val sent: String,
    val client: String,
    val loan: String,
    val paidBy: String,
    val amount: String,
    val total: String,
    val notPaid: String,
)

/**
 * What Share receipt hands over: the receipt, its words, and the receipt as text for when no PDF can be made.
 *
 * @property receipt the content
 * @property labels its words, in the device's language
 * @property text the plain-text receipt
 */
internal data class ReceiptShare(val receipt: CollectionReceipt, val labels: ReceiptLabels, val text: String)

/** The receipt's fixed last line: the product's attribution, which a fork does not replace. */
internal const val RECEIPT_POWERED_BY = "Powered by Mifos Initiative"

/** [this] sent run as a receipt. */
internal fun CollectionRunState.receipt(issuer: ReceiptIssuer, place: String, day: String, reference: String) =
    toDraft(reference).let { draft ->
        val types = (sheet as? ScreenState.Content)?.data?.paymentTypes.orEmpty()
        val loans = people.flatMap { it.loans }.associateBy { it.loanId }
        CollectionReceipt(
            issuer = issuer,
            place = place,
            day = day,
            reference = reference,
            lines = draft.repayments.map { r ->
                val loan = loans[r.loanId]
                ReceiptLine(
                    client = r.clientName,
                    loan = loan?.let { l -> listOf(l.product, "#${l.accountNo}").filter { it != "#" } }
                        .orEmpty()
                        .joinToString(" "),
                    paidBy = listOfNotNull(
                        types.firstOrNull { it.id == r.paymentTypeId }?.name,
                        r.receiptNumber?.ifBlank { null }?.let { "#$it" },
                    ).joinToString(" ").ifEmpty { "—" },
                    amount = Amount(r.amount, r.currencyCode).formatted(),
                )
            },
            totals = draft.repayments.map { Amount(it.amount, it.currencyCode) }.merged().map { it.formatted() },
            notPaid = draft.notPaid.map { it.clientName }.distinct(),
        )
    }

/**
 * The receipt as a PDF: the brand mark ([logo], app-profile's) and the organisation, a "Collection receipt" title
 * with the run's place, day, reference and status, a table of what was taken, the totals, who was not paid, and the
 * attribution. The app's indigo marks the title and totals.
 */
internal fun CollectionReceipt.document(labels: ReceiptLabels, logo: ByteArray?): PdfDocument = pdf {
    page {
        logo?.let { image(ImageSource.Bytes(it), LOGO, LOGO) }
        text(issuer.name, TextStyle(bold = true, size = ORG_SIZE, colorHex = INK))
        if (issuer.contact.isNotBlank()) text(issuer.contact, TextStyle(size = SMALL, colorHex = MUTED))
        divider()
        text(labels.title, TextStyle(bold = true, size = TITLE_SIZE, colorHex = INDIGO))
        spacer(GAP)
        table {
            meta(labels.place, place)
            meta(labels.date, day)
            meta(labels.reference, reference)
            meta(labels.status, labels.sent)
        }
        spacer(GAP)
        table {
            val head = TextStyle(bold = true, size = SMALL, colorHex = MUTED)
            header {
                cell(labels.client, head, 1)
                cell(labels.loan, head, 1)
                cell(labels.paidBy, head, 1)
                cell(labels.amount, head.copy(alignment = Alignment.RIGHT), 1)
            }
            lines.forEach { l ->
                row {
                    cell(l.client, TextStyle(size = BODY, colorHex = INK), 1)
                    cell(l.loan, TextStyle(size = SMALL, colorHex = MUTED), 1)
                    cell(l.paidBy, TextStyle(size = SMALL, colorHex = MUTED), 1)
                    cell(l.amount, TextStyle(size = BODY, colorHex = INK, alignment = Alignment.RIGHT), 1)
                }
            }
            val sum = TextStyle(bold = true, size = BODY, colorHex = INDIGO)
            totals.forEachIndexed { i, t ->
                row {
                    cell(if (i == 0) labels.total else "", sum, TOTAL_SPAN)
                    cell(t, sum.copy(alignment = Alignment.RIGHT), 1)
                }
            }
        }
        if (notPaid.isNotEmpty()) {
            spacer(GAP)
            text("${labels.notPaid}: ${notPaid.joinToString(", ")}", TextStyle(size = SMALL, colorHex = MUTED))
        }
        spacer(GAP * 2)
        divider()
        text(RECEIPT_POWERED_BY, TextStyle(size = SMALL, colorHex = MUTED, alignment = Alignment.CENTER))
    }
}

private fun com.mobilebytelabs.kmptoolkit.pdfgenerator.TableBuilder.meta(label: String, value: String) = row {
    cell(label, TextStyle(size = SMALL, colorHex = MUTED), 1)
    cell(value, TextStyle(bold = true, size = BODY, colorHex = INK), 1)
}

/**
 * Builds the receipt PDF and hands it to the platform's share sheet. False when the PDF could not be made (the caller
 * then shares the receipt as text).
 */
internal suspend fun PdfManager.shareReceipt(document: PdfDocument, reference: String): Boolean =
    when (val result = generate(document, PdfOutput.Share, fileName = "receipt-$reference.pdf")) {
        is PdfResult.Success -> true
        is PdfResult.Failure -> {
            Logger.w { "Collection receipt PDF not made: ${result.error}" }
            false
        }
    }

// The app's light palette (D1 tokens): ink, muted ink, Trust Indigo. Images and spacers are in mm, text in pt.
private const val INK = "#1B1B21"
private const val MUTED = "#464554"
private const val INDIGO = "#4338CA"
private const val LOGO = 14
private const val ORG_SIZE = 16
private const val TITLE_SIZE = 20
private const val BODY = 11
private const val SMALL = 9
private const val GAP = 4
private const val TOTAL_SPAN = 3
