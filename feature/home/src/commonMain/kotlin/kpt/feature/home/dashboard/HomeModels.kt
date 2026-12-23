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

import kpt.core.base.store.screen.ScreenState
import kpt.core.model.center.GeoPoint
import kpt.core.model.dashboard.PortfolioBook
import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord

/**
 * An amount in one currency — Home never adds amounts across currencies.
 *
 * @property amount the value, in the currency's major unit
 * @property currencyCode the ISO 4217 code (`USD`, `KES`)
 * @property currencySymbol the symbol Fineract reports for the currency
 */
data class Money(val amount: Double, val currencyCode: String, val currencySymbol: String)

/**
 * The greeting and the day line under it.
 *
 * @property firstName the user's first name, as Home writes it ("Irving", never "IRVING")
 * @property initials the avatar's initials
 * @property username the sign-in username, for the avatar menu
 * @property officeName the user's office, on the supervisor's day line and in the avatar menu
 * @property tenant the server tenant, in the avatar menu
 * @property businessDate Fineract's business date, `yyyy-MM-dd`; null until loaded
 * @property meetingsToday centre meetings on the business date; null when the user cannot read meetings
 * @property dueToday what is still to collect today, per currency; empty when nothing or unknown
 * @property pendingApprovals approvals waiting on a supervisor; null for other roles
 */
data class HomeGreeting(
    val firstName: String = "",
    val initials: String = "",
    val username: String = "",
    val officeName: String = "",
    val tenant: String = "",
    val businessDate: String? = null,
    val meetingsToday: Int? = null,
    val dueToday: List<Money> = emptyList(),
    val pendingApprovals: Int? = null,
)

/**
 * The next centre meeting (ui.yaml#next_stop_card), or the day with none.
 *
 * Fineract's collection sheet has no per-centre total, so [due] and [clients] are the DAY's (gap 1, 2026-12-09).
 */
sealed interface NextStop {
    /**
     * A meeting today.
     *
     * @property centerId the centre, for starting its collection
     * @property name the centre's name
     * @property time `HH:mm` when the calendar carries one
     * @property due what is still to collect today, per currency
     * @property clients clients with something due today; null when unknown
     * @property place the centre's saved meeting place (`centre_pinpoint_location`); null when none is saved — then
     *   no distance, map or Directions
     */
    data class Meeting(
        val centerId: Int,
        val name: String,
        val time: String?,
        val due: List<Money>,
        val clients: Int?,
        val place: GeoPoint? = null,
    ) : NextStop

    /**
     * No meeting today (state no_meetings).
     *
     * @property nextMeetingDate the next meeting day, `yyyy-MM-dd`; null when no centre meets again soon
     */
    data class NoMeetings(val nextMeetingDate: String?) : NextStop
}

/**
 * A count with the money behind it, one row of Needs attention.
 *
 * @property count loans (overdue) or clients (due today)
 * @property amounts per currency, never summed across
 */
data class CountAmount(val count: Int, val amounts: List<Money>)

/**
 * Needs attention. A null row = not permitted (absent); a zero row = permitted and nothing to do. Every row
 * zero is "All caught up". Documents missing has no source yet and is not shown (gap 3).
 *
 * @property overdue active loans in arrears and what is overdue on them
 * @property dueToday clients with an installment due today and what is still to collect
 */
/**
 * @property overdue overdue loans to follow up; null without READ_LOAN
 * @property dueToday clients with a repayment due today; null when unknown
 * @property missingKyc the officer's downloaded clients without an identifier; null without READ_DOCUMENT
 */
data class Attention(val overdue: CountAmount?, val dueToday: CountAmount?, val missingKyc: Int? = null) {
    /** Permitted, and nothing to follow up. */
    val allCaughtUp: Boolean
        get() = listOfNotNull(overdue, dueToday).all { it.count == 0 } && (missingKyc ?: 0) == 0
}

/** Something this user submitted that someone else must approve (Waiting for approval). */
sealed interface Submission {
    /** Days since it was submitted, up to the business date; null when the server gave no date. */
    val waitedDays: Int?

    /**
     * A loan application waiting for approval.
     *
     * @property loanId the loan, to open it
     * @property product the loan product's name
     * @property principal the amount applied for
     * @property client who the loan is for
     */
    data class Loan(
        val loanId: Long,
        val product: String,
        val principal: Money,
        val client: String,
        override val waitedDays: Int? = null,
    ) : Submission

