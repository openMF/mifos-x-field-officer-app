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

import kpt.core.base.store.screen.ScreenState
import kpt.core.model.collectionsheet.CollectionRunDraft
import kpt.core.model.collectionsheet.CollectionRunResult
import kpt.core.model.collectionsheet.RunAttendance
import kpt.core.model.collectionsheet.RunKind
import kpt.core.model.collectionsheet.RunRepayment
import kpt.feature.collectionsheet.ui.today.Amount
import kpt.feature.collectionsheet.ui.today.PersonDue
import kpt.feature.collectionsheet.ui.today.amountsOf
import kpt.feature.collectionsheet.ui.today.merged

/**
 * Which run: the route's arguments.
 *
 * @property kind individual clients, a centre meeting or a group meeting
 * @property id the centre or group of a meeting run
 * @property calendarId the meeting's calendar
 * @property officeId the office of an individual run
 * @property staffId the officer of an individual run, when narrowed
 * @property date the day, `yyyy-MM-dd`
 * @property place what the officer sees: the centre's name, or empty for individual clients
 */
data class RunRequest(
    val kind: RunKind,
    val id: Int?,
    val calendarId: Int?,
    val officeId: Int,
    val staffId: Int?,
    val date: String,
    val place: String,
) {
    /** The saved form of this run. */
    fun draft(
        repayments: List<RunRepayment>,
        attendance: List<RunAttendance>,
        key: String,
        notPaid: List<RunRepayment> = emptyList(),
    ) = CollectionRunDraft(
        kind = kind,
        groupOrCentreId = id,
        calendarId = calendarId,
        officeId = officeId,
        staffId = staffId,
        date = date,
        place = place.ifEmpty { INDIVIDUAL_PLACE },
        repayments = repayments,
        attendance = attendance,
        idempotencyKey = key,
        notPaid = notPaid,
    )
}

/** The place name an individual run is kept under in Sync & drafts. */
const val INDIVIDUAL_PLACE = "Individual clients"

/**
 * A payment type the sheet offers.
 *
 * @property id Fineract's id
 * @property name its name ("Cash", "Cheque")
 */
data class PaymentType(val id: Int, val name: String)

/**
 * The run's sheet.
 *
 * @property people who owes, rows are people
 * @property paymentTypes the sheet's payment types, cash first
 * @property cashTypeId the cash payment type — the default for Paid in full and an untouched part payment; null
 *   when the server offers none
 * @property presentTypeId the meeting's "present" attendance type
 * @property absentTypeId the meeting's "absent" attendance type
 * @property meeting a centre or group meeting (attendance applies)
 */
data class RunSheet(
    val people: List<PersonDue>,
    val paymentTypes: List<PaymentType> = emptyList(),
    val cashTypeId: Int? = null,
    val presentTypeId: Int = 1,
    val absentTypeId: Int = 2,
    val meeting: Boolean = false,
)

/** What the officer recorded for one person. */
sealed interface Mark {
    /** Every loan at its amount due, cash. */
    data object Paid : Mark

    /**
     * Some loans, some amounts.
     *
     * @property amounts loanId → amount collected (> 0, ≤ due)
     * @property paymentTypeId the payment type; null = the default
     * @property receiptNumber the receipt the officer wrote, when any
     * @property details account / cheque / routing / bank numbers for a non-cash payment type
     */
    data class Part(
        val amounts: Map<Int, Double>,
        val paymentTypeId: Int?,
        val receiptNumber: String?,
        val details: PaymentDetails = PaymentDetails(),
    ) : Mark

    /** Visited, nothing collected. */
    data object NotPaid : Mark
}

/**
 * The part-payment sheet while it is open.
 *
 * @property clientId whose payment
 * @property amounts loanId → typed amount
 * @property paymentTypeId the chosen payment type; null = the default
 * @property receiptNumber the receipt number typed
 * @property details the non-cash payment details typed
 * @property errors loans whose amount does not parse or exceeds the due
 * @property offStep loans whose amount is not a whole number of their currency's step → that step
 * @property nothingEntered Done was tapped with no amount at all
 */
data class PartEditor(
    val clientId: Int,
    val amounts: Map<Int, String>,
    val paymentTypeId: Int? = null,
    val receiptNumber: String = "",
    val details: PaymentDetails = PaymentDetails(),
    val errors: Set<Int> = emptySet(),
    val offStep: Map<Int, Int> = emptyMap(),
    val nothingEntered: Boolean = false,
)

/**
 * What a non-cash payment carries besides its amount (FR-COL-03: shown only for a type other than cash).
 *
 * @property accountNumber the payer's account number
 * @property checkNumber the cheque number
 * @property routingCode the bank's routing code
 * @property bankNumber the bank number
 */
data class PaymentDetails(
    val accountNumber: String = "",
    val checkNumber: String = "",
    val routingCode: String = "",
    val bankNumber: String = "",
) {
    /** Blank fields become null, so nothing empty is sent. */
    fun orNull(value: String): String? = value.trim().ifEmpty { null }
}

/** Where the run is. */
enum class RunStage {
    /** Marking people. */
    RUN,

    /** Totals before saving. */
    REVIEW,

    /** Sent, or kept on this phone. */
    DONE,
}

/** How a save ended. */
sealed interface RunOutcome {
    /**
     * The server recorded it.
     *
     * @property result what was posted and what was left out
     * @property reference the run's key, printed on its receipt
     */
    data class Sent(val result: CollectionRunResult, val reference: String = "") : RunOutcome

    /** The network failed: kept on this phone, sent when back online. */
    data object SavedOnPhone : RunOutcome
}

