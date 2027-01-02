/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.infra.DraftInventory
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.combineContent
import kpt.core.base.store.screen.combineScreenStates
import kpt.core.base.store.screen.mapContent
import kpt.core.base.store.screen.switchScreenStream
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.access.AccessControl
import kpt.core.data.center.CenterRepository
import kpt.core.data.checkerinbox.CheckerInboxCommandRepository
import kpt.core.data.checkerinbox.CheckerInboxRepository
import kpt.core.data.client.ClientRepository
import kpt.core.data.collectionsheet.CollectionSheetRepository
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.offline.OfflineSyncRepository
import kpt.core.data.recent.RecentRecordsRepository
import kpt.core.data.report.ReportRepository
import kpt.core.data.serverconfig.ServerConfigRepository
import kpt.core.data.session.SessionRepository
import kpt.core.model.access.Access
import kpt.core.model.access.AppFeature
import kpt.core.model.access.UserAction
import kpt.core.model.center.Center
import kpt.core.model.center.CenterWithAssociations
import kpt.core.model.center.CentreLocation
import kpt.core.model.collectionsheet.IndividualCollectionSheet
import kpt.core.model.collectionsheet.RequestCollectionSheetPayload
import kpt.core.model.dashboard.DashboardLoan
import kpt.core.model.dashboard.DashboardScope
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.dashboard.DueTodayLoan
import kpt.core.model.dashboard.PORTFOLIO_REPORT
import kpt.core.model.dashboard.ownedBy
import kpt.core.model.dashboard.portfolioBooks
import kpt.core.model.dashboard.withPar30
import kpt.core.model.objects.collectionsheets.CollectionSheetRequestPayload
import kpt.core.model.objects.collectionsheets.LoanCollectionSheet
import kpt.core.model.objects.users.User
import kpt.core.model.offline.SyncJobStatus
import kpt.core.model.recent.RecentKind
import kpt.core.model.utils.ServerConfig
import kpt.feature.home.search.searchTypes

