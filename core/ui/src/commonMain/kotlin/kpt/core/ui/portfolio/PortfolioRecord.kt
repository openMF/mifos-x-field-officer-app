/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.portfolio

import kpt.core.common.utils.DateHelper

/*
 * The pure half of the client / group / center lists — what each card says, derived from the list
 * response alone. All three lists read the same fields (list UI audit 2026-11-30): a `status` whose
 * `code` ends in the state (`clientStatusType.active`, `groupingStatusType.pending`, …), `staffName`
 * as Fineract sends it ("Zepeda, Irving"), and `activationDate` / `timeline.submittedOnDate` as
 * `[year, month, day]` arrays.
 */

/** A record's lifecycle state, read from its Fineract status code. */
enum class RecordStatus {
    /** Active: the record can transact. */
    Active,

    /** Submitted, awaiting activation. */
    Pending,

    /** Closed. */
    Closed,

    /** Rejected before activation. */
    Rejected,

    /** Withdrawn by the applicant. */
    Withdrawn,

    /** Any other code (e.g. transfer in progress); the card shows the server's own label. */
    Other,
}

/** Reads the state from a Fineract status code; groups use `clientStatusType.*`, centers `groupingStatusType.*`. */
fun recordStatusOf(code: String?): RecordStatus = when (code?.substringAfterLast('.')?.lowercase()) {
    "active" -> RecordStatus.Active
    "pending" -> RecordStatus.Pending
    "closed" -> RecordStatus.Closed
    "rejected" -> RecordStatus.Rejected
    "withdrawn" -> RecordStatus.Withdrawn
    else -> RecordStatus.Other
}

/** The status chip row. Closed covers every end state; [RecordStatus.Other] shows only under All. */
enum class StatusFilter {
    /** No status filter. */
    All,

    /** Active records only. */
    Active,

    /** Pending records only. */
    Pending,

    /** Closed, rejected and withdrawn records. */
    Closed,
    ;

    /** True when a record in [status] passes this chip. */
    fun matches(status: RecordStatus): Boolean = when (this) {
        All -> true
        Active -> status == RecordStatus.Active
        Pending -> status == RecordStatus.Pending
        Closed -> status in END_STATES
    }

    private companion object {
        val END_STATES = setOf(RecordStatus.Closed, RecordStatus.Rejected, RecordStatus.Withdrawn)
    }
}

/** How many [rows] each chip would show. Pass rows already narrowed by search and office, never by status. */
fun <T> statusCounts(rows: List<T>, status: (T) -> RecordStatus): Map<StatusFilter, Int> =
    StatusFilter.entries.associateWith { filter -> rows.count { filter.matches(status(it)) } }

/** "Zepeda, Irving" → "Irving Zepeda"; a name without a comma is shown as sent; blank → null. */
fun flipStaffName(staffName: String?): String? {
    val name = staffName?.trim().takeUnless { it.isNullOrEmpty() } ?: return null
    val comma = name.indexOf(", ")
    return if (comma < 0) name else "${name.substring(comma + 2)} ${name.substring(0, comma)}".trim()
}

/** The card's date line: when the record became active, or when it was submitted if it never did. */
sealed interface RecordDate {
    /** The formatted date, e.g. "12 February 2024". */
    val date: String

    /** "Active since …". */
    data class ActiveSince(override val date: String) : RecordDate

    /** "Submitted …" — a record that was never activated. */
    data class Submitted(override val date: String) : RecordDate
}

/**
 * The activation date when there is one, else the submitted date, else null (no date line). A
 * [RecordStatus.Pending] record shows its submitted date even when the server also sends an
 * activation date — the field gateway does (a planned date on a client not yet activated), and
 * "Active since" on a Pending card contradicts its own status pill.
 */
fun recordDateOf(
    activationDate: List<Int?>?,
    submittedOnDate: List<Int?>?,
    status: RecordStatus = RecordStatus.Active,
): RecordDate? {
    val submitted = submittedOnDate.formatted()?.let(RecordDate::Submitted)
    if (status == RecordStatus.Pending && submitted != null) return submitted
    return activationDate.formatted()?.let(RecordDate::ActiveSince) ?: submitted
}

/** Sort key for "Activation date, newest first": pending records (no date) sort last. */
fun activationSortKey(activationDate: List<Int?>?): Int =
    activationDate?.filterNotNull()?.takeIf { it.size == DATE_PARTS }
        ?.let { (y, m, d) -> -(y * YEAR_WEIGHT + m * MONTH_WEIGHT + d) }
        ?: Int.MAX_VALUE

private fun List<Int?>?.formatted(): String? =
    this?.filterNotNull()?.takeIf { it.size == DATE_PARTS }
        ?.let { (y, m, d) -> runCatching { DateHelper.getDateMonthYearString(listOf(d, m, y)) }.getOrNull() }

/** Two letters for the avatar: first letter of the first name and of the last name, else of the first two words. */
fun initialsOf(firstname: String?, lastname: String?, displayName: String?): String {
    val first = firstname?.trim()?.firstOrNull()
    val last = lastname?.trim()?.firstOrNull()
    if (first != null && last != null) return "$first$last".uppercase()
    return displayName.orEmpty().trim().split(WHITESPACE).filter { it.isNotEmpty() }
        .take(2).joinToString("") { it.first().toString() }.uppercase()
}

private const val DATE_PARTS = 3
private const val YEAR_WEIGHT = 10_000
private const val MONTH_WEIGHT = 100
private val WHITESPACE = Regex("\\s+")
