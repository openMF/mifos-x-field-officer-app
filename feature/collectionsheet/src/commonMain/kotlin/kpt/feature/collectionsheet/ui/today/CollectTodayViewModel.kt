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

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.submit.SubmitOutbox
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.access.AccessControl
import kpt.core.data.center.CenterRepository
import kpt.core.data.collectionsheet.COLLECTION_RUN_FORM_KEY
import kpt.core.data.collectionsheet.CollectionSheetCommandRepository
import kpt.core.data.collectionsheet.CollectionSheetRepository
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.office.OfficeRepository
import kpt.core.data.session.SessionRepository
import kpt.core.data.staff.StaffRepository
import kpt.core.model.access.AppFeature
import kpt.core.model.collectionsheet.CollectionRunDraft
import kpt.core.model.collectionsheet.IndividualCollectionSheet
import kpt.core.model.collectionsheet.RUN_DATE_FORMAT
import kpt.core.model.collectionsheet.RequestCollectionSheetPayload
import kpt.core.model.collectionsheet.RunRepayment
import kpt.core.model.dashboard.DashboardLoan
import kpt.core.model.objects.collectionsheets.CollectionSheetRequestPayload
import kpt.core.model.objects.users.User
import kpt.core.model.utils.DateConstants
import kotlin.time.Clock