    /**
     * A client waiting for activation.
     *
     * @property clientId the client, to open them
     * @property name the client's name
     */
    data class Client(val clientId: Long, val name: String, override val waitedDays: Int? = null) : Submission
}

/**
 * One approval waiting on the supervisor (Needs your approval) — a maker-checker entry.
 *
 * @property auditId the entry, approved by id
 * @property action what was done (`CREATE`, `APPROVE` …), as Fineract names it
 * @property entity what it was done to (`LOAN`, `CLIENT` …)
 * @property maker who did it
 * @property subject the loan, client or savings account it is about, when the queue names one
 * @property clientId the client it is about, to read whether they have an identifier
 * @property loanId the loan it is about, to read its product and amount
 */
data class Approval(
    val auditId: Int,
    val action: String,
    val entity: String,
    val maker: String,
    val subject: ApprovalSubject? = null,
    val clientId: Long? = null,
    val loanId: Long? = null,
)

/** What an [Approval] is about, as the supervisor frame names it on the row. */
sealed interface ApprovalSubject {
    /**
     * A loan: "Business loan ₹30,000", "Lakshmi Devi · By Asha".
     *
     * @property product the loan product; null until the submitted loan is read
     * @property principal the amount applied for; null until then
     * @property client who the loan is for
     */
    data class Loan(val product: String?, val principal: Money?, val client: String) : ApprovalSubject

    /**
     * A client: "New client · Meena Kumari", "KYC verified · By Asha".
     *
     * @property name the client's name
     * @property kycVerified true when the client has an identifier on file; null when unknown or not permitted
     */
    data class Client(val name: String, val kycVerified: Boolean? = null) : ApprovalSubject

    /**
     * A savings account: "Savings · Sunita Devi", "000000026 · By Vikram".
     *
     * @property client whose account it is
     * @property accountNo the account number
     */
    data class Savings(val client: String, val accountNo: String?) : ApprovalSubject
}

/**
 * Needs your approval: the first few and how many there are in all.
 *
 * @property top the first three, oldest first
 * @property total every approval waiting
 */
data class Approvals(val top: List<Approval>, val total: Int)

/**
 * Branch today. A null figure is one Home cannot work out from what the user may read; officers in the
 * field has no source yet and is not shown (gap 6).
 *
 * @property collectedPercent today's collected share of today's due + collected, 0–100
 * @property par30 portfolio at risk: overdue principal over outstanding principal, 0–100
 */
data class BranchToday(val collectedPercent: Double?, val par30: Double?)

/**
 * A loan book (ui.yaml#portfolio): its size and health per currency, never added across currencies.
 *
 * @property office true for the office's whole book — the user decides on others' work, or has no staff record of
 *   their own — false for the loans they look after themselves
 * @property books one per currency, largest outstanding first; empty when nothing is active
 * @property fromDevice true when worked out from the loans already on the device, because the user may not run the
 *   Active Loans - Summary report
 */
data class Portfolio(val office: Boolean, val books: List<PortfolioBook>, val fromDevice: Boolean) {
    /** Active loans across currencies — a count, so it adds up. */
    val activeLoans: Int get() = books.sumOf { it.activeLoans }

    /** Clients across currencies; one with loans in two currencies counts in each. */
    val clients: Int get() = books.sumOf { it.clients }
}

/**
 * A report the user can run. Fineract has no pins, so Home lists the first three runnable reports; reports run on
 * the server only, so offline each says it needs the network.
 *
 * @property name the report's name — also what runs it
 */
data class HomeReport(val name: String)

/** Which hint the search bar shows — from what the user can do, never from a role name. */
enum class SearchHint {
    /** Someone with field work: "Search clients, groups, loans". */
    Records,

    /** Someone who only decides on others' work: "Search branch, officers, loans". */
    Branch,

    /** Someone who only reads: "Search clients, reports". */
    Reading,
}

/** The sync icon's state (ui.yaml#search_bar.sync_icon). */
enum class SyncIcon {
    /** Everything sent: cloud-done. */
    Synced,

    /** Changes on this device waiting to go: cloud + count badge. */
    Waiting,

    /** No connection: amber cloud-off. */
    Offline,

    /** Some changes failed to send: cloud + red dot. */
    Failed,

    /** A change is being sent right now: cloud-upload (D6). */
    Sending,

    /** A download for offline is running: cloud-download (D6). */
    Downloading,
}

