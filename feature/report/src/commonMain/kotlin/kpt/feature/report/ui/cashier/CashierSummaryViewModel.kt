/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.report.ui.cashier

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.job
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kpt.core.base.store.error.ErrorCategory
import kpt.core.base.store.error.categorize
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.combineContent
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.session.SessionRepository
import kpt.core.data.teller.CashierRepository
import kpt.core.model.objects.users.User
import kpt.core.model.teller.CashierAssignment
import kpt.core.model.teller.CashierTransaction
import kpt.core.model.teller.CashierTransactionsWithSummary
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Cashier Transactions & Summary screen state machine (MIFOSAC-346).
 *
 * Resolves the signed-in officer's `staffId` (directly from the sign-in session, falling back to
 * `DashboardRepository.userStream` for sessions persisted prior to `User.staffId`), locates their
 * teller/cashier assignment via [CashierRepository], and streams their summary & transactions.
 */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
internal class CashierSummaryViewModel(
    sessionRepository: SessionRepository,
    private val dashboardRepository: DashboardRepository,
    private val cashierRepository: CashierRepository,
    private val todayProvider: () -> LocalDate = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    },
) : BaseViewModel<CashierSummaryUiState, CashierSummaryEvent, CashierSummaryAction>(
    initialState = CashierSummaryUiState.default(todayProvider()),
) {
    private val activeStreams = mutableListOf<ScreenDataStream<*>>()

    private fun <T> ScreenDataStream<T>.tracked(): ScreenDataStream<T> = also { activeStreams += it }

    private inline fun <T> scopedStreamFlow(
        crossinline create: (CoroutineScope) -> ScreenDataStream<T>,
    ): Flow<ScreenState<T>> = flow {
        val childJob = SupervisorJob(currentCoroutineContext().job)
        val childScope = CoroutineScope(currentCoroutineContext() + childJob)
        val stream = create(childScope).tracked()
        var latchedForbiddenError: Throwable? = null
        var forbiddenSyncedAt: Instant? = null
        try {
            emitAll(
                combine(
                    stream.state,
                    stream.freshness.onStart { emit(FreshnessSignal.initial()) },
                ) { state, freshness ->
                    val err = freshness.lastError
                    if (err != null && categorize(err) == ErrorCategory.ClientError(HTTP_FORBIDDEN)) {
                        latchedForbiddenError = err
                        forbiddenSyncedAt = freshness.lastSyncedAt
                    } else if (
                        latchedForbiddenError != null &&
                        isAuthorizedRefreshSuccess(freshness, forbiddenSyncedAt)
                    ) {
                        latchedForbiddenError = null
                        forbiddenSyncedAt = null
                    }
                    val activeForbidden = latchedForbiddenError
                    if (state is ScreenState.Content && activeForbidden != null) {
                        ScreenState.Error(error = activeForbidden, isNetworkError = false)
                    } else {
                        state
                    }
                },
            )
        } finally {
            activeStreams.remove(stream)
            childJob.cancel()
        }
    }

    private val sessionStream = sessionRepository.sessionStream(viewModelScope).tracked()

    private val staffIdFlow: Flow<ScreenState<Long?>> = sessionStream.state
        .distinctUntilChangedBy { s -> if (s is ScreenState.Content) s.data.userId to s.data.staffId else s::class }
        .flatMapLatest { sessionState ->
            when (sessionState) {
                is ScreenState.Content -> resolveStaffId(sessionState.data)
                else -> flowOf(sessionState.mapNonContent())
            }
        }

    private val rawDataFlow: Flow<ScreenState<RawCashierData>> = staffIdFlow
        .distinctUntilChangedBy { s -> if (s is ScreenState.Content) s.data else s::class }
        .flatMapLatest { staffState ->
            when (staffState) {
                is ScreenState.Content -> {
                    val staffId = staffState.data
                    if (staffId == null) {
                        flowOf(ScreenState.Content(RawCashierData.NotCashier))
                    } else {
                        loadAssignmentAndSummary(staffId)
                    }
                }
                else -> flowOf(staffState.mapNonContent())
            }
        }

    /** Combined screen state reflecting the officer's cashier status and active date range. */
    val screenState: StateFlow<ScreenState<CashierSummaryContent>> = rawDataFlow
        .combineContent(stateFlow) { raw, ui, _ ->
            when (raw) {
                RawCashierData.NotCashier -> CashierSummaryContent.NotCashier
                is RawCashierData.Loaded -> computePeriodSummary(
                    assignment = raw.assignment,
                    summary = raw.summary,
                    fromDate = ui.fromDate,
                    toDate = ui.toDate,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), ScreenState.Loading)

    private fun resolveStaffId(user: User): Flow<ScreenState<Long?>> = when {
        user.staffId != null -> flowOf(ScreenState.Content(user.staffId))
        user.userId == 0L -> flowOf(ScreenState.Content(null))
        else -> scopedStreamFlow { scope ->
            dashboardRepository.userStream(user.userId, scope)
        }.map { state ->
            when (state) {
                is ScreenState.Content -> ScreenState.Content(
                    data = state.data.staffId,
                    fetchedAt = state.fetchedAt,
                    freshnessSignal = state.freshnessSignal,
                )
                else -> state.mapNonContent()
            }
        }
    }

    private fun loadAssignmentAndSummary(staffId: Long): Flow<ScreenState<RawCashierData>> =
        scopedStreamFlow { scope ->
            cashierRepository.cashierAssignmentStream(staffId, scope)
        }.distinctUntilChangedBy { s -> if (s is ScreenState.Content) s.data.assignment else s::class }
            .flatMapLatest { assignmentState ->
                when (assignmentState) {
                    is ScreenState.Content -> {
                        val assignment = assignmentState.data.assignment
                        if (assignment == null) {
                            flowOf(ScreenState.Content(RawCashierData.NotCashier))
                        } else {
                            scopedStreamFlow { scope ->
                                cashierRepository.summaryAndTransactionsStream(
                                    tellerId = assignment.tellerId,
                                    cashierId = assignment.cashierId,
                                    currencyCode = null,
                                    scope = scope,
                                )
                            }.map { summaryState ->
                                when (summaryState) {
                                    is ScreenState.Content -> ScreenState.Content(
                                        data = RawCashierData.Loaded(assignment, summaryState.data),
                                        fetchedAt = summaryState.fetchedAt,
                                        freshnessSignal = summaryState.freshnessSignal,
                                    )
                                    else -> summaryState.mapNonContent()
                                }
                            }
                        }
                    }
                    else -> flowOf(assignmentState.mapNonContent())
                }
            }

    fun onRetry() {
        activeStreams.toList().forEach { it.retry() }
    }

    override fun handleAction(action: CashierSummaryAction) {
        when (action) {
            CashierSummaryAction.NavigateBack -> sendEvent(CashierSummaryEvent.NavigateBack)
            is CashierSummaryAction.PresetSelected -> applyPreset(action.preset)
            is CashierSummaryAction.OpenDatePicker -> updateState { copy(activeDatePicker = action.bound) }
            CashierSummaryAction.CloseDatePicker -> updateState { copy(activeDatePicker = null) }
            is CashierSummaryAction.DateSelected -> applyDateSelection(action.bound, action.date)
        }
    }

    private fun applyPreset(preset: CashierDatePreset) {
        val today = todayProvider()
        val (from, to) = when (preset) {
            CashierDatePreset.TODAY -> today to today
            CashierDatePreset.LAST_7_DAYS -> today.minus(WEEK_OFFSET_DAYS, DateTimeUnit.DAY) to today
            CashierDatePreset.LAST_30_DAYS -> today.minus(MONTH_OFFSET_DAYS, DateTimeUnit.DAY) to today
            CashierDatePreset.ALL -> null to null
            CashierDatePreset.CUSTOM -> state.fromDate to state.toDate
        }
        updateState { copy(preset = preset, fromDate = from, toDate = to, activeDatePicker = null) }
    }

    private fun applyDateSelection(bound: DateRangeBound, picked: LocalDate) {
        val current = state
        val (newFrom, newTo) = when (bound) {
            DateRangeBound.FROM -> {
                val to = current.toDate?.takeIf { it >= picked } ?: picked
                picked to to
            }
            DateRangeBound.TO -> {
                val from = current.fromDate?.takeIf { it <= picked } ?: picked
                from to picked
            }
        }
        updateState {
            copy(
                preset = CashierDatePreset.CUSTOM,
                fromDate = newFrom,
                toDate = newTo,
                activeDatePicker = null,
            )
        }
    }

    private companion object {
        const val STATE_TIMEOUT_MS = 5_000L
        const val WEEK_OFFSET_DAYS = 6
        const val MONTH_OFFSET_DAYS = 29
    }
}

private sealed interface RawCashierData {
    data object NotCashier : RawCashierData
    data class Loaded(
        val assignment: CashierAssignment,
        val summary: CashierTransactionsWithSummary,
    ) : RawCashierData
}

/** Quick date range presets shown above the From / To pickers. */
internal enum class CashierDatePreset {
    TODAY,
    LAST_7_DAYS,
    LAST_30_DAYS,
    ALL,
    CUSTOM,
}

/** Which end of the date range is currently being edited in the date picker dialog. */
internal enum class DateRangeBound {
    FROM,
    TO,
}

/** Local UI controls state for [CashierSummaryScreen]. */
internal data class CashierSummaryUiState(
    val preset: CashierDatePreset = CashierDatePreset.LAST_30_DAYS,
    val fromDate: LocalDate? = null,
    val toDate: LocalDate? = null,
    val activeDatePicker: DateRangeBound? = null,
) {
    companion object {
        private const val DEFAULT_RANGE_DAYS = 29

        fun default(today: LocalDate): CashierSummaryUiState = CashierSummaryUiState(
            preset = CashierDatePreset.LAST_30_DAYS,
            fromDate = today.minus(DEFAULT_RANGE_DAYS, DateTimeUnit.DAY),
            toDate = today,
        )
    }
}

/** Rendered domain state for the cashier summary screen. */
internal sealed interface CashierSummaryContent {
    /** Signed-in user has no staffId or is not assigned to any teller/cashier. */
    data object NotCashier : CashierSummaryContent

    /** Loaded cashier totals and transactions for the selected date range. */
    data class Ready(
        val tellerName: String?,
        val cashierName: String?,
        val officeName: String?,
        val currencyCode: String?,
        val moneyIn: Double,
        val moneyOut: Double,
        val netBalance: Double,
        val transactions: List<CashierTransaction>,
        val isPartial: Boolean = false,
        val areTotalsPartial: Boolean = false,
    ) : CashierSummaryContent
}

internal sealed interface CashierSummaryEvent {
    data object NavigateBack : CashierSummaryEvent
}

internal sealed interface CashierSummaryAction {
    data object NavigateBack : CashierSummaryAction
    data class PresetSelected(val preset: CashierDatePreset) : CashierSummaryAction
    data class OpenDatePicker(val bound: DateRangeBound) : CashierSummaryAction
    data object CloseDatePicker : CashierSummaryAction
    data class DateSelected(val bound: DateRangeBound, val date: LocalDate) : CashierSummaryAction
}

/**
 * Computes money in, money out, net balance, and filtered transactions for `[fromDate, toDate]`.
 *
 * When a date range is active, transactions are filtered inclusively by `txnDate` (falling back to
 * `createdDate`) and totals are summed from the transactions in range so changing the period
 * immediately reflects that period's cash flow. When no range is applied (`ALL`), server-reported
 * summary totals are preserved if the transaction list is empty.
 */
internal fun computePeriodSummary(
    assignment: CashierAssignment,
    summary: CashierTransactionsWithSummary,
    fromDate: LocalDate?,
    toDate: LocalDate?,
): CashierSummaryContent.Ready {
    val hasRange = fromDate != null || toDate != null
    val filtered = filterTransactionsByDateRange(summary.cashierTransactions, fromDate, toDate)
    val (moneyIn, moneyOut, netBalance) = computeCashTotals(summary, filtered, hasRange)
    val currency = resolveCurrencyCode(filtered, summary.cashierTransactions)

    return CashierSummaryContent.Ready(
        tellerName = summary.tellerName ?: assignment.tellerName,
        cashierName = summary.cashierName ?: assignment.cashierName,
        officeName = summary.officeName ?: assignment.officeName,
        currencyCode = currency,
        moneyIn = moneyIn,
        moneyOut = moneyOut,
        netBalance = netBalance,
        transactions = filtered,
        isPartial = summary.isTransactionHistoryPartial,
        areTotalsPartial = summary.isTransactionHistoryPartial && hasRange,
    )
}

private fun filterTransactionsByDateRange(
    transactions: List<CashierTransaction>,
    fromDate: LocalDate?,
    toDate: LocalDate?,
): List<CashierTransaction> = transactions
    .filter { txn -> isWithinDateRange(txn, fromDate, toDate) }
    .sortedByDescending { it.txnDate ?: it.createdDate.orEmpty() }

private fun isWithinDateRange(
    txn: CashierTransaction,
    fromDate: LocalDate?,
    toDate: LocalDate?,
): Boolean = if (fromDate == null && toDate == null) {
    true
} else {
    val parsed = parseIsoDate(txn.txnDate ?: txn.createdDate)
    parsed != null && (fromDate == null || parsed >= fromDate) && (toDate == null || parsed <= toDate)
}

private fun computeCashTotals(
    summary: CashierTransactionsWithSummary,
    filtered: List<CashierTransaction>,
    hasRange: Boolean,
): Triple<Double, Double, Double> {
    if (!hasRange) {
        val totalIn = summary.sumCashAllocation + summary.sumInwardCash
        val totalOut = summary.sumOutwardCash + summary.sumCashSettlement
        return Triple(totalIn, totalOut, summary.netCash)
    }
    var totalIn = 0.0
    var totalOut = 0.0
    for (txn in filtered) {
        when {
            txn.txnType?.isOutflow == true -> totalOut += txn.txnAmount
            txn.txnType?.isInflow == true -> totalIn += txn.txnAmount
            txn.txnAmount >= 0.0 -> totalIn += txn.txnAmount
            else -> totalOut += abs(txn.txnAmount)
        }
    }
    return Triple(totalIn, totalOut, totalIn - totalOut)
}

private fun resolveCurrencyCode(
    filtered: List<CashierTransaction>,
    all: List<CashierTransaction>,
): String? = filtered.firstNotNullOfOrNull { it.currencyCode?.takeIf(String::isNotBlank) }
    ?: all.firstNotNullOfOrNull { it.currencyCode?.takeIf(String::isNotBlank) }

internal fun parseIsoDate(raw: String?): LocalDate? =
    raw?.take(ISO_DATE_LENGTH)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/** Formats a monetary amount to two decimal places with grouping separators across all KMP targets. */
internal fun formatCashAmount(amount: Double, currencyCode: String? = null): String {
    val negative = amount < 0.0
    val cents = (abs(amount) * CENTS_FACTOR).roundToLong()
    val whole = cents / CENTS_DIVISOR
    val frac = (cents % CENTS_DIVISOR).toString().padStart(2, '0')
    val wholeGrouped = whole.toString().reversed().chunked(GROUP_SIZE).joinToString(",").reversed()
    val sign = if (negative && cents > 0L) "-" else ""
    val number = "$sign$wholeGrouped.$frac"
    return if (currencyCode.isNullOrBlank()) number else "$currencyCode $number"
}

private fun isAuthorizedRefreshSuccess(
    freshness: FreshnessSignal,
    forbiddenSyncedAt: Instant?,
): Boolean {
    val hasErrorOrInFlight = freshness.lastError != null || freshness.isRefreshing
    val syncedAt = freshness.lastSyncedAt
    return !hasErrorOrInFlight && syncedAt != null && syncedAt != forbiddenSyncedAt
}

private fun <T, R> ScreenState<T>.mapNonContent(): ScreenState<R> = when (this) {
    is ScreenState.Content -> error("unreachable: Content is handled by the caller")
    ScreenState.Loading -> ScreenState.Loading
    ScreenState.Empty -> ScreenState.Empty
    is ScreenState.NoNetwork -> this
    is ScreenState.Error -> this
    ScreenState.Unauthenticated -> ScreenState.Unauthenticated
}

private const val HTTP_FORBIDDEN = 403
private const val ISO_DATE_LENGTH = 10
private const val CENTS_FACTOR = 100.0
private const val CENTS_DIVISOR = 100L
private const val GROUP_SIZE = 3