/**
 * Collect's Today list (FR-COL-01): today's centre meetings and the people due on the individual sheet, with the
 * amount due per currency and which runs are kept on this phone. Whose book: the user's own when they have a staff
 * record, else their office's — an office-wide user may change office, officer and date ([CollectTodayAction.Scope]).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CollectTodayViewModel(
    private val sessionRepository: SessionRepository,
    private val dashboardRepository: DashboardRepository,
    private val sheets: CollectionSheetRepository,
    private val centers: CenterRepository,
    private val accessControl: AccessControl,
    private val outbox: SubmitOutbox<CollectionRunDraft>,
    private val offices: OfficeRepository,
    private val staff: StaffRepository,
    private val commands: CollectionSheetCommandRepository,
) : BaseViewModel<CollectTodayState, CollectTodayEvent, CollectTodayAction>(CollectTodayState()) {

    private val streams = mutableListOf<ScreenDataStream<*>>()

    private fun <S : ScreenDataStream<*>> S.tracked(): S = also { streams += it }

    init {
        viewModelScope.launch {
            val user = sessionRepository.sessionStream(viewModelScope).state
                .filterIsInstance<ScreenState.Content<User>>()
                .first()
                .data
            start(user)
        }
    }

    private fun start(user: User) {
        // A user with no staff record (or whose user read fails) collects for their whole office — never a wait.
        val staff: Flow<StaffLink> = dashboardRepository.userStream(user.userId, viewModelScope).tracked().state
            .mapNotNull { s ->
                when (s) {
                    ScreenState.Loading -> null
                    is ScreenState.Content -> StaffLink(s.data.staffId?.toInt())
                    else -> StaffLink(null)
                }
            }
            .distinctUntilChanged()
        // The business date when it can be read, else the phone's date — the list never waits on it.
        val day: Flow<String> = dashboardRepository.businessDateStream(viewModelScope).tracked().state
            .mapNotNull { s ->
                when (s) {
                    ScreenState.Loading -> null
                    is ScreenState.Content -> s.data
                    else -> Clock.System.todayIn(TimeZone.currentSystemDefault()).toString()
                }
            }
            .distinctUntilChanged()
        combine(staff, day) { link, date ->
            CollectScope(officeId = user.officeId.toInt(), staffId = link.staffId, date = date)
        }.onEach { scope ->
            updateState { copy(scope = state.scope ?: scope, officeWide = scope.staffId == null) }
        }.launchIn(viewModelScope)

        stateFlow.map { it.scope }.distinctUntilChanged().flatMapLatest { scope ->
            if (scope == null) flowOf(ScreenState.Loading) else today(scope)
        }.onEach { s -> updateState { copy(today = s) } }.launchIn(viewModelScope)
    }

    private fun today(scope: CollectScope): Flow<ScreenState<TodayView>> {
        val sheet = sheets.individualCollectionSheetStream(scope.request(), viewModelScope).tracked()
        val late: Flow<Map<Int, Int>> = if (accessControl.access.value.canView(AppFeature.LOAN)) {
            dashboardRepository.loansStream(DashboardRepository.STATUS_ACTIVE, viewModelScope).tracked().state
                .map { s -> (s as? ScreenState.Content)?.data.orEmpty().lateDays(scope.date) }
        } else {
            flowOf(emptyMap())
        }
        return combine(sheet.state, late, meetings(scope), visits(scope.date)) { s, lateByLoan, stops, seen ->
            when (s) {
                is ScreenState.Content -> ScreenState.Content(
                    s.data.toToday(scope.date, lateByLoan, stops, seen),
                    s.fetchedAt,
                    s.freshnessSignal,
                )
                ScreenState.Empty ->
                    ScreenState.Content(IndividualCollectionSheet().toToday(scope.date, lateByLoan, stops, seen))
                else -> s.withoutData()
            }
        }
    }

    /** Who was visited on [date]: what this phone sent, and the runs it is still keeping to send. */
    private fun visits(date: String): Flow<List<RunRepayment>> = combine(
        commands.visitsOn(date),
        outbox.observeAllByFormKey(COLLECTION_RUN_FORM_KEY).map { entries ->
            entries.map { it.payload }.filter { it.date == date }.flatMap { it.repayments + it.notPaid }
        },
    ) { sent, kept -> sent + kept }

    /** Today's centre meetings in scope (their calendar has today), each with its sheet's amount due. */
    private fun meetings(scope: CollectScope): Flow<List<MeetingStop>> {
        if (!accessControl.access.value.canView(AppFeature.CENTER)) return flowOf(emptyList())
        val ymd = scope.date.split('-').map { it.toInt() }
        return centers.centersStream(viewModelScope).tracked().state.flatMapLatest { s ->
            val ids = (s as? ScreenState.Content)?.data.orEmpty()
                .filter { c ->
                    if (scope.staffId != null) c.staffId == scope.staffId else c.officeId == scope.officeId
                }
                .mapNotNull { it.id }
                .take(MAX_CENTRES)
            if (ids.isEmpty()) return@flatMapLatest flowOf(emptyList())
            combine(ids.map { centers.centerWithMeetingStream(it, viewModelScope).tracked().state }) { rows ->
                rows.mapNotNull { (it as? ScreenState.Content)?.data }
                    .filter { c -> c.collectionMeetingCalendar.nextTenRecurringDates.any { it == ymd } }
                    .map { c ->
                        MeetingStop(
                            centreId = c.id ?: 0,
                            name = c.name.orEmpty(),
                            calendarId = c.collectionMeetingCalendar.id,
                            time = c.collectionMeetingCalendar.meetingTime?.toString()?.trim('"'),
                        )
                    }
            }
        }.map { stops -> stops.map { it.withDue(scope) } }
    }

    private suspend fun MeetingStop.withDue(scope: CollectScope): MeetingStop {
        val sheet = runCatching {
            sheets.productiveSheet(
                centreId,
                CollectionSheetRequestPayload(
                    calendarId = calendarId,
                    dateFormat = RUN_DATE_FORMAT,
                    locale = DateConstants.LOCALE,
                    transactionDate = scope.runDate(),
                ),
            )
        }.getOrNull() ?: return this
        val people = sheet.groups.flatMap { it.clients }
        val loans = people.flatMap { it.loans.orEmpty() }
        return copy(members = people.size, due = loans.amounts(), memberIds = people.map { it.clientId }.toSet())
    }

    override fun handleAction(action: CollectTodayAction) {
        when (action) {
            is CollectTodayAction.Filter -> updateState { copy(filter = action.filter) }
            is CollectTodayAction.Scope -> updateState { copy(scope = action.scope) }
            CollectTodayAction.Refresh -> streams.forEach { it.retry() }
            CollectTodayAction.OpenScope -> openScope()
            is CollectTodayAction.ScopeOffice -> pickOffice(action.officeId)
            is CollectTodayAction.ScopeOfficer -> editScope { copy(staffId = action.staffId) }
            is CollectTodayAction.ScopeDay -> editScope { copy(date = date.plusDays(action.days)) }
            is CollectTodayAction.ScopeDate -> editScope { copy(date = action.date) }
            CollectTodayAction.ApplyScope -> state.scopeEditor?.let { e ->
                updateState { copy(scope = CollectScope(e.officeId, e.staffId, e.date), scopeEditor = null) }
            }
            CollectTodayAction.CloseScope -> updateState { copy(scopeEditor = null) }
            is CollectTodayAction.Search -> updateState { copy(query = action.query) }
        }
    }

    private fun editScope(change: ScopeEditor.() -> ScopeEditor) =
        updateState { copy(scopeEditor = scopeEditor?.change()) }

    /** Only office-wide users get the sheet; an officer with a staff record always sees their own book. */
    private fun openScope() {
        val scope = state.scope ?: return
        if (!state.officeWide) return
        val editor = ScopeEditor(officeId = scope.officeId, staffId = scope.staffId, date = scope.date)
        updateState { copy(scopeEditor = editor) }
        // stream-seed: loads the scope editor's office options once the editor is open — picker data, not a
        // screen read copied into state.
        offices.officesStream(viewModelScope).state
            .mapNotNull { (it as? ScreenState.Content)?.data }
            .onEach { list -> editScope { copy(offices = list.map { Pick(it.id, it.name.orEmpty()) }) } }
            .launchIn(viewModelScope)
        loadOfficers(scope.officeId)
    }

    private fun pickOffice(officeId: Int) {
        editScope { copy(officeId = officeId, staffId = null, officers = emptyList()) }
        loadOfficers(officeId)
    }

    private fun loadOfficers(officeId: Int) {
        // stream-seed: loads the scope editor's officer options for the chosen office — picker data, not a
        // screen read copied into state.
        staff.staffStream(officeId, viewModelScope).state
            .mapNotNull { (it as? ScreenState.Content)?.data }
            .onEach { list ->
                val officers = list.filter { it.isLoanOfficer != false && it.isActive != false }
                    .mapNotNull { s -> s.id?.let { Pick(it, s.displayName.orEmpty()) } }
                editScope { if (this.officeId == officeId) copy(officers = officers) else this }
            }
            .launchIn(viewModelScope)
    }

    private companion object {
        const val MAX_CENTRES = 20
    }
}