/**
 * What the device holds that the server does not have yet.
 *
 * @property waiting changes waiting to sync, including the ones being sent
 * @property sending changes being sent right now
 * @property failed changes that failed to sync
 * @property online whether the device has a connection
 * @property firstSync a running download's progress (the first sign-in download, state first_sync, or a later one);
 *   null when no download runs
 */
data class SyncStatus(
    val waiting: Int = 0,
    val sending: Int = 0,
    val failed: Int = 0,
    val online: Boolean = true,
    val firstSync: Progress? = null,
) {
    /** What the search bar's sync icon shows (D6): failed › offline › downloading › sending › waiting › synced. */
    val icon: SyncIcon
        get() = when {
            failed > 0 -> SyncIcon.Failed
            !online -> SyncIcon.Offline
            firstSync != null -> SyncIcon.Downloading
            sending > 0 -> SyncIcon.Sending
            waiting > 0 -> SyncIcon.Waiting
            else -> SyncIcon.Synced
        }
}

/**
 * A download's progress.
 *
 * @property done records downloaded
 * @property total records to download
 */
data class Progress(val done: Int, val total: Int)

/** Every quick action, in Your actions order — each shown only with its catalogue permission (no role). */
enum class HomeQuickAction {
    /** Today's collection sheet. */
    COLLECT,

    /** A loan repayment — asks which client first. */
    REPAYMENT,

    /** A savings deposit — asks which client first. */
    DEPOSIT,

    /** A new client. */
    NEW_CLIENT,

    /** A loan application — asks which client first. */
    LOAN_APPLICATION,

    /** A savings account — asks which client first. */
    OPEN_SAVINGS,

    /** A note — asks which record first. */
    ADD_NOTE,

    /** A document — asks which record first. */
    UPLOAD_DOCUMENT,

    /** Loans waiting for approval. */
    APPROVE_LOANS,

    /** Clients waiting for activation. */
    ACTIVATE_CLIENTS,

    /** Loans approved and waiting to be disbursed. */
    DISBURSE,

    /** The report list. */
    REPORTS,
    ;

    /** An action on others' work (approve, activate, disburse) rather than the user's own field work. */
    val decides: Boolean get() = this == APPROVE_LOANS || this == ACTIVATE_CLIENTS || this == DISBURSE
}

/**
 * Everything Home renders. Each remote module owns its [ScreenState], so one slow or failing source never
 * blanks the rest; a module whose permission is absent is null and never drawn (IA rules 1 and 4). There is no role:
 * what a user holds decides every module and action — someone with both collection and checker rights sees both.
 *
 * @property ready false until the session is read
 * @property greeting the greeting and day line
 * @property nextStop the field officer's next meeting
 * @property attention the field officer's follow-ups
 * @property submissions what the field officer submitted that waits on someone else
 * @property approvals what waits on the supervisor
 * @property branch the supervisor's branch figures
 * @property reports up to three reports to run
 * @property recent recently opened clients (local, newest first)
 * @property actions the permitted quick actions (Your actions shows the first 8; More opens the rest)
 * @property allActions every permitted action, for the All actions sheet
 * @property canCreate whether the user may create anything — Create is hidden otherwise
 * @property sync the sync icon, first-sync row and sync-failed alert
 * @property avatarMenuOpen whether the avatar menu is open over Home
 * @property allActionsOpen whether the All actions sheet is open
 * @property confirming the approval waiting for the supervisor's confirmation
 */
