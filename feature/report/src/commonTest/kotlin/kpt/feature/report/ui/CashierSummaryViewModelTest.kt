/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.report.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kpt.core.base.store.freshness.FreshnessBand
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.screen.ExperimentalScreenDataStreamTestingApi
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.dataOrNull
import kpt.core.data.testing.ExperimentalDataTestingApi
import kpt.core.data.testing.FakeCashierRepository
import kpt.core.data.testing.FakeDashboardRepository
import kpt.core.data.testing.FakeSessionRepository
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.objects.users.User
import kpt.core.model.teller.CashierAssignment
import kpt.core.model.teller.CashierAssignmentResult
import kpt.core.model.teller.CashierTransaction
import kpt.core.model.teller.CashierTransactionsWithSummary
import kpt.core.model.teller.CashierTxnType
import kpt.feature.report.ui.cashier.CashierDatePreset
import kpt.feature.report.ui.cashier.CashierSummaryAction
import kpt.feature.report.ui.cashier.CashierSummaryContent
import kpt.feature.report.ui.cashier.CashierSummaryViewModel
import kpt.feature.report.ui.cashier.DateRangeBound
import kpt.feature.report.ui.cashier.formatCashAmount
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalDataTestingApi::class)
class CashierSummaryViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val fixedToday = LocalDate(2026, 12, 26)

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val assignment = CashierAssignment(
        tellerId = 1,
        tellerName = "Main Teller",
        cashierId = 10,
        cashierName = "Asha",
        officeName = "Head Office",
    )

    private val sampleSummary = CashierTransactionsWithSummary(
        sumCashAllocation = 1000.0,
        sumInwardCash = 500.0,
        sumOutwardCash = 300.0,
        sumCashSettlement = 100.0,
        netCash = 1100.0,
        tellerName = "Main Teller",
        cashierName = "Asha",
        officeName = "Head Office",
        cashierTransactions = listOf(
            CashierTransaction(
                id = 1,
                txnType = CashierTxnType(CashierTxnType.ALLOCATE_CASH_ID, "Allocate Cash"),
                txnAmount = 1000.0,
                txnDate = "2026-11-01",
                currencyCode = "USD",
            ),
            CashierTransaction(
                id = 2,
                txnType = CashierTxnType(CashierTxnType.INWARD_CASH_ID, "Cash In"),
                txnAmount = 500.0,
                txnDate = "2026-12-22",
                currencyCode = "USD",
            ),
            CashierTransaction(
                id = 3,
                txnType = CashierTxnType(CashierTxnType.OUTWARD_CASH_ID, "Cash Out"),
                txnAmount = 300.0,
                txnDate = "2026-12-26",
                currencyCode = "USD",
            ),
            CashierTransaction(
                id = 4,
                txnType = CashierTxnType(CashierTxnType.SETTLE_CASH_ID, "Settle Cash"),
                txnAmount = 100.0,
                txnDate = "2026-12-26",
                currencyCode = "USD",
            ),
        ),
    )

    private fun TestScope.createVm(
        user: User = User(userId = 5, username = "asha", isAuthenticated = true, staffId = 42),
        dashboardUser: DashboardUser = DashboardUser(id = 5, staffId = null),
        cashierRepository: FakeCashierRepository = FakeCashierRepository(
            assignment = ScreenState.Content(CashierAssignmentResult(assignment)),
            summary = ScreenState.Content(sampleSummary),
        ),
    ) = CashierSummaryViewModel(
        sessionRepository = FakeSessionRepository(user),
        dashboardRepository = FakeDashboardRepository(user = dashboardUser),
        cashierRepository = cashierRepository,
        todayProvider = { fixedToday },
    ).also { vm ->
        backgroundScope.launch { vm.screenState.collect {} }
        runCurrent()
    }

    @Test
    fun filtersTransactionsAndComputesTotalsForDefaultAndSelectedRanges() = runTest(dispatcher) {
        val vm = createVm()

        // Default preset is LAST_30_DAYS (2026-11-27 .. 2026-12-26): excludes 2026-11-01.
        val defaultReady = assertIs<CashierSummaryContent.Ready>(vm.screenState.value.dataOrNull)
        assertEquals(500.0, defaultReady.moneyIn)
        assertEquals(400.0, defaultReady.moneyOut)
        assertEquals(100.0, defaultReady.netBalance)
        assertEquals(3, defaultReady.transactions.size)

        // Switching to TODAY keeps only 2026-12-26 (Cash Out 300 + Settle Cash 100).
        vm.trySendAction(CashierSummaryAction.PresetSelected(CashierDatePreset.TODAY))
        runCurrent()
        val todayReady = assertIs<CashierSummaryContent.Ready>(vm.screenState.value.dataOrNull)
        assertEquals(0.0, todayReady.moneyIn)
        assertEquals(400.0, todayReady.moneyOut)
        assertEquals(-400.0, todayReady.netBalance)
        assertEquals(2, todayReady.transactions.size)

        // Switching to ALL includes all four transactions.
        vm.trySendAction(CashierSummaryAction.PresetSelected(CashierDatePreset.ALL))
        runCurrent()
        val allReady = assertIs<CashierSummaryContent.Ready>(vm.screenState.value.dataOrNull)
        assertEquals(1500.0, allReady.moneyIn)
        assertEquals(400.0, allReady.moneyOut)
        assertEquals(1100.0, allReady.netBalance)
        assertEquals(4, allReady.transactions.size)
    }

    @Test
    fun customDatePickerUpdatesBoundsAndFiltersRange() = runTest(dispatcher) {
        val vm = createVm()
        vm.trySendAction(CashierSummaryAction.DateSelected(DateRangeBound.FROM, LocalDate(2026, 12, 20)))
        vm.trySendAction(CashierSummaryAction.DateSelected(DateRangeBound.TO, LocalDate(2026, 12, 23)))
        runCurrent()

        val ready = assertIs<CashierSummaryContent.Ready>(vm.screenState.value.dataOrNull)
        assertEquals(CashierDatePreset.CUSTOM, vm.stateFlow.value.preset)
        assertEquals(1, ready.transactions.size)
        assertEquals(500.0, ready.moneyIn)
        assertEquals(0.0, ready.moneyOut)
        assertEquals(500.0, ready.netBalance)
    }

    @Test
    fun showsNotCashierWhenUserHasNoStaffId() = runTest(dispatcher) {
        val vm = createVm(
            user = User(userId = 5, username = "admin", isAuthenticated = true, staffId = null),
            dashboardUser = DashboardUser(id = 5, staffId = null),
        )
        assertEquals(CashierSummaryContent.NotCashier, vm.screenState.value.dataOrNull)
    }

    @Test
    fun showsNotCashierWhenStaffIsNotAssignedToAnyTeller() = runTest(dispatcher) {
        val vm = createVm(
            cashierRepository = FakeCashierRepository(
                assignment = ScreenState.Content(CashierAssignmentResult(assignment = null)),
            ),
        )
        assertEquals(CashierSummaryContent.NotCashier, vm.screenState.value.dataOrNull)
    }

    @Test
    fun fallsBackToDashboardUserStaffIdWhenSessionStaffIdIsNull() = runTest(dispatcher) {
        val vm = createVm(
            user = User(userId = 5, username = "asha", isAuthenticated = true, staffId = null),
            dashboardUser = DashboardUser(id = 5, staffId = 42),
        )
        val ready = assertIs<CashierSummaryContent.Ready>(vm.screenState.value.dataOrNull)
        assertEquals("Main Teller", ready.tellerName)
    }

    @Test
    fun formatsPositiveNegativeAndZeroCashAmounts() {
        assertEquals("USD 1,234.56", formatCashAmount(1234.56, "USD"))
        assertEquals("USD -400.00", formatCashAmount(-400.0, "USD"))
        assertEquals("0.00", formatCashAmount(0.0, null))
    }

    @Test
    fun cancelsSupersededStreamScopesWhenCollectionStopsAndResumes() = runTest(dispatcher) {
        val delegate = FakeCashierRepository(
            assignment = ScreenState.Content(CashierAssignmentResult(assignment)),
            summary = ScreenState.Content(sampleSummary),
        )
        val assignmentScopes = mutableListOf<CoroutineScope>()
        val summaryScopes = mutableListOf<CoroutineScope>()
        val trackingRepo = object : kpt.core.data.teller.CashierRepository by delegate {
            override fun cashierAssignmentStream(staffId: Long, scope: CoroutineScope) =
                delegate.cashierAssignmentStream(staffId, scope).also { assignmentScopes += scope }

            override fun summaryAndTransactionsStream(
                tellerId: Long,
                cashierId: Long,
                currencyCode: String?,
                scope: CoroutineScope,
            ) = delegate.summaryAndTransactionsStream(tellerId, cashierId, currencyCode, scope)
                .also { summaryScopes += scope }
        }
        val vm = CashierSummaryViewModel(
            sessionRepository = FakeSessionRepository(
                User(userId = 5, username = "asha", isAuthenticated = true, staffId = 42),
            ),
            dashboardRepository = FakeDashboardRepository(user = DashboardUser(id = 5, staffId = null)),
            cashierRepository = trackingRepo,
            todayProvider = { fixedToday },
        )

        val firstJob = backgroundScope.launch { vm.screenState.collect {} }
        runCurrent()
        assertEquals(1, assignmentScopes.size)
        assertEquals(1, summaryScopes.size)
        assertTrue(assignmentScopes[0].isActive)
        assertTrue(summaryScopes[0].isActive)

        firstJob.cancel()
        advanceTimeBy(5_001)
        runCurrent()
        assertFalse(assignmentScopes[0].isActive)
        assertFalse(summaryScopes[0].isActive)

        val secondJob = backgroundScope.launch { vm.screenState.collect {} }
        runCurrent()
        assertEquals(2, assignmentScopes.size)
        assertEquals(2, summaryScopes.size)
        assertTrue(assignmentScopes[1].isActive)
        assertTrue(summaryScopes[1].isActive)
        secondJob.cancel()
    }

    @Test
    fun allPresetUsesServerTotalsEvenWhenTransactionListIsPartial() = runTest(dispatcher) {
        val partialSummary = sampleSummary.copy(
            sumCashAllocation = 2000.0,
            sumInwardCash = 500.0,
            sumOutwardCash = 300.0,
            sumCashSettlement = 100.0,
            netCash = 2100.0,
            isTransactionHistoryPartial = true,
        )
        val vm = createVm(
            cashierRepository = FakeCashierRepository(
                assignment = ScreenState.Content(CashierAssignmentResult(assignment)),
                summary = ScreenState.Content(partialSummary),
            ),
        )
        vm.trySendAction(CashierSummaryAction.PresetSelected(CashierDatePreset.ALL))
        runCurrent()

        val ready = assertIs<CashierSummaryContent.Ready>(vm.screenState.value.dataOrNull)
        assertEquals(2500.0, ready.moneyIn)
        assertEquals(400.0, ready.moneyOut)
        assertEquals(2100.0, ready.netBalance)
        assertTrue(ready.isPartial)
        assertFalse(ready.areTotalsPartial)

        vm.trySendAction(CashierSummaryAction.PresetSelected(CashierDatePreset.TODAY))
        runCurrent()
        val rangedReady = assertIs<CashierSummaryContent.Ready>(vm.screenState.value.dataOrNull)
        assertTrue(rangedReady.areTotalsPartial)
    }

    @OptIn(ExperimentalScreenDataStreamTestingApi::class, ExperimentalTime::class)
    @Test
    fun stopsServingCachedSummaryWhenRefreshReturnsForbidden() = runTest(dispatcher) {
        val delegate = FakeCashierRepository(
            assignment = ScreenState.Content(CashierAssignmentResult(assignment)),
            summary = ScreenState.Content(sampleSummary),
        )
        val initialSync = Instant.fromEpochMilliseconds(1_000L)
        val freshnessFlow = MutableStateFlow(
            FreshnessSignal.initial().copy(lastSyncedAt = initialSync, band = FreshnessBand.Fresh),
        )
        val repoWithFreshness = object : kpt.core.data.teller.CashierRepository by delegate {
            override fun summaryAndTransactionsStream(
                tellerId: Long,
                cashierId: Long,
                currencyCode: String?,
                scope: CoroutineScope,
            ): ScreenDataStream<CashierTransactionsWithSummary> = ScreenDataStream(
                state = delegate.summaryState,
                freshness = freshnessFlow,
                refreshTrigger = MutableSharedFlow(extraBufferCapacity = 1),
            )
        }
        val vm = CashierSummaryViewModel(
            sessionRepository = FakeSessionRepository(
                User(userId = 5, username = "asha", isAuthenticated = true, staffId = 42),
            ),
            dashboardRepository = FakeDashboardRepository(user = DashboardUser(id = 5, staffId = null)),
            cashierRepository = repoWithFreshness,
            todayProvider = { fixedToday },
        )
        backgroundScope.launch { vm.screenState.collect {} }
        runCurrent()
        assertIs<CashierSummaryContent.Ready>(vm.screenState.value.dataOrNull)

        freshnessFlow.value = freshnessFlow.value.copy(
            band = FreshnessBand.VeryStale,
            lastError = RuntimeException("HTTP 403 Forbidden"),
        )
        runCurrent()
        assertIs<ScreenState.Error>(vm.screenState.value)

        // Retry (isRefreshing = true, lastError = null) or transport error must NOT expose old cached data.
        freshnessFlow.value = freshnessFlow.value.copy(isRefreshing = true, lastError = null)
        runCurrent()
        assertIs<ScreenState.Error>(vm.screenState.value)

        freshnessFlow.value = freshnessFlow.value.copy(
            isRefreshing = false,
            lastError = RuntimeException("Network timeout"),
        )
        runCurrent()
        assertIs<ScreenState.Error>(vm.screenState.value)

        // A new authorized fetch (advancing lastSyncedAt with no error) clears the refusal latch.
        freshnessFlow.value = FreshnessSignal.initial().copy(
            lastSyncedAt = Instant.fromEpochMilliseconds(2_000L),
            band = FreshnessBand.Fresh,
        )
        runCurrent()
        assertIs<CashierSummaryContent.Ready>(vm.screenState.value.dataOrNull)
    }
}