/** The user's staff record, or none (whole office). A wrapper so "no staff record" is a value, not a skip. */
private data class StaffLink(val staffId: Int?)

/**
 * Whose sheet and which day.
 *
 * @property officeId the office the individual sheet is generated for
 * @property staffId the officer it is narrowed to; null for the whole office
 * @property date the day, `yyyy-MM-dd`
 */
data class CollectScope(val officeId: Int, val staffId: Int?, val date: String) {
    /** [date] as Fineract reads it. */
    fun runDate(): String = CollectionRunDraft(
        kind = kpt.core.model.collectionsheet.RunKind.INDIVIDUAL,
        officeId = officeId,
        date = date,
        place = "",
        repayments = emptyList(),
        idempotencyKey = "",
    ).transactionDate

    /** The individual sheet's generate request. */
    fun request() = RequestCollectionSheetPayload(
        dateFormat = RUN_DATE_FORMAT,
        locale = DateConstants.LOCALE,
        officeId = officeId,
        staffId = staffId,
        transactionDate = runDate(),
    )
}

/** Days late per loan id on [date] (`yyyy-MM-dd`), from each active loan's oldest unpaid installment. */
internal fun List<DashboardLoan>.lateDays(date: String): Map<Int, Int> {
    val today = runCatching { LocalDate.parse(date) }.getOrNull() ?: return emptyMap()
    return mapNotNull { loan ->
        val (y, m, d) = loan.overdueSinceDate?.takeIf { it.size >= DATE_PARTS } ?: return@mapNotNull null
        val since = runCatching { LocalDate(y, m, d) }.getOrNull() ?: return@mapNotNull null
        val days = (today.toEpochDays() - since.toEpochDays()).toInt()
        if (days > 0) loan.id.toInt() to days else null
    }.toMap()
}