data class HomeState(
    val ready: Boolean = false,
    val greeting: HomeGreeting = HomeGreeting(),
    val nextStop: ScreenState<NextStop>? = null,
    val attention: ScreenState<Attention>? = null,
    val submissions: ScreenState<List<Submission>>? = null,
    val approvals: ScreenState<Approvals>? = null,
    val branch: ScreenState<BranchToday>? = null,
    /** The loan book — the user's own, or the office's; null without the report or READ_LOAN. */
    val portfolio: ScreenState<Portfolio>? = null,
    val reports: ScreenState<List<HomeReport>>? = null,
    val recent: List<RecentRecord> = emptyList(),
    val actions: List<HomeQuickAction> = emptyList(),
    val allActions: List<AllAction> = emptyList(),
    val canCreate: Boolean = false,
    /** The user can read at least one kind of record, so the bar opens Search (D5: else no search at all). */
    val searchable: Boolean = true,
    val sync: SyncStatus = SyncStatus(),
    val avatarMenuOpen: Boolean = false,
    val allActionsOpen: Boolean = false,
    val confirming: Approval? = null,
) {
    private val modules: List<ScreenState<*>>
        get() = listOfNotNull(nextStop, attention, submissions, approvals, branch, portfolio, reports)

    /** First open with nothing cached: Home-shaped shimmer (NFR-PROG-02). */
    val isLoading: Boolean get() = !ready || modules.isNotEmpty() && modules.all { it is ScreenState.Loading }

    /** The search hint for what this user can do. */
    val searchHint: SearchHint
        get() = when {
            actions.any { !it.decides && it != HomeQuickAction.REPORTS } -> SearchHint.Records
            actions.any { it.decides } || approvals != null -> SearchHint.Branch
            else -> SearchHint.Reading
        }

    /** Nothing to act on — only reading: recent clients show as a Find a client list. */
    val readOnly: Boolean get() = actions.all { it == HomeQuickAction.REPORTS }

    /** Every remote module failed and none had anything to show: one combined error with Retry. */
    val isError: Boolean
        get() = modules.isNotEmpty() && modules.all { it is ScreenState.Error || it is ScreenState.NoNetwork }
}

/** What the user asked Home to do. */
sealed interface HomeAction {
    /** Pull-to-refresh, or the combined error's Retry: reload every module. */
    data object Refresh : HomeAction

    /** The sync-failed alert's Retry. */
    data object RetrySync : HomeAction

    /**
     * Open or close the avatar menu.
     *
     * @property open whether it is open
     */
    data class AvatarMenu(val open: Boolean) : HomeAction

    /**
     * Open or close All actions (More, Create).
     *
     * @property open whether it is open
     */
    data class AllActions(val open: Boolean) : HomeAction

    /**
     * Approve, asking first (supervisor).
     *
     * @property approval the entry to confirm
     */
    data class Approve(val approval: Approval) : HomeAction

    /** The confirmation's Approve. */
    data object ConfirmApprove : HomeAction

    /** The confirmation's Cancel. */
    data object CancelApprove : HomeAction
}

/** Where a tap leaves Home; the nav graph owns the destinations. */
sealed interface HomeNavigation {
    /**
     * Global search (the search bar; actions that need a client first pick one there).
     *
     * @property preselect the record kind to pre-filter the chip to when an action opens it (e.g. Add
     *   note → CLIENT, Repayment → LOAN), so the officer searches the right kind straight away; null
     *   for the search bar itself, which opens on all kinds.
     */
    data class Search(val preselect: kpt.core.model.search.SearchType? = null) : HomeNavigation

    /**
     * A record found by global search.
     *
     * @property type its kind
     * @property id its server id
     */
    data class SearchResult(val type: kpt.core.model.search.SearchType, val id: Long) : HomeNavigation

    /** Download for offline (the first-sync row, the avatar menu). */
    data object OfflineSync : HomeNavigation

    /** The Sync & offline sheet (the sync icon, D6). */
    data object SyncSheet : HomeNavigation

    /** Today's collection sheet. */
    data object CollectionSheet : HomeNavigation

    /** A new client. */
    data object NewClient : HomeNavigation

    /** The maker-checker inbox. */
    data object CheckerInbox : HomeNavigation

    /**
     * The loans in one Fineract status (`300` active for Overdue follow-ups and Repayments due today).
     *
     * @property status the Fineract loan status code
     */
    data class LoanQueue(val status: Int) : HomeNavigation

    /** Clients created and not yet activated. */
    data object PendingClients : HomeNavigation

    /** The officer's downloaded clients with no identifier (Documents missing). */
    data object MissingKyc : HomeNavigation

    /**
     * One report.
     *
     * @property name the report to run
     */
    data class Report(val name: String) : HomeNavigation

    /** The report list. */
    data object Reports : HomeNavigation

    /**
     * A record.
     *
     * @property kind what sort of record it is
     * @property id the record's server id
     */
    data class Record(val kind: RecentKind, val id: Long) : HomeNavigation

    /** The signed-in user's profile. */
    data object Profile : HomeNavigation

    /** Settings. */
    data object Settings : HomeNavigation

    /** Path tracking. */
    data object PathTracking : HomeNavigation

    /** Sign out (the existing keep-or-clear dialog). */
    data object SignOut : HomeNavigation
}