/**
 * The D4 Home (MIFOSAC-860, home ui.yaml + data-flow.yaml): one Home per role, each module its own stream and its
 * own [ScreenState], so one slow or failing source never blanks the others. A module whose permission is absent is
 * never subscribed and never shown — no request, no 403 (IA rules 1 and 4).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val sessionRepository: SessionRepository,
    private val dashboardRepository: DashboardRepository,
    private val checkerInboxRepository: CheckerInboxRepository,
    private val checkerInboxCommands: CheckerInboxCommandRepository,
    private val collectionSheetRepository: CollectionSheetRepository,
    private val centerRepository: CenterRepository,
    private val reportRepository: ReportRepository,
    private val draftInventory: DraftInventory,
    private val offlineSyncRepository: OfflineSyncRepository,
    private val networkMonitor: NetworkMonitor,
    private val serverConfigRepository: ServerConfigRepository,
    private val recentRecordsRepository: RecentRecordsRepository,
    private val accessControl: AccessControl,
    private val clientRepository: ClientRepository,
) : BaseViewModel<HomeState, Nothing, HomeAction>(HomeState()) {

    private val access: Access get() = accessControl.access.value

    /** Every remote stream behind a module — what Refresh and Retry re-request. */
    private val streams = mutableSetOf<ScreenDataStream<*>>()

    private var approvalsStream: ScreenDataStream<*>? = null

    // ── the session → user → scope chain every card reads (cold; the screen's collection activates it) ──
    private val sessionUser: Flow<User> = sessionRepository.sessionStream(viewModelScope).state
        .filterIsInstance<ScreenState.Content<User>>()
        .map { it.data }
        .distinctUntilChanged()

    private val userStream: ScreenDataStream<DashboardUser> = sessionUser
        .map { it.userId }
        .distinctUntilChanged()
        .switchScreenStream { id -> dashboardRepository.userStream(id, viewModelScope) }
        .tracked()

    private val businessDate: ScreenDataStream<String> =
        dashboardRepository.businessDateStream(viewModelScope).tracked()

    /** The staff link scopes the book. Until it answers, wait; if it cannot be read, fall back to the office. */
    private val dashboardScope: Flow<DashboardScope> = combine(sessionUser, userStream.state) { user, me ->
        when (me) {
            is ScreenState.Content -> DashboardScope(user.officeId, me.data.staffId, user.username.orEmpty())
            else -> DashboardScope(user.officeId, null, user.username.orEmpty())
        }
    }.distinctUntilChanged()

    // Shared: the attention, branch and greeting surfaces all read today's figures off one subscription.
    private val today: Flow<ScreenState<Today>>? =
        if (access.canView(AppFeature.COLLECTIONSHEET) || access.canView(AppFeature.LOAN)) {
            todayStream(businessDate, dashboardScope)
                .shareIn(viewModelScope, SharingStarted.WhileSubscribed(SHARE_TIMEOUT_MS), replay = 1)
        } else {
            null
        }

    private val businessDayFlow: Flow<LocalDate?> = businessDay(businessDate)

    // ── each card its own exposed stream (vm-stream-idiom); the screen renders + aggregates them ──

    /** The officer's next centre meeting, with its place and dues; null without CALENDAR + CENTER. */
    val nextStop: Flow<ScreenState<NextStop>>? =
        if (access.canView(AppFeature.CALENDAR) && access.canView(AppFeature.CENTER)) {
            // Shared: the screen AND the greeting (meetings-today) read it, and its collection sheet is a direct
            // fetch, not a Store read — so one subscription serves both and it is asked for only once.
            nextStopStream(businessDate, dashboardScope).withPlace()
                .shareIn(viewModelScope, SharingStarted.WhileSubscribed(SHARE_TIMEOUT_MS), replay = 1)
        } else {
            null
        }

    /** Overdue, due-today and missing-KYC counts; null when none of those permissions are held. */
    val attention: Flow<ScreenState<Attention>>? = attentionStream(dashboardScope, today)

    /** The officer's own pending loan / client submissions; null without LOAN or CLIENT. */
    val submissions: Flow<ScreenState<List<Submission>>>? =
        if (access.canView(AppFeature.LOAN) || access.canView(AppFeature.CLIENT)) {
            sessionUser.flatMapLatest { submissionsStream(it, businessDate) ?: flowOf(ScreenState.Empty) }
        } else {
            null
        }

    /** The maker-checker queue the user may decide; null without any checker right. Shared with the greeting. */
    val approvals: Flow<ScreenState<Approvals>>? =
        if (access.hasAnyCheckerRight()) {
            approvalsCardStream().shareIn(viewModelScope, SharingStarted.WhileSubscribed(SHARE_TIMEOUT_MS), replay = 1)
        } else {
            null
        }

    /** Branch collected-percent + PAR30 for whoever decides on others' work; null otherwise. */
    val branch: Flow<ScreenState<BranchToday>>? =
        if (access.canView(AppFeature.LOAN) && access.canDecide()) branchCardStream(today, businessDayFlow) else null

    /** The loan book — the user's own or the office's; null without the report right or READ_LOAN. */
    val portfolio: Flow<ScreenState<Portfolio>>? = portfolioCardStream(dashboardScope, businessDayFlow)

    /** The reports the user may run; null without any report right. */
    val reports: Flow<ScreenState<List<HomeReport>>>? =
        if (access.canRunReports()) reportsCardStream() else null

    /** Name, initials, tenant, business date, dues, meetings and pending-approval count for the header. */
    val greeting: Flow<HomeGreeting> = greetingStream()

    init {
        syncStatus()
        // Local and per user: recently opened clients the role can still read.
        recentRecordsRepository.recent
            .combine(accessControl.access) { recent, access ->
                recent.filter { it.kind == RecentKind.CLIENT && access.canView(AppFeature.CLIENT) }.take(MAX_RECENT)
            }
            .onEach { recent -> updateState { copy(recent = recent) } }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            sessionUser.first()
            updateState {
                copy(
                    ready = true,
                    actions = HomeQuickAction.entries.filter { it.isAllowed(access) },
                    canCreate = access.canCreateAnything(),
                    searchable = access.searchTypes().isNotEmpty(),
                    allActions = allowedActions(access),
                )
            }
        }
    }

    override fun handleAction(action: HomeAction) {
        when (action) {
            HomeAction.Refresh -> streams.forEach { it.retry() }
            HomeAction.RetrySync -> viewModelScope.launch {
                draftInventory.observeAll().first()
                    .filter { it.status == SubmitOutboxStatus.FAILED }
                    .forEach { draftInventory.retry(it.id) }
            }
            is HomeAction.AvatarMenu -> updateState { copy(avatarMenuOpen = action.open) }
            is HomeAction.AllActions -> updateState { copy(allActionsOpen = action.open) }
            is HomeAction.Approve -> updateState { copy(confirming = action.approval) }
            HomeAction.CancelApprove -> updateState { copy(confirming = null) }
            HomeAction.ConfirmApprove -> approve()
        }
    }

    private fun approve() {
        val approval = state.confirming ?: return
        updateState { copy(confirming = null) }
        viewModelScope.launch {
            checkerInboxCommands.approveCheckerEntry(approval.auditId)
            // The row leaves the list once the inbox reloads; a failure leaves it there to try again.
            approvalsStream?.retry()
        }
    }

    // ───────────────────────────────────────────── local ─────────────────────────────────────────────

    private fun syncStatus() {
        combine(
            draftInventory.observeAll(),
            networkMonitor.isOnline,
            offlineSyncRepository.latestJob,
        ) { drafts, online, job ->
            SyncStatus(
                waiting = drafts.count {
                    it.status == SubmitOutboxStatus.PENDING || it.status == SubmitOutboxStatus.RETRYING
                },
                sending = drafts.count { it.status == SubmitOutboxStatus.RETRYING },
                failed = drafts.count { it.status == SubmitOutboxStatus.FAILED },
                online = online,
                firstSync = job?.takeIf { it.status == SyncJobStatus.RUNNING }?.let { Progress(it.done, it.total) },
            )
        }.onEach { sync -> updateState { copy(sync = sync) } }.launchIn(viewModelScope)
    }

    // ───────────────────────────────────────────── start ─────────────────────────────────────────────

    private fun <S : ScreenDataStream<*>> S.tracked(): S = also { streams += it }

    /**
     * The header, folding every source that feeds it: name + initials from the user read, tenant from the
     * server config, the business date, today's dues, the meetings-today count off the next-stop card and the
     * pending-approval count off the approvals card — each its own cold read, combined, nothing copied into state.
     */
    private fun greetingStream(): Flow<HomeGreeting> {
        val base: Flow<HomeGreeting> = combine(
            sessionUser,
            userStream.state,
            serverConfigRepository.serverConfigStream(viewModelScope).state,
        ) { user, me, config ->
            val self = (me as? ScreenState.Content)?.data
            val first = self?.firstname?.trim().orEmpty().ifEmpty { user.username.orEmpty() }.toNameCase()
            val last = self?.lastname?.trim().orEmpty()
            HomeGreeting(
                firstName = first,
                initials = (first.take(1) + last.take(1)).uppercase(),
                username = user.username.orEmpty(),
                officeName = user.officeName.orEmpty(),
                tenant = (config as? ScreenState.Content<ServerConfig>)?.data?.tenant.orEmpty(),
            )
        }
        val dueToday: Flow<List<Money>> =
            today?.map { (it as? ScreenState.Content)?.data?.due.orEmpty() } ?: flowOf(emptyList())
        val date: Flow<String?> = businessDate.state.map { (it as? ScreenState.Content)?.data }
        val meetings: Flow<Int?> = nextStop
            ?.map { s -> ((s as? ScreenState.Content)?.data as? NextStop.Meeting)?.let { meetingsToday } ?: 0 }
            ?: flowOf(null)
        val pending: Flow<Int?> = approvals?.map { (it as? ScreenState.Content)?.data?.total } ?: flowOf(null)
        return combine(base, dueToday, date, meetings, pending) { g, due, d, m, p ->
            g.copy(businessDate = d, meetingsToday = m, dueToday = due, pendingApprovals = p)
        }
    }

    // ─────────────────────────────────── next stop, follow-ups, submissions ───────────────────────────────────

    private var meetingsToday = 0

    private fun nextStopStream(
        businessDate: ScreenDataStream<String>,
        scope: Flow<DashboardScope>,
    ): Flow<ScreenState<NextStop>> {
        val centers = centerRepository.centersStream(viewModelScope).tracked()
        val meetings: Flow<ScreenState<NextStop>> = businessDate.state.then { date ->
            val ymd = date.split('-').map { it.toInt() }
            centers.state
                .combineContent(scope) { list, sc, _ -> list.inScope(sc).mapNotNull { it.id }.take(MAX_CENTERS) }
                .then { ids ->
                    if (ids.isEmpty()) {
                        flowOf(ScreenState.Content(NextStop.NoMeetings(null)))
                    } else {
                        combineScreenStates(
                            ids.map { id ->
                                centerRepository.centerWithMeetingStream(id, viewModelScope).tracked().state
                            },
                        ).mapContent { rows, _ -> nextStopOf(rows.filterIsInstance<CenterWithAssociations>(), ymd) }
                    }
                }
        }
        if (!access.canView(AppFeature.COLLECTIONSHEET)) return meetings
        // The amount under Next stop is that centre's own: its collection sheet for the day (cached, so it shows
        // offline once fetched). Until it answers, or when there is none, the card shows no amount.
        return meetings.combine(businessDate.state) { stop, date -> stop to (date as? ScreenState.Content)?.data }
            .flatMapLatest { (stop, date) ->
                val meeting = (stop as? ScreenState.Content)?.data as? NextStop.Meeting
                val calendarId = meeting?.let { meetingCalendars[it.centerId] }
                if (meeting == null || date == null || calendarId == null) return@flatMapLatest flowOf(stop)
                flow {
                    emit(stop)
                    val sheet = runCatching {
                        collectionSheetRepository.productiveSheet(
                            meeting.centerId,
                            CollectionSheetRequestPayload(
                                calendarId = calendarId,
                                dateFormat = FINERACT_DATE_FORMAT,
                                locale = "en",
                                transactionDate = fineractDate(date),
                            ),
                        )
                    }.getOrNull() ?: return@flow
                    val clients = ArrayList(sheet.groups.flatMap { it.clients })
                    val day = todayFrom(IndividualCollectionSheet(clients = clients))
                    emit(ScreenState.Content(meeting.copy(due = day.due, clients = day.clients)))
                }
            }
    }

    /** Adds the meeting centre's saved place (cached; a tenant without the datatable leaves it unknown). */
    private fun Flow<ScreenState<NextStop>>.withPlace(): Flow<ScreenState<NextStop>> = flatMapLatest { s ->
        val meeting = (s as? ScreenState.Content)?.data as? NextStop.Meeting ?: return@flatMapLatest flowOf(s)
        placeStreams.getOrPut(meeting.centerId) {
            centerRepository.centreLocationStream(meeting.centerId, viewModelScope).tracked()
        }.state
            .map { p -> (p as? ScreenState.Content)?.data?.firstNotNullOfOrNull { it.point } }
            .distinctUntilChanged()
            .map { place -> if (place != null) ScreenState.Content(meeting.copy(place = place)) else s }
            .onStart { emit(s) }
    }

    /** One place stream per centre, however often the next stop re-emits. */
    private val placeStreams = mutableMapOf<Int, ScreenDataStream<List<CentreLocation>>>()

    /** Each meeting centre's collection-meeting calendar, by centre id — for its collection sheet. */
    private val meetingCalendars = mutableMapOf<Int, Int>()

    private fun nextStopOf(centers: List<CenterWithAssociations>, today: List<Int>): NextStop {
        val meetingToday = centers.filter { c -> c.collectionMeetingCalendar.nextTenRecurringDates.any { it == today } }
        meetingsToday = meetingToday.size
        meetingToday.forEach { c -> c.id?.let { meetingCalendars[it] = c.collectionMeetingCalendar.id } }
        val next = meetingToday
            .map { c -> c to c.collectionMeetingCalendar.meetingTime.toMeetingTime() }
            .sortedWith(compareBy(nullsLast()) { it.second })
            .firstOrNull()
        if (next != null) {
            return NextStop.Meeting(next.first.id ?: 0, next.first.name.orEmpty(), next.second, emptyList(), null)
        }
        val upcoming = centers.flatMap { it.collectionMeetingCalendar.nextTenRecurringDates }
            .filter { it.size >= 3 && it.isAfter(today) }
            .minWithOrNull(compareBy<List<Int>>({ it[0] }, { it[1] }, { it[2] }))
        return NextStop.NoMeetings(upcoming?.let { (y, m, d) -> "$y-${m.pad()}-${d.pad()}" })
    }

    private fun attentionStream(
        scope: Flow<DashboardScope>,
        today: Flow<ScreenState<Today>>?,
    ): Flow<ScreenState<Attention>>? {
        val overdue: Flow<ScreenState<CountAmount?>> = if (access.canView(AppFeature.LOAN)) {
            dashboardRepository.loansStream(DashboardRepository.STATUS_ACTIVE, viewModelScope).tracked().state
                .combineContent(scope) { list, sc, _ ->
                    val late = (if (sc.staffId != null) list.ownedBy(sc) else list).filter { it.inArrears }
                    CountAmount(late.size, late.money { it.totalOverdue })
                }
        } else {
            flowOf(ScreenState.Content(null))
        }
        val due: Flow<ScreenState<CountAmount?>> =
            today?.mapContent { t, _ -> CountAmount(t.clients ?: 0, t.due) } ?: flowOf(ScreenState.Content(null))
        // Documents missing: the officer's downloaded clients with no identifier — offline, from the device only.
        val kyc = access.canView(AppFeature.DOCUMENT) && access.canView(AppFeature.CLIENT)
        val missing: Flow<ScreenState<Int?>> = if (kyc) {
            scope.flatMapLatest { sc ->
                dashboardRepository.missingKycStream(sc.officeId, sc.staffId, viewModelScope).tracked().state
            }.map { s -> if (s is ScreenState.Content) ScreenState.Content(s.data.size) else ScreenState.Content(null) }
        } else {
            flowOf(ScreenState.Content(null))
        }
        if (!access.canView(AppFeature.LOAN) && today == null && !kyc) return null
        return combineScreenStates(overdue, due) { o, d -> Attention(o, d) }
            .combine(missing) { a, m ->
                val count = (m as? ScreenState.Content)?.data
                if (a is ScreenState.Content) a.copy(data = a.data.copy(missingKyc = count)) else a
            }
    }

    private fun submissionsStream(
        user: User,
        businessDate: ScreenDataStream<String>,
    ): Flow<ScreenState<List<Submission>>>? {
        val parts = buildList<Flow<ScreenState<List<Submission>>>> {
            if (access.canView(AppFeature.LOAN)) {
                add(
                    dashboardRepository.loansStream(DashboardRepository.STATUS_SUBMITTED, viewModelScope).tracked()
                        .state
                        .mapContent { list, _ ->
                            list.filter { it.submittedByUsername.equals(user.username, ignoreCase = true) }.map {
                                Submission.Loan(
                                    loanId = it.id,
                                    product = it.productName.orEmpty().toNameCase(),
                                    principal = Money(it.principal, it.currencyCode, it.currencySymbol),
                                    client = it.clientName.toNameCase(),
                                    waitedDays = it.submittedOnDate.toEpochDay(),
                                )
                            }
                        },
                )
            }
            if (access.canView(AppFeature.CLIENT)) {
                add(
                    dashboardRepository.clientsStream(user.officeId, "pending", viewModelScope).tracked().state
                        .mapContent { list, _ ->
                            list.map {
                                Submission.Client(it.id, it.displayName.toNameCase(), it.submittedOnDate.toEpochDay())
                            }
                        },
                )
            }
        }
        if (parts.isEmpty()) return null
        // waitedDays holds the submitted day (epoch days) until here, where the business date turns it into days.
        return businessDate.state.then { date ->
            val today = runCatching { LocalDate.parse(date).toEpochDays() }.getOrNull()
            combineScreenStates(parts).mapContent { lists, _ ->
                lists.filterIsInstance<List<*>>().flatten().filterIsInstance<Submission>().take(MAX_SUBMISSIONS)
                    .map { it.waitedSince(today) }
            }
        }
    }

    // ──────────────────────────────────────── approvals and the branch ────────────────────────────────────────

    /**
     * Fills in what the queue does not carry, through the streams' own combinators: a loan's product and amount from
     * the submitted loans (READ_LOAN), and whether a client has an identifier on file (READ_CLIENTIDENTIFIER).
     */
    private fun Flow<ScreenState<Approvals>>.withSubjectDetail(): Flow<ScreenState<Approvals>> {
        val withLoans = if (access.canView(AppFeature.LOAN)) {
            val submitted = dashboardRepository.loansStream(DashboardRepository.STATUS_SUBMITTED, viewModelScope)
                .tracked().state
            combineScreenStates(this, submitted) { approvals, loans -> approvals.withLoans(loans) }
        } else {
            this
        }
        if (!access.canView(AppFeature.CLIENTIDENTIFIER)) return withLoans
        return withLoans.then { approvals ->
            val ids = approvals.top.filter { it.subject is ApprovalSubject.Client }
                .mapNotNull { it.clientId }
                .distinct()
            if (ids.isEmpty()) {
                flowOf(ScreenState.Content(approvals))
            } else {
                combineScreenStates(
                    ids.map { clientRepository.clientIdentifiersStream(it, viewModelScope).tracked().state },
                ).mapContent { lists, _ ->
                    approvals.withKyc(ids.zip(lists.map { (it as List<*>).isNotEmpty() }).toMap())
                }
            }
        }
    }

    /** The business date as a day; null until it answers or when it cannot be read (PAR30 is then unknown). */
    private fun businessDay(businessDate: ScreenDataStream<String>): Flow<LocalDate?> = businessDate.state
        .map { s -> (s as? ScreenState.Content)?.data?.let { runCatching { LocalDate.parse(it) }.getOrNull() } }
        .distinctUntilChanged()

    /** The maker-checker queue, filled in with loan + client-identifier detail through the streams' combinators. */
    private fun approvalsCardStream(): Flow<ScreenState<Approvals>> {
        val tasks = checkerInboxRepository.checkerTasksStream(viewModelScope).tracked()
        approvalsStream = tasks
        return tasks.state.mapContent { list, _ ->
            val sorted = list.sortedBy { it.madeOnDate }
            Approvals(top = sorted.take(MAX_APPROVALS).map { it.toApproval() }, total = list.size)
        }.withSubjectDetail()
    }

    /**
     * Branch figures for whoever approves, activates or checks — the branch's book, not their own. Nothing to
     * report is no card at all (IA rule 2, [ScreenState.Empty]), never "— —".
     */
    private fun branchCardStream(
        today: Flow<ScreenState<Today>>?,
        businessDay: Flow<LocalDate?>,
    ): Flow<ScreenState<BranchToday>> {
        val active = dashboardRepository.loansStream(DashboardRepository.STATUS_ACTIVE, viewModelScope).tracked()
        val day = today ?: flowOf(ScreenState.Content(null))
        return combine(active.state, day, businessDay) { loans, t, date ->
            when (loans) {
                is ScreenState.Content -> {
                    val branch = BranchToday(
                        collectedPercent = (t as? ScreenState.Content)?.data?.collectedPercent(),
                        par30 = loans.data.par30(date),
                    )
                    if (branch.collectedPercent == null && branch.par30 == null) {
                        ScreenState.Empty
                    } else {
                        ScreenState.Content(branch)
                    }
                }
                else -> loans.mapNonContent()
            }
        }
    }

    /**
     * The loan book (ui.yaml#portfolio). Whose book follows the data: the office's for whoever decides on others'
     * work or has no staff record, else the officer's own. Where it comes from follows the permissions: the Active
     * Loans - Summary report (its own READ_ permission), else the active loans already on the device (READ_LOAN),
     * else no card at all (null).
     */
    private fun portfolioCardStream(
        scope: Flow<DashboardScope>,
        businessDay: Flow<LocalDate?>,
    ): Flow<ScreenState<Portfolio>>? {
        val report = access.canRunReport(PORTFOLIO_REPORT)
        val loans = access.canView(AppFeature.LOAN)
        if (!report && !loans) return null
        val branch = access.canDecide()
        val active = if (loans) {
            dashboardRepository.loansStream(DashboardRepository.STATUS_ACTIVE, viewModelScope).tracked()
        } else {
            null
        }
        // The report names a currency only by its symbol (MXN and USD both print "$"), so it runs once per currency
        // code the user's loans are in. Until the loans answer, wait; if they cannot be read, run it once for all.
        val codes: Flow<List<String>> = active?.state
            ?.mapNotNull { s ->
                when (s) {
                    ScreenState.Loading -> null
                    is ScreenState.Content -> s.data.map { it.currencyCode }.filter(String::isNotBlank).distinct()
                    else -> emptyList()
                }
            }
            ?.distinctUntilChanged()
            ?: flowOf(emptyList())
        return scope.flatMapLatest { sc ->
            val office = branch || sc.staffId == null
            fun mine(list: List<DashboardLoan>) = if (office) list else list.ownedBy(sc)
            if (report) {
                // The report gives the totals but has no days-late threshold, so PAR30 comes from the same scope's
                // loans; without READ_LOAN it stays unknown and the card shows no PAR.
                val loansNow: Flow<List<DashboardLoan>?> =
                    active?.state?.map { (it as? ScreenState.Content)?.data } ?: flowOf(null)
                codes.flatMapLatest { currencies ->
                    val staff = sc.staffId.takeUnless { office }
                    val books = dashboardRepository.portfolioStream(sc.officeId, staff, currencies, viewModelScope)
                        .tracked().state
                    combine(books, loansNow, businessDay) { s, list, date ->
                        s.mapData { Portfolio(office, if (list == null) it else it.withPar30(mine(list), date), false) }
                    }
                }
            } else {
                combine(requireNotNull(active).state, businessDay) { s, date ->
                    s.mapData { list -> Portfolio(office, mine(list).portfolioBooks(date), fromDevice = true) }
                }
            }
        }
    }

    // ───────────────────────────────────────────── shared ─────────────────────────────────────────────

    /** The reports the user may run — each only with its own READ_&lt;report&gt; permission. */
    private fun reportsCardStream(): Flow<ScreenState<List<HomeReport>>> =
        reportRepository.reportTypesStream(viewModelScope).tracked().state
            .mapContent { list, _ ->
                list.mapNotNull { it.reportName?.takeIf(String::isNotBlank) }
                    .filter { access.canRunReport(it) }
                    .distinct()
                    .take(MAX_REPORTS)
                    .map(::HomeReport)
            }

    /**
     * Today's due and collected: from the collection sheet, or — without READ_COLLECTIONSHEET — computed from the
     * officer's active loans' schedules for the business date.
     */
    private fun todayStream(
        businessDate: ScreenDataStream<String>,
        scope: Flow<DashboardScope>,
    ): Flow<ScreenState<Today>> {
        if (!access.canView(AppFeature.COLLECTIONSHEET)) {
            val active = dashboardRepository.loansStream(DashboardRepository.STATUS_ACTIVE, viewModelScope).tracked()
            return businessDate.state.then { date ->
                active.state.combineContent(scope) { list, sc, _ -> if (sc.staffId != null) list.ownedBy(sc) else list }
                    .then { owned ->
                        dashboardRepository.dueTodayStream(date, owned.map { it.id }, viewModelScope).tracked()
                            .state.mapContent { rows, _ -> todayFrom(rows) }
                    }
            }
        }
        return businessDate.state.then { date ->
            scope.flatMapLatest { s ->
                collectionSheetRepository.individualCollectionSheetStream(
                    RequestCollectionSheetPayload(
                        dateFormat = FINERACT_DATE_FORMAT,
                        locale = "en",
                        officeId = s.officeId.toInt(),
                        staffId = s.staffId?.toInt(),
                        transactionDate = fineractDate(date),
                    ),
                    viewModelScope,
                ).tracked().state.mapContent { sheet, _ -> todayFrom(sheet) }
            }
        }
    }

    private fun List<Center>.inScope(scope: DashboardScope): List<Center> =
        filter { c ->
            if (scope.staffId != null) c.staffId?.toLong() == scope.staffId else c.officeId?.toLong() == scope.officeId
        }

    private companion object {
        const val FINERACT_DATE_FORMAT = "dd MMMM yyyy"
        const val MAX_CENTERS = 20
        const val MAX_RECENT = 5
        const val MAX_SUBMISSIONS = 3
        const val MAX_APPROVALS = 3
        const val MAX_REPORTS = 3
        const val SHARE_TIMEOUT_MS = 5_000L
    }
}