/** The step each loan's currency takes amounts in, for loans that have one (the server rounds down to it). */
internal fun List<DashboardLoan>.amountSteps(): Map<Int, Int> =
    filter { it.currencyMultiple > 1 }.associate { it.id.toInt() to it.currencyMultiple }

private const val DATE_PARTS = 3

/**
 * The individual sheet as people: each client once, with their loans; largest due first. [visits] (the day's record)
 * marks who was visited and for how much. Someone paid in full is no longer on the server's sheet, so they come back
 * from the record, with what they owed when they paid.
 */
internal fun IndividualCollectionSheet.toToday(
    date: String,
    lateByLoan: Map<Int, Int>,
    meetings: List<MeetingStop>,
    visits: List<RunRepayment> = emptyList(),
): TodayView {
    val byClient = visits.groupBy { it.clientId }
    val listed = clients.orEmpty().mapNotNull { c ->
        val loans = c.loans.orEmpty().filter { it.amountDue > 0.0 }.map { it.toLoanDue() }
        if (loans.isEmpty()) {
            null
        } else {
            PersonDue(
                clientId = c.clientId,
                name = c.clientName.orEmpty().toNameCase(),
                loans = loans,
                daysLate = loans.mapNotNull { lateByLoan[it.loanId] }.maxOrNull(),
            )
        }
    }
    val remaining = listed.flatMap { it.loans }.amountsOf()
    // Meeting members were visited in their meeting's run; they are not individual clients.
    val members = meetings.flatMap { it.memberIds }.toSet()
    val paidOff = byClient.filterKeys { id -> id !in members && listed.none { it.clientId == id } }
        .map { (id, seen) -> PersonDue(id, seen.first().clientName.toNameCase(), emptyList()) }
    val people = (listed + paidOff).map { it.visited(byClient[it.clientId].orEmpty()) }
        .sortedByDescending { p -> p.loans.sumOf { it.due } }
    val visitedIds = byClient.keys
    return TodayView(
        date = date,
        meetings = meetings.map { m -> m.copy(visited = m.memberIds.count { it in visitedIds }) },
        people = people,
        due = (remaining + meetings.flatMap { it.due }).merged(),
    )
}

/**
 * [this] person after the day's [seen] record: each recorded loan owes what it did when it was collected (the sheet has
 * since lowered or dropped it), and the visit is Collected, Partly or Not paid by what came in against that.
 */
internal fun PersonDue.visited(seen: List<RunRepayment>): PersonDue {
    if (seen.isEmpty()) return this
    val owed = seen.groupBy { it.loanId }.mapValues { (_, r) -> r.maxOf { it.due } }
    val recorded = seen.distinctBy { it.loanId }.map { r ->
        val listed = loans.firstOrNull { it.loanId == r.loanId }
        (listed ?: LoanDue(r.loanId, "", "", 0.0, r.currencyCode)).copy(due = owed.getValue(r.loanId))
    }
    val all = recorded + loans.filter { l -> l.loanId !in owed }
    val collected = seen.filter { it.amount > 0.0 }.map { Amount(it.amount, it.currencyCode) }.merged()
    val due = all.amountsOf()
    val paidAll = due.all { d -> (collected.firstOrNull { it.code == d.code }?.value ?: 0.0) + CENT >= d.value }
    val visit = when {
        collected.isEmpty() -> Visit.NOT_PAID
        paidAll -> Visit.COLLECTED
        else -> Visit.PARTLY
    }
    return copy(loans = all, collected = collected, visit = visit)
}

private const val CENT = 0.005

/** Loading / NoNetwork / Error / Unauthenticated carry no data, so they pass through as any type. */
@Suppress("UNCHECKED_CAST")
internal fun <T> ScreenState<*>.withoutData(): ScreenState<T> = this as ScreenState<T>

/** `2026-12-10` plus [days]; an unreadable date stays as it is. */
internal fun String.plusDays(days: Int): String =
    runCatching { LocalDate.parse(this).plus(days, DateTimeUnit.DAY).toString() }.getOrDefault(this)
