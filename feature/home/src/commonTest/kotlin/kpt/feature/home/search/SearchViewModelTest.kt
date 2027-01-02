/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kpt.core.data.testing.ExperimentalDataTestingApi::class)

package kpt.feature.home.search

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.testing.FakeAccessControl
import kpt.core.data.testing.FakeRecentRecordsRepository
import kpt.core.data.testing.FakeRecentSearchesRepository
import kpt.core.data.testing.FakeSearchRepository
import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.GlobalSearchKey
import kpt.core.model.search.SearchHit
import kpt.core.model.search.SearchScope
import kpt.core.model.search.SearchStatus
import kpt.core.model.search.SearchType
import kpt.feature.home.dashboard.SearchHint
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val search = FakeSearchRepository()
    private val lakshmi = SearchHit(
        SearchType.CLIENT,
        12,
        "Lakshmi Devi",
        "000000012",
        "Rampur Centre",
        "CENTRAL",
        SearchStatus.ACTIVE,
        true,
    )
    private val bai = SearchHit(
        SearchType.CLIENT,
        47,
        "Lakshmi Bai",
        "000000047",
        "Head Office",
        null,
        SearchStatus.PENDING,
    )
    private val rampur = SearchHit(SearchType.CENTRE, 3, "Rampur Centre", "000000003")
    private val recents = FakeRecentSearchesRepository(mapOf("all" to listOf("Rampur", "Meena Kumari")))
    private val opened = FakeRecentRecordsRepository(listOf(RecentRecord(RecentKind.CLIENT, 12, "Lakshmi Devi")))
    private val everything =
        FakeAccessControl("READ_CLIENT", "READ_GROUP", "READ_CENTER", "READ_LOAN", "READ_SAVINGSACCOUNT")

    /** The latest resolved state per model — the results stream is exposed, so a collector stands in for the screen. */
    private val resolvedStates = mutableMapOf<SearchViewModel, StateFlow<SearchState>>()

    private fun TestScope.model(access: FakeAccessControl = everything, scope: SearchScope = SearchScope.Everything) =
        SearchViewModel(scope, search, recents, opened, access).also { vm ->
            // `results` is WhileSubscribed and exposed (vm-stream-idiom); collect it so the VM's pipeline runs,
            // resolving it with the freshness error exactly as SearchScreen does, and read the result as `now`.
            resolvedStates[vm] = combine(vm.stateFlow, vm.results.state, vm.results.freshness) { base, found, fresh ->
                Triple(base, found, fresh.lastError)
            }.scan(vm.stateFlow.value) { acc, (base, found, error) -> vm.foldResults(acc, base, found, error) }
                .stateIn(backgroundScope, SharingStarted.Eagerly, vm.stateFlow.value)
            runCurrent()
        }

    private val SearchViewModel.now get() = resolvedStates.getValue(this).value

    private fun TestScope.type(model: SearchViewModel, text: String) {
        model.trySendAction(SearchAction.QueryChanged(text))
        advanceTimeBy(SEARCH_DEBOUNCE_MS + 1)
        runCurrent()
    }

    private fun key(query: String, vararg types: SearchType) =
        GlobalSearchKey(query, types.toSet().ifEmpty { SearchType.entries.toSet() })

    @Test
    fun beforeTypingItShowsTheRecentsAndTheReadableTypes() = runTest(dispatcher) {
        val model = model()
        assertEquals(SearchView.Recents, model.now.view)
        assertEquals(listOf("Rampur", "Meena Kumari"), model.now.recentSearches)
        assertEquals(listOf("Lakshmi Devi"), model.now.recentlyOpened.map { it.title })
        assertEquals(SearchType.entries, model.now.types)
        assertTrue(model.now.showsChips)
        // Read-only permissions: the same placeholder Home's bar shows such a user.
        assertEquals(SearchHint.Reading, model.now.hint)
    }

    @Test
    fun onlyReadableTypesAreSearchedAndOneTypeShowsNoChips() = runTest(dispatcher) {
        val clientsOnly = model(FakeAccessControl("READ_CLIENT"))
        assertEquals(listOf(SearchType.CLIENT), clientsOnly.now.types)
        assertFalse(clientsOnly.now.showsChips)
        type(clientsOnly, "Laks")
        assertEquals(listOf(key("Laks", SearchType.CLIENT)), search.requested)
    }

    @Test
    fun aSectionsScopeSearchesItsOwnKindAndKeepsItsOwnRecents() = runTest(dispatcher) {
        recents.saved.value = recents.saved.value + ("client" to listOf("Lakshmi"))
        val clients = model(scope = SearchScope.of(SearchType.CLIENT))
        assertEquals(listOf(SearchType.CLIENT), clients.now.types)
        assertEquals(listOf("Lakshmi"), clients.now.recentSearches)
        type(clients, "Laks")
        assertEquals(key("Laks", SearchType.CLIENT), search.requested.single())
    }

    @Test
    fun oneCharacterSearchesNothingAndTwoSearchAfterAPause() = runTest(dispatcher) {
        val model = model()
        type(model, "L")
        assertEquals(SearchView.Recents, model.now.view)
        assertTrue(search.requested.isEmpty())

        model.trySendAction(SearchAction.QueryChanged("La"))
        advanceTimeBy(SEARCH_DEBOUNCE_MS - 50)
        runCurrent()
        assertTrue(search.requested.isEmpty(), "still typing")
        advanceTimeBy(100)
        runCurrent()
        assertEquals(listOf(key("La")), search.requested)
    }

    @Test
    fun theDevicesRowsShowAtOnceAndTheServersJoin() = runTest(dispatcher) {
        val model = model()
        type(model, "Laks")
        assertEquals(SearchView.Searching, model.now.view)

        search.device(key("Laks"), lakshmi)
        runCurrent()
        assertEquals(SearchView.Results, model.now.view)
        assertEquals(ServerState.Waiting, model.now.serverState)
        assertEquals(listOf(lakshmi), model.now.hits)

        search.resolve(key("Laks"), lakshmi, bai, rampur)
        runCurrent()
        assertEquals(ServerState.Done, model.now.serverState)
        assertEquals(listOf(SearchType.CLIENT, SearchType.CENTRE), model.now.groups.map { it.type })
        assertEquals(listOf("Lakshmi Devi", "Lakshmi Bai"), model.now.groups[0].hits.map { it.name })
    }

    @Test
    fun aChipSearchesThatTypeAloneAndSeeAllSelectsIt() = runTest(dispatcher) {
        val model = model()
        model.trySendAction(SearchAction.SelectChip(SearchType.CENTRE))
        type(model, "Rampur")
        assertEquals(key("Rampur", SearchType.CENTRE), search.requested.last())

        model.trySendAction(SearchAction.SeeAll(SearchType.CLIENT))
        runCurrent()
        assertEquals(SearchType.CLIENT, model.now.chip)
        assertEquals(key("Rampur", SearchType.CLIENT), search.requested.last())
    }

    @Test
    fun nothingAnywhereIsNoResultsButNotWhileTheServerIsStillAsked() = runTest(dispatcher) {
        val model = model()
        model.trySendAction(SearchAction.SelectChip(SearchType.LOAN))
        type(model, "Laksmy")
        search.device(key("Laksmy", SearchType.LOAN))
        runCurrent()
        assertEquals(SearchView.Searching, model.now.view)
        search.resolve(key("Laksmy", SearchType.LOAN))
        runCurrent()
        assertEquals(SearchView.NoResults, model.now.view)

        model.trySendAction(SearchAction.SearchAllTypes)
        runCurrent()
        assertNull(model.now.chip)
        assertEquals(key("Laksmy"), search.requested.last())
    }

    @Test
    fun offlineKeepsTheDevicesRowsAndSaysSo() = runTest(dispatcher) {
        val model = model()
        type(model, "Laks")
        search.device(key("Laks"), lakshmi)
        runCurrent()
        search.states.getValue(key("Laks")).value = ScreenState.NoNetwork()
        runCurrent()
        assertEquals(ServerState.Offline, model.now.serverState)
        assertEquals(listOf(lakshmi), model.now.hits)
    }

    @Test
    fun aServerErrorKeepsTheDevicesRowsAndRetryAsksAgain() = runTest(dispatcher) {
        val model = model()
        type(model, "Laks")
        search.fail(key("Laks"), IllegalStateException("HTTP 500"), lakshmi)
        runCurrent()
        assertEquals(ServerState.Failed, model.now.serverState)
        assertEquals(listOf(lakshmi), model.now.hits)

        model.trySendAction(SearchAction.Retry)
        runCurrent()
        assertEquals(1, search.retries)
    }

    @Test
    fun noSignalWithDeviceRowsShowsTheOfflineLine() = runTest(dispatcher) {
        // Device-found 2026-12-09: airplane mode showed the device's rows but no offline line — a fetch failure with
        // data on screen arrives on the freshness flow, not on the Content.
        val model = model()
        type(model, "Laks")
        search.fail(key("Laks"), UnknownHostException("Unable to resolve host \"sandbox.mifos.community\""), lakshmi)
        runCurrent()
        assertEquals(ServerState.Offline, model.now.serverState)
        assertEquals(listOf(lakshmi), model.now.hits)
    }

    @Test
    fun closingTheOverlayStartsTheNextSearchOnAll() = runTest(dispatcher) {
        val model = model()
        model.trySendAction(SearchAction.SelectChip(SearchType.CLIENT))
        type(model, "Laks")
        model.trySendAction(SearchAction.Clear)
        runCurrent()
        assertEquals(SearchType.CLIENT, model.now.chip, "the field's × keeps the chip")
        model.trySendAction(SearchAction.Close)
        runCurrent()
        assertNull(model.now.chip)
        assertEquals("", model.now.query)
    }

    @Test
    fun theSearchKeySearchesAtOnceAndIsRememberedInItsScope() = runTest(dispatcher) {
        val model = model()
        model.trySendAction(SearchAction.QueryChanged("Sitapur"))
        model.trySendAction(SearchAction.Submit)
        runCurrent()
        assertEquals(listOf(key("Sitapur")), search.requested)
        assertEquals(listOf("Sitapur", "Rampur", "Meena Kumari"), recents.saved.value["all"])
    }

    @Test
    fun openingAResultRemembersTheQueryAndOpensTheRecord() = runTest(dispatcher) {
        val model = model()
        val events = mutableListOf<SearchEvent>()
        val job = launch { model.eventFlow.collect { events += it } }
        type(model, "Laks")
        model.trySendAction(SearchAction.OpenHit(lakshmi))
        runCurrent()
        assertEquals(listOf<SearchEvent>(SearchEvent.Open(SearchType.CLIENT, 12)), events)
        assertEquals("Laks", recents.saved.value["all"]?.first())
        job.cancel()
    }

    @Test
    fun aRecentSearchRunsAgainAndCanBeRemovedOrCleared() = runTest(dispatcher) {
        val model = model()
        model.trySendAction(SearchAction.RunRecent("Rampur"))
        runCurrent()
        assertEquals("Rampur", model.now.query)
        assertEquals(listOf(key("Rampur")), search.requested)

        model.trySendAction(SearchAction.Clear)
        model.trySendAction(SearchAction.RemoveRecent("Meena Kumari"))
        runCurrent()
        assertEquals(listOf("Rampur"), model.now.recentSearches)
        model.trySendAction(SearchAction.ClearRecents)
        runCurrent()
        assertEquals(emptyList(), model.now.recentSearches)
    }

    @Test
    fun noRecentsAtAllShowsTheHintAndClearingTheQueryReturnsToIt() = runTest(dispatcher) {
        recents.saved.value = emptyMap()
        opened.recent.value = emptyList()
        val model = model()
        assertEquals(SearchView.NoRecents, model.now.view)

        type(model, "Laks")
        model.trySendAction(SearchAction.Clear)
        runCurrent()
        assertEquals("", model.now.query)
        assertEquals(SearchView.NoRecents, model.now.view)
    }
}

/** What airplane mode raises on Android; categorize() reads the class name. */
private class UnknownHostException(message: String) : Exception(message)