/**
 * The day's collection figures.
 *
 * @property clients clients with something due today
 * @property due what is still to collect, per currency
 * @property collected what was already collected, per currency
 */
internal data class Today(val clients: Int?, val due: List<Money>, val collected: List<Money>) {
    /** Collected over due + collected, in the currency with the most due; null when nothing is due or collected. */
    fun collectedPercent(): Double? {
        val code = (due + collected).maxByOrNull { it.amount }?.currencyCode ?: return null
        val got = collected.filter { it.currencyCode == code }.sumOf { it.amount }
        val goal = got + due.filter { it.currencyCode == code }.sumOf { it.amount }
        return if (goal > 0.0) got / goal * PERCENT else null
    }
}

private const val PERCENT = 100.0

internal fun todayFrom(sheet: IndividualCollectionSheet): Today {
    val clients = sheet.clients.orEmpty()
    val allLoans = clients.flatMap { it.loans.orEmpty() }
    fun money(rows: List<LoanCollectionSheet>, amount: (LoanCollectionSheet) -> Double) =
        rows.groupBy { it.currency?.code.orEmpty() }
            .map { (code, group) -> Money(group.sumOf(amount), code, group.first().currency?.displaySymbol.orEmpty()) }
            .filter { it.amount > 0.0 }
    return Today(
        clients = clients.count { c -> c.loans.orEmpty().any { it.amountDue > 0.0 } },
        due = money(allLoans.filter { it.amountDue > 0.0 }) { it.amountDue },
        collected = money(allLoans) { (it.principalPaid ?: 0.0) + (it.interestPaid ?: 0.0) + (it.feePaid ?: 0.0) },
    )
}