/** The run's filter chips. */
enum class RunFilter {
    /** Everyone. */
    ALL,

    /** Not marked yet. */
    NOT_YET,

    /** Marked Part. */
    PART,

    /** Marked Paid in full. */
    PAID,

    /** Marked Not paid. */
    NOT_PAID,
}

/**
 * State of a collection run.
 *
 * @property request which run
 * @property sheet the run's sheet
 * @property marks clientId → what was recorded; absent = not yet
 * @property attendance clientId → present (meeting runs)
 * @property part the part-payment sheet, while open
 * @property filter the selected chip
 * @property confirmMarkAll the Mark all paid confirmation is showing
 * @property stage run, review or done
 * @property saving a save is in flight (the Lottie overlay)
 * @property rejection the server's reason when it refused the run
 * @property outcome how the save ended
 * @property canSave the user holds this run's save permission
 * @property canAttend attendance applies and the user may record it
 * @property focusClientId scroll to this person on open
 * @property lateByLoan days late per loan id, when the user may read loans
 * @property stepByLoan the step each loan's currency takes amounts in, when it has one and the user may read loans
 */
data class CollectionRunState(
    val request: RunRequest,
    val sheet: ScreenState<RunSheet> = ScreenState.Loading,
    val marks: Map<Int, Mark> = emptyMap(),
    val attendance: Map<Int, Boolean> = emptyMap(),
    val part: PartEditor? = null,
    val filter: RunFilter = RunFilter.ALL,
    val confirmMarkAll: Boolean = false,
    val stage: RunStage = RunStage.RUN,
    val saving: Boolean = false,
    val rejection: String? = null,
    val outcome: RunOutcome? = null,
    val canSave: Boolean = false,
    val canAttend: Boolean = false,
    val focusClientId: Int? = null,
    val lateByLoan: Map<Int, Int> = emptyMap(),
    val stepByLoan: Map<Int, Int> = emptyMap(),
) {
    /** Everyone on the sheet, with the longest overdue among their loans. */
    val people: List<PersonDue>
        get() = (sheet as? ScreenState.Content)?.data?.people.orEmpty().map { p ->
            p.copy(daysLate = p.loans.mapNotNull { lateByLoan[it.loanId] }.maxOrNull())
        }

    /** The people the selected chip shows. */
    val visiblePeople: List<PersonDue>
        get() = people.filter { p ->
            val m = marks[p.clientId]
            when (filter) {
                RunFilter.ALL -> true
                RunFilter.NOT_YET -> m == null
                RunFilter.PART -> m is Mark.Part
                RunFilter.PAID -> m == Mark.Paid
                RunFilter.NOT_PAID -> m == Mark.NotPaid
            }
        }

    /** People marked Paid or Part. */
    val collectedCount: Int get() = marks.count { it.value != Mark.NotPaid }

    /** What was collected, one amount per currency. */
    val collected: List<Amount>
        get() = people.flatMap { p ->
            when (val m = marks[p.clientId]) {
                Mark.Paid -> p.loans.amountsOf()
                is Mark.Part -> p.loans.mapNotNull { l -> m.amounts[l.loanId]?.let { Amount(it, l.code) } }
                Mark.NotPaid, null -> emptyList()
            }
        }.merged()

    /** People not marked Paid or Part. */
    val notCollected: List<PersonDue>
        get() = people.filter { marks[it.clientId] == null || marks[it.clientId] == Mark.NotPaid }

    /** People paid less than they owed. */
    val shortPayments: List<PersonDue> get() = people.filter { marks[it.clientId] is Mark.Part }

    /** Loans repaid in this run. */
    val loansRepaid: Int
        get() = people.sumOf { p ->
            when (val m = marks[p.clientId]) {
                Mark.Paid -> p.loans.size
                is Mark.Part -> m.amounts.size
                else -> 0
            }
        }

    /** People not yet marked (Mark all paid applies to these). */
    val unmarked: List<PersonDue> get() = people.filter { it.clientId !in marks }
}

/** What a run can be told. */
sealed interface CollectionRunAction {
    /**
     * Record [mark] for [clientId].
     *
     * @property clientId the person
     * @property mark what was recorded
     */
    data class Mark(val clientId: Int, val mark: kpt.feature.collectionsheet.ui.run.Mark) : CollectionRunAction

    /**
     * Present or absent.
     *
     * @property clientId the member
     * @property present true for present
     */
    data class Attend(val clientId: Int, val present: Boolean) : CollectionRunAction

    /**
     * Open the part-payment sheet.
     *
     * @property clientId the person
     */
    data class OpenPart(val clientId: Int) : CollectionRunAction

    /**
     * Change the open part-payment sheet.
     *
     * @property change the edit
     */
    data class EditPart(val change: (PartEditor) -> PartEditor) : CollectionRunAction

    /** Done on the part-payment sheet. */
    data object SavePart : CollectionRunAction

    /** Cancel the part-payment sheet. */
    data object ClosePart : CollectionRunAction

    /**
     * Show one chip.
     *
     * @property filter the chip
     */
    data class Filter(val filter: RunFilter) : CollectionRunAction

    /** Ask before marking everyone left Paid in full. */
    data object AskMarkAll : CollectionRunAction

    /** Mark everyone left Paid in full. */
    data object MarkAll : CollectionRunAction

    /** Cancel Mark all paid. */
    data object DismissMarkAll : CollectionRunAction

    /** Open Review. */
    data object Review : CollectionRunAction

    /** Back from Review to the run. */
    data object BackToRun : CollectionRunAction

    /** Save: send now; keep on the phone only if the network fails. */
    data object Save : CollectionRunAction
}
