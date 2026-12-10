/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.ui.today

import kpt.core.base.store.screen.ScreenState
import kpt.core.common.utils.CurrencyFormatter
import kpt.core.model.objects.collectionsheets.LoanCollectionSheet

/**
 * An amount in one currency — Collect never adds amounts across currencies (FR-COL-01).
 *
 * @property value the amount, in the currency's major unit
 * @property code the ISO code (MXN, USD, INR)
 */
data class Amount(val value: Double, val code: String) {
    /** "MX$1,958,790" — the symbol from the currency code, since Fineract prints "$" for MXN and USD alike. */
    fun formatted(): String = CurrencyFormatter.format(value, code, 0)
}

/**
 * One loan as the sheet lists it.
 *
 * @property loanId the loan
 * @property product the product's short name
 * @property accountNo the loan account number
 * @property due owed up to the day, arrears included ([LoanCollectionSheet.amountDue])
 * @property code the ISO currency code
 */
data class LoanDue(val loanId: Int, val product: String, val accountNo: String, val due: Double, val code: String)

/**
 * A person on a sheet — rows are people, not loans (FR-COL-02).
 *
 * @property clientId the client
 * @property name their name, in name case
 * @property loans their loans with something owed
 * @property daysLate the longest overdue among their loans, when known
 * @property collected what this phone collected from them today (sent or waiting to send), per currency
 * @property visit whether they were visited today, and how it went
 */
data class PersonDue(
    val clientId: Int,
    val name: String,
    val loans: List<LoanDue>,
    val daysLate: Int? = null,
    val collected: List<Amount> = emptyList(),
    val visit: Visit = Visit.NOT_YET,
) {
    /** What they owe, one amount per currency. */
    val due: List<Amount> get() = loans.amountsOf()

    /** Two-letter initials for the avatar. */
    val initials: String
        get() = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1) }.uppercase()
}

/** How a person's visit went today — the Today list's status pill. */
enum class Visit {
    /** Not visited yet. */
    NOT_YET,

    /** Everything due was collected. */
    COLLECTED,

    /** Some of it was collected. */
    PARTLY,

    /** Visited and marked Not paid. */
    NOT_PAID,
}

/**
 * A centre meeting today.
 *
 * @property centreId the centre
 * @property name its name
 * @property calendarId its collection-meeting calendar (the meeting run needs it; never 0)
 * @property time the meeting time, when set
 * @property members people on its sheet, once read
 * @property due its sheet's amount due, once read
 * @property memberIds the people on its sheet, once read
 * @property visited how many of them were visited today
 */
data class MeetingStop(
    val centreId: Int,
    val name: String,
    val calendarId: Int,
    val time: String? = null,
    val members: Int? = null,
    val due: List<Amount> = emptyList(),
    val memberIds: Set<Int> = emptySet(),
    val visited: Int = 0,
)

/**
 * The Today list.
 *
 * @property date the day, `yyyy-MM-dd`
 * @property meetings today's centre meetings
 * @property people the individual clients due
 * @property due everything due today, one amount per currency
 */
data class TodayView(
    val date: String,
    val meetings: List<MeetingStop>,
    val people: List<PersonDue>,
    val due: List<Amount>,
) {
    /** People visited today: the meetings' and the individual clients'. */
    val visited: Int get() = people.count { it.visit != Visit.NOT_YET } + meetings.sumOf { it.visited }

    /** Everyone due today, in meetings and individually. */
    val total: Int get() = people.size + meetings.sumOf { it.members ?: 0 }
}

/** The Today list's filter chips. */
enum class TodayFilter {
    /** Everyone due. */
    ALL,

    /** Not visited yet. */
    NOT_YET,

    /** Partly collected. */
    PARTLY,

    /** With a loan past due. */
    OVERDUE,
}

/**
 * State of the Today list.
 *
 * @property scope whose sheet and which day; null until the user's staff link and the day are known
 * @property officeWide the user has no staff record of their own, so they may pick office, officer and date
 * @property today the list
 * @property filter the selected chip
 * @property scopeEditor the office / officer / date sheet, while open
 * @property query the name search; null while the search field is closed
 */