internal fun todayFrom(rows: List<DueTodayLoan>): Today {
    fun money(list: List<DueTodayLoan>, amount: (DueTodayLoan) -> Double) =
        list.groupBy { it.currencyCode }
            .map { (code, group) -> Money(group.sumOf(amount), code, group.first().currencySymbol) }
            .filter { it.amount > 0.0 }
    val dueRows = rows.filter { it.due > 0.0 }
    return Today(dueRows.mapNotNull { it.clientId }.toSet().size, money(dueRows) { it.due }, money(rows) { it.paid })
}

/**
 * PAR30 in the currency with the most outstanding: the whole outstanding principal of loans with an installment more
 * than 30 days late, over all outstanding principal. Null without a business date or with nothing outstanding.
 */
internal fun List<DashboardLoan>.par30(today: LocalDate?): Double? = portfolioBooks(today).firstOrNull()?.par30Percent

/** [this] content's data through [transform], keeping its fetch time and freshness; other states pass through. */
private fun <T, R> ScreenState<T>.mapData(transform: (T) -> R): ScreenState<R> = when (this) {
    is ScreenState.Content -> ScreenState.Content(transform(data), fetchedAt, freshnessSignal)
    else -> mapNonContent()
}

private fun List<DashboardLoan>.money(amount: (DashboardLoan) -> Double): List<Money> =
    groupBy { it.currencyCode }
        .map { (code, group) -> Money(group.sumOf(amount), code, group.first().currencySymbol) }
        .filter { it.amount > 0.0 }

