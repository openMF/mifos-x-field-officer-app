/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.collectionsheet

import kotlinx.serialization.Serializable

/** Which Fineract collection sheet a run saves through. */
@Serializable
enum class RunKind {
    /** Individual loans of an office (and officer): `collectionsheet?command=saveCollectionSheet`. */
    INDIVIDUAL,

    /** A centre's meeting: `centers/{id}?command=saveCollectionSheet`. */
    CENTRE,

    /** A group's meeting: `groups/{id}?command=saveCollectionSheet`. */
    GROUP,
}

/**
 * One loan's repayment in a run, as the officer recorded it.
 *
 * @property loanId the loan repaid
 * @property clientId the person it belongs to
 * @property amount what was collected — never more than [due]
 * @property due what the sheet said was owed when the officer recorded it; a late send compares the server's
 *   current amount with [amount] so a repayment already made elsewhere is not posted twice
 * @property currencyCode the loan's ISO currency code
 * @property paymentTypeId the payment type; null = the sheet's default (cash)
 * @property receiptNumber the receipt the officer wrote, when any
 * @property accountNumber the payer's account (cheque or transfer payment types)
 * @property checkNumber the cheque number (cheque payment types)
 * @property routingCode the bank routing code (cheque or transfer payment types)
 * @property bankNumber the bank number (cheque or transfer payment types)
 * @property clientName the person's name as the run showed it — so a day's record can list them after the sheet,
 *   once paid, no longer does
 */
@Serializable
data class RunRepayment(
    val loanId: Int,
    val clientId: Int,
    val amount: Double,
    val due: Double,
    val currencyCode: String = "",
    val paymentTypeId: Int? = null,
    val receiptNumber: String? = null,
    val accountNumber: String? = null,
    val checkNumber: String? = null,
    val routingCode: String? = null,
    val bankNumber: String? = null,
    val clientName: String = "",
)

/**
 * A person's attendance at a meeting.
 *
 * @property clientId the member
 * @property attendanceTypeId Fineract's attendance type (the sheet's attendanceTypeOptions: 1 present, 2 absent …)
 */
@Serializable
data class RunAttendance(val clientId: Int, val attendanceTypeId: Int)

/**
 * A collection run, as saved: sent to the server at once, and kept on the phone (the outbox) only when the network
 * fails. Self-contained so a late send needs nothing but this payload.
 *
 * @property kind which sheet it saves through
 * @property groupOrCentreId the centre or group of a meeting run; null for an individual run
 * @property calendarId the meeting's calendar (required for a meeting run, never 0)
 * @property officeId the office the individual sheet was generated for
 * @property staffId the officer the individual sheet was narrowed to, when any
 * @property date the collection day, `yyyy-MM-dd`
 * @property place what the officer saw: "Rampur Centre" or "Individual clients"
 * @property repayments only the people marked Paid or Part — Not paid posts nothing
 * @property attendance meeting runs only
 * @property notPaid the people marked Not paid, one entry per loan with amount 0 — a visit, never posted
 * @property idempotencyKey minted once per run, kept across retries and the outbox
 */
@Serializable
data class CollectionRunDraft(
    val kind: RunKind,
    val groupOrCentreId: Int? = null,
    val calendarId: Int? = null,
    val officeId: Int,
    val staffId: Int? = null,
    val date: String,
    val place: String,
    val repayments: List<RunRepayment>,
    val attendance: List<RunAttendance> = emptyList(),
    val idempotencyKey: String,
    val notPaid: List<RunRepayment> = emptyList(),
) {
    /**
     * The outbox slot, keyed by place, date, and [idempotencyKey] so separate offline runs on the
     * same day do not overwrite each other.
     */
    val uniqueKey: String get() = "$place · $date · $idempotencyKey"

    /** [date] as Fineract's sheets expect it: `dd MMMM yyyy` in English ("10 December 2026"). */
    val transactionDate: String
        get() {
            val (y, m, d) = date.split('-').map { it.toInt() }
            return "${d.toString().padStart(2, '0')} ${MONTHS[m - 1]} $y"
        }
}

/** The date format [CollectionRunDraft.transactionDate] is written in. */
const val RUN_DATE_FORMAT = "dd MMMM yyyy"

private val MONTHS = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

/**
 * What a send did.
 *
 * @property posted the repayments the server recorded
 * @property dropped repayments left out because the server's amount due had already fallen below them (collected
 *   elsewhere since) — reported, never posted twice
 */
data class CollectionRunResult(val posted: Int, val dropped: List<RunRepayment> = emptyList())

/**
 * The repayments of [draft] still owed according to [currentDue] (loanId → amount the server says is due now). A loan
 * missing from [currentDue] is no longer due and is dropped; with no current sheet at all ([currentDue] null, e.g. the
 * read failed) nothing is dropped — the save itself decides.
 */
fun CollectionRunDraft.stillDue(currentDue: Map<Int, Double>?): Pair<List<RunRepayment>, List<RunRepayment>> {
    if (currentDue == null) return repayments to emptyList()
    return repayments.partition { r -> (currentDue[r.loanId] ?: 0.0) + CENT >= r.amount }
}

private const val CENT = 0.005