data class CollectTodayState(
    val scope: CollectScope? = null,
    val officeWide: Boolean = false,
    val today: ScreenState<TodayView>? = null,
    val filter: TodayFilter = TodayFilter.ALL,
    val scopeEditor: ScopeEditor? = null,
    val query: String? = null,
) {
    /** The people the selected chip shows. */
    fun visiblePeople(view: TodayView): List<PersonDue> = view.people.filter { p ->
        val q = query?.trim().orEmpty()
        (q.isEmpty() || p.name.contains(q, ignoreCase = true)) && when (filter) {
            TodayFilter.ALL -> true
            TodayFilter.NOT_YET -> p.visit == Visit.NOT_YET
            TodayFilter.PARTLY -> p.visit == Visit.PARTLY
            TodayFilter.OVERDUE -> (p.daysLate ?: 0) > 0
        }
    }
}

/**
 * An office or officer to pick from.
 *
 * @property id the server id
 * @property name what the user reads
 */
data class Pick(val id: Int, val name: String)

/**
 * The office / officer / date sheet — only for users who see the whole office (FR-COL-01).
 *
 * @property offices the offices the user can read
 * @property officers the selected office's loan officers
 * @property officeId the chosen office
 * @property staffId the chosen officer; null for everyone in the office
 * @property date the chosen day, `yyyy-MM-dd`
 */
data class ScopeEditor(
    val offices: List<Pick> = emptyList(),
    val officers: List<Pick> = emptyList(),
    val officeId: Int,
    val staffId: Int?,
    val date: String,
)

/** What the Today list asks the screen to do. */
sealed interface CollectTodayEvent

/** What the Today list can be told. */
sealed interface CollectTodayAction {
    /**
     * Show one filter chip.
     *
     * @property filter the chip
     */
    data class Filter(val filter: TodayFilter) : CollectTodayAction

    /**
     * Office-wide users: another office, officer or day.
     *
     * @property scope the new office, officer and day
     */
    data class Scope(val scope: CollectScope) : CollectTodayAction

    /** Read the sheet and meetings again. */
    data object Refresh : CollectTodayAction

    /** Open the office / officer / date sheet. */
    data object OpenScope : CollectTodayAction

    /**
     * Pick an office (its officers load; the officer resets to everyone).
     *
     * @property officeId the office
     */
    data class ScopeOffice(val officeId: Int) : CollectTodayAction

    /**
     * Pick an officer, or everyone.
     *
     * @property staffId the officer; null for everyone
     */
    data class ScopeOfficer(val staffId: Int?) : CollectTodayAction

    /**
     * Move the day.
     *
     * @property days days to add (negative for earlier)
     */
    data class ScopeDay(val days: Int) : CollectTodayAction

    /**
     * Pick a day from the calendar.
     *
     * @property date the day, `yyyy-MM-dd`
     */
    data class ScopeDate(val date: String) : CollectTodayAction

    /** Show the chosen office, officer and day. */
    data object ApplyScope : CollectTodayAction

    /** Close the sheet without changing anything. */
    data object CloseScope : CollectTodayAction

    /**
     * Open the search field (an empty query), type in it, or close it (null).
     *
     * @property query the name to look for
     */
    data class Search(val query: String?) : CollectTodayAction
}

internal fun LoanCollectionSheet.toLoanDue() = LoanDue(
    loanId = loanId,
    product = productShortName.orEmpty(),
    accountNo = accountId.orEmpty(),
    due = amountDue,
    code = currency?.code.orEmpty(),
)

/** Sums per currency, in the order the currencies first appear. */
internal fun List<LoanDue>.amountsOf(): List<Amount> =
    groupBy { it.code }.map { (code, loans) -> Amount(loans.sumOf { it.due }, code) }.filter { it.value > 0.0 }

/** [this] sheet loans' amounts owed, per currency. */
internal fun List<LoanCollectionSheet>.amounts(): List<Amount> = map { it.toLoanDue() }.amountsOf()

/** Adds amounts of the same currency together — never across currencies. */
internal fun List<Amount>.merged(): List<Amount> =
    groupBy { it.code }.map { (code, a) -> Amount(a.sumOf { it.value }, code) }.filter { it.value > 0.0 }

/** "LAKSHMI DEVI" → "Lakshmi Devi"; names already in mixed case are left alone. */
internal fun String.toNameCase(): String = if (this == uppercase()) {
    lowercase().split(' ').joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }
} else {
    this
}