/** Whether [this] may decide on others' work: approve loans, activate clients, or any maker-checker right. */
internal fun Access.canDecide(): Boolean =
    hasAnyCheckerRight() ||
        isAllowed(AppFeature.LOAN, UserAction.APPROVE) ||
        isAllowed(AppFeature.CLIENT, UserAction.ACTIVATE)

/** Whether [this] may create anything Create offers — Create is hidden otherwise (never disabled). */
internal fun Access.canCreateAnything(): Boolean =
    listOf(AppFeature.CLIENT, AppFeature.LOAN, AppFeature.SAVINGSACCOUNT, AppFeature.GROUP)
        .any { isAllowed(it, UserAction.CREATE) }

/** The search placeholder for what this user can do — Home's bar and the search field say the same. */
internal fun Access.searchHint(): SearchHint {
    val actions = HomeQuickAction.entries.filter { it.isAllowed(this) }
    return when {
        actions.any { !it.decides && it != HomeQuickAction.REPORTS } -> SearchHint.Records
        actions.any { it.decides } || hasAnyCheckerRight() -> SearchHint.Branch
        else -> SearchHint.Reading
    }
}

private fun HomeQuickAction.isAllowed(access: Access): Boolean = when (this) {
    HomeQuickAction.COLLECT -> access.canView(AppFeature.COLLECTIONSHEET)
    HomeQuickAction.REPAYMENT -> access.isAllowed(AppFeature.LOAN, UserAction.REPAYMENT)
    HomeQuickAction.DEPOSIT -> access.isAllowed(AppFeature.SAVINGSACCOUNT, UserAction.DEPOSIT)
    HomeQuickAction.NEW_CLIENT -> access.isAllowed(AppFeature.CLIENT, UserAction.CREATE)
    HomeQuickAction.LOAN_APPLICATION -> access.isAllowed(AppFeature.LOAN, UserAction.CREATE)
    HomeQuickAction.OPEN_SAVINGS -> access.isAllowed(AppFeature.SAVINGSACCOUNT, UserAction.CREATE)
    HomeQuickAction.ADD_NOTE -> access.isAllowed(AppFeature.CLIENTNOTE, UserAction.CREATE)
    HomeQuickAction.UPLOAD_DOCUMENT -> access.isAllowed(AppFeature.DOCUMENT, UserAction.CREATE)
    HomeQuickAction.APPROVE_LOANS -> access.isAllowed(AppFeature.LOAN, UserAction.APPROVE)
    HomeQuickAction.ACTIVATE_CLIENTS -> access.isAllowed(AppFeature.CLIENT, UserAction.ACTIVATE)
    HomeQuickAction.DISBURSE -> access.isAllowed(AppFeature.LOAN, UserAction.DISBURSE)
    HomeQuickAction.REPORTS -> access.canRunReports()
}

/** Fineract often stores names upper-case ("IRVING"); the greeting reads them as a name ("Irving"). */
internal fun String.toNameCase(): String = if (this == uppercase()) {
    lowercase().split(' ').joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }
} else {
    this
}

private val MONTHS = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

/** `2026-10-26` → `26 October 2026`, the `dd MMMM yyyy` form Fineract's collection sheet expects. */
internal fun fineractDate(iso: String): String {
    val (y, m, d) = iso.split('-').map { it.toInt() }
    return "${d.pad()} ${MONTHS[m - 1]} $y"
}

private fun Int.pad() = toString().padStart(2, '0')

private fun List<Int>.isAfter(other: List<Int>): Boolean =
    compareValuesBy(this, other, { it[0] }, { it[1] }, { it[2] }) > 0

/** Fineract `meetingTime` → `HH:mm`: an `[h, m]` array or an `"HH:mm[:ss]"` string; anything else is unknown. */
internal fun JsonElement?.toMeetingTime(): String? {
    val hm = when (this) {
        is JsonArray -> mapNotNull { it.jsonPrimitive.intOrNull }.takeIf { it.size >= 2 }?.let { it[0] to it[1] }
        is JsonPrimitive -> contentOrNull?.split(':')?.let { p ->
            val h = p.getOrNull(0)?.toIntOrNull()
            val m = p.getOrNull(1)?.toIntOrNull()
            if (h != null && m != null) h to m else null
        }
        else -> null
    }
    return hm?.takeIf { (h, m) -> h in 0..23 && m in 0..59 }?.let { (h, m) -> "${h.pad()}:${m.pad()}" }
}

/** A non-Content state re-typed (its data is never read). */
private fun <T, R> ScreenState<T>.mapNonContent(): ScreenState<R> = when (this) {
    is ScreenState.Content -> error("unreachable: Content is handled by the caller")
    ScreenState.Loading -> ScreenState.Loading
    ScreenState.Empty -> ScreenState.Empty
    is ScreenState.NoNetwork -> this
    is ScreenState.Error -> this
    ScreenState.Unauthenticated -> ScreenState.Unauthenticated
}

/**
 * Build a module from a dependency's VALUE. [inner] is rebuilt only when that value changes — a refresh re-emits
 * Content with a new fetch time, which must not tear down and re-create the module's streams. Until the dependency
 * is Content, its own state (loading / offline / error) is the module's state.
 */
@OptIn(ExperimentalCoroutinesApi::class)
private fun <T, R> Flow<ScreenState<T>>.then(inner: (T) -> Flow<ScreenState<R>>): Flow<ScreenState<R>> =
    distinctUntilChangedBy { state -> if (state is ScreenState.Content) state.data else state::class }
        .flatMapLatest { state ->
            if (state is ScreenState.Content) inner(state.data) else flowOf(state.mapNonContent())
        }
