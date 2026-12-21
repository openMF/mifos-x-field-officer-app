/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.client

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kpt.core.model.client.Client
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.objects.clients.Page
import kpt.core.model.objects.users.User
import kpt.core.store.session.SignedInStaff
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.StoreBuilder
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.StoreReadResponseOrigin
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The roster is the signed-in officer's own, online and offline, with no caller naming the officer. */
@OptIn(ExperimentalCoroutinesApi::class)
class ClientRosterStoreTest {

    private val mine = Client(id = 1, staffId = OFFICER_STAFF)
    private val theirs = Client(id = 2, staffId = OTHER_STAFF)
    private var server = listOf(mine, theirs)

    private val session = MutableStateFlow(User(userId = OFFICER))
    private val savedUsers = MutableStateFlow<Map<Long, DashboardUser>>(emptyMap())
    private val savedClients = MutableStateFlow<Map<Int, Client>>(emptyMap())
    private val asked = mutableListOf<Long?>()
    private var online = true

    /** The staff record the server links the officer to. */
    private var officerStaff = OFFICER_STAFF

    /** Holds back the server's answer for a staff id until completed. */
    private val answers = mutableMapOf<Long?, CompletableDeferred<Unit>>()

    private val users: Store<Long, DashboardUser> = StoreBuilder.from(
        fetcher = Fetcher.of { userId: Long ->
            check(online) { "offline" }
            DashboardUser(id = userId, staffId = officerStaff.toLong().takeIf { userId == OFFICER })
        },
        sourceOfTruth = SourceOfTruth.of(
            reader = { userId: Long -> savedUsers.map { it[userId] } },
            writer = { userId: Long, user: DashboardUser -> savedUsers.value += userId to user },
        ),
    ).build()

    private val store = clientRosterStore(
        staff = SignedInStaff({ session }, users),
        fetchPage = { staffId, offset, limit ->
            check(online) { "offline" }
            asked += staffId
            answers[staffId]?.await()
            val clients = server.filter { staffId == null || it.staffId.toLong() == staffId }
            Page(totalFilteredRecords = clients.size, pageItems = clients.drop(offset).take(limit))
        },
        saved = { staffId ->
            savedClients.map { rows -> rows.values.filter { staffId == null || it.staffId.toLong() == staffId } }
        },
        save = { clients -> savedClients.value += clients.associateBy { it.id } },
        deleteAll = { savedClients.value = emptyMap() },
    )

    private suspend fun firstSaved() = store.stream(StoreReadRequest.cached(Unit, refresh = false))
        .first { it is StoreReadResponse.Data || it is StoreReadResponse.Error }

    @Test
    fun anOfficerReadsOnlyTheirOwnClients() = runTest {
        assertEquals(listOf(mine), store.fresh(Unit))
        assertEquals(listOf<Long?>(OFFICER_STAFF.toLong()), asked)
    }

    @Test
    fun everyPageIsReadForTheOfficerOnly() = runTest {
        val many = (1..MORE_THAN_A_PAGE).map { Client(id = it, staffId = OFFICER_STAFF) }
        server = many + Client(id = MORE_THAN_A_PAGE + 1, staffId = OTHER_STAFF)

        assertEquals(many, store.fresh(Unit))
        assertTrue(asked.size > 1)
        assertTrue(asked.all { it == OFFICER_STAFF.toLong() })
    }

    @Test
    fun aUserWithNoStaffRecordReadsEveryClient() = runTest {
        session.value = User(userId = ADMIN)

        assertEquals(server, store.fresh(Unit))
        assertEquals(listOf<Long?>(null), asked)
    }

    @Test
    fun offlineTheSavedRosterIsStillTheOfficersOwn() = runTest {
        savedUsers.value = mapOf(OFFICER to staffed(OFFICER_STAFF))
        savedClients.value = server.associateBy { it.id }
        online = false

        val saved = assertIs<StoreReadResponse.Data<List<Client>>>(firstSaved())

        assertEquals(listOf(mine), saved.value)
    }

    @Test
    fun anUnknownOfficerIsNeverShownEveryonesClients() = runTest {
        savedClients.value = server.associateBy { it.id }
        online = false

        assertIs<StoreReadResponse.Error>(firstSaved())
        assertTrue(asked.isEmpty())
    }

    @Test
    fun theRosterFollowsAStaffRecordThatChanges() = runTest {
        savedUsers.value = mapOf(OFFICER to staffed(OFFICER_STAFF))
        savedClients.value = server.associateBy { it.id }
        val rosters = store.stream(StoreReadRequest.cached(Unit, refresh = false))
            .filterIsInstance<StoreReadResponse.Data<List<Client>>>()
            .map { it.value }

        rosters.first { it == listOf(mine) }
        savedUsers.value = mapOf(OFFICER to staffed(OTHER_STAFF))

        assertEquals(listOf(theirs), rosters.first { it != listOf(mine) })
    }

    @Test
    fun theFirstReadAfterAStaffChangeIsNotThePreviousRoster() = runTest {
        savedClients.value = server.associateBy { it.id }
        assertEquals(listOf(mine), store.fresh(Unit))

        officerStaff = OTHER_STAFF
        users.fresh(OFFICER)

        assertEquals(listOf(theirs), assertIs<StoreReadResponse.Data<List<Client>>>(firstSaved()).value)
    }

    @Test
    fun aStaffChangeWhileWatchingFetchesTheNewRoster() = runTest {
        assertEquals(listOf(mine), store.fresh(Unit))

        val rosters = watchedRosters()
        eventually { rosters.lastOrNull() == listOf(mine) }
        savedUsers.value = mapOf(OFFICER to staffed(OTHER_STAFF))

        eventually { rosters.last() == listOf(theirs) }
        assertEquals(listOf<Long?>(OFFICER_STAFF.toLong(), OTHER_STAFF.toLong()), asked)
    }

    @Test
    fun aRosterFetchedForAnotherStaffRecordIsFetchedAgain() = runTest {
        assertEquals(listOf(mine), store.fresh(Unit))
        officerStaff = OTHER_STAFF
        users.fresh(OFFICER)

        // The change came before the list opened, so this read never sees the earlier record.
        val rosters = watchedRosters()

        eventually { rosters.lastOrNull() == listOf(theirs) }
        assertEquals(listOf<Long?>(OFFICER_STAFF.toLong(), OTHER_STAFF.toLong()), asked)
    }

    @Test
    fun aStaffChangeDuringAFetchStillLoadsTheNewRoster() = runTest {
        val first = CompletableDeferred<Unit>().also { answers[OFFICER_STAFF.toLong()] = it }
        val rosters = watchedRosters()
        val refresh = async { store.fresh(Unit) }
        eventually { asked.isNotEmpty() }

        savedUsers.value = mapOf(OFFICER to staffed(OTHER_STAFF))
        eventually { asked.last() == OTHER_STAFF.toLong() }
        first.complete(Unit)

        assertEquals(listOf(theirs), refresh.await())
        eventually { rosters.lastOrNull() == listOf(theirs) }
    }

    @Test
    fun aStaffChangeOfflineKeepsTheSavedRows() = runTest {
        savedUsers.value = mapOf(OFFICER to staffed(OFFICER_STAFF))
        savedClients.value = server.associateBy { it.id }
        online = false

        val rosters = watchedRosters()
        eventually { rosters.lastOrNull() == listOf(mine) }
        savedUsers.value = mapOf(OFFICER to staffed(OTHER_STAFF))

        eventually { rosters.last() == listOf(theirs) }
        assertEquals(server, savedClients.value.values.toList())
    }

    @Test
    fun aStaffChangeIsDatedAsAFetch() = runTest {
        assertEquals(listOf(mine), store.fresh(Unit))
        val responses = watched()
        eventually { responses.any { it is StoreReadResponse.Data } }

        savedUsers.value = mapOf(OFFICER to staffed(OTHER_STAFF))

        // Only a result from the server moves the screen's "updated at" time.
        eventually {
            responses.any { it.origin is StoreReadResponseOrigin.Fetcher && it.dataOrNull() == listOf(theirs) }
        }
    }

    @Test
    fun aStaffChangeThatCannotBeFetchedReportsTheError() = runTest {
        assertEquals(listOf(mine), store.fresh(Unit))
        val responses = watched()
        eventually { responses.any { it is StoreReadResponse.Data } }
        online = false

        savedUsers.value = mapOf(OFFICER to staffed(OTHER_STAFF))

        eventually { responses.any { it is StoreReadResponse.Error } }
        assertEquals(listOf(mine), savedClients.value.values.toList())
    }

    @Test
    fun aStaffChangeAfterPullToRefreshShowsTheSavedRosterFirst() = runTest {
        savedClients.value = server.associateBy { it.id }
        val answer = CompletableDeferred<Unit>().also { answers[OTHER_STAFF.toLong()] = it }
        // What the list asks for after a pull to refresh.
        val rosters = watchedRosters(StoreReadRequest.fresh(Unit, fallBackToSourceOfTruth = true))
        eventually { rosters.lastOrNull() == listOf(mine) }

        savedUsers.value = mapOf(OFFICER to staffed(OTHER_STAFF))

        // The server has not answered yet, so this can only be the new officer's saved rows.
        eventually { rosters.last() == listOf(theirs) }
        answer.complete(Unit)
    }

    @Test
    fun aRosterRefreshPicksUpAStaffRecordChangedOnTheServer() = runTest {
        savedUsers.value = mapOf(OFFICER to staffed(OFFICER_STAFF))
        officerStaff = OTHER_STAFF

        val rosters = watchedRosters(StoreReadRequest.fresh(Unit, fallBackToSourceOfTruth = true))

        eventually { rosters.lastOrNull() == listOf(theirs) }
    }

    @Test
    fun aRosterRefreshPicksUpAStaffRecordGivenLater() = runTest {
        savedUsers.value = mapOf(OFFICER to DashboardUser(id = OFFICER, staffId = null))

        val rosters = watchedRosters(StoreReadRequest.fresh(Unit, fallBackToSourceOfTruth = true))

        eventually { rosters.lastOrNull() == listOf(mine) }
    }

    @Test
    fun aOneShotRefreshUsesAStaffRecordChangedOnTheServer() = runTest {
        savedUsers.value = mapOf(OFFICER to staffed(OFFICER_STAFF))
        officerStaff = OTHER_STAFF

        assertEquals(listOf(theirs), store.fresh(Unit))
        assertEquals(staffed(OTHER_STAFF), savedUsers.value[OFFICER])
    }

    @Test
    fun aOneShotRefreshOfflineStillFailsWithoutTouchingTheSavedStaffRecord() = runTest {
        savedUsers.value = mapOf(OFFICER to staffed(OFFICER_STAFF))
        online = false

        assertTrue(runCatching { store.fresh(Unit) }.isFailure)
        assertEquals(staffed(OFFICER_STAFF), savedUsers.value[OFFICER])
    }

    @Test
    fun aRosterRefreshOfflineKeepsTheSavedStaffRecord() = runTest {
        savedUsers.value = mapOf(OFFICER to staffed(OFFICER_STAFF))
        savedClients.value = server.associateBy { it.id }
        online = false

        val responses = watched(StoreReadRequest.cached(Unit, refresh = true))

        eventually { responses.any { it.dataOrNull() == listOf(mine) } }
        assertEquals(staffed(OFFICER_STAFF), savedUsers.value[OFFICER])
    }

    @Test
    fun aUserChangeThatKeepsTheStaffRecordFetchesNothing() = runTest {
        assertEquals(listOf(mine), store.fresh(Unit))

        val rosters = watchedRosters()
        eventually { rosters.lastOrNull() == listOf(mine) }
        savedUsers.value = mapOf(OFFICER to staffed(OFFICER_STAFF).copy(firstname = "Renamed"))
        runCurrent()

        assertEquals(listOf(mine), rosters.last())
        assertEquals(listOf<Long?>(OFFICER_STAFF.toLong()), asked)
    }

    private fun staffed(staffId: Int) = DashboardUser(id = OFFICER, staffId = staffId.toLong())

    /** Waits in real time: the store fetches on its own scope, outside the test's virtual clock. */
    private suspend fun eventually(condition: () -> Boolean) {
        while (!condition()) withContext(Dispatchers.Default) { delay(10) }
    }

    /** Everything a screen left open would be sent, in order. */
    private fun TestScope.watched(
        request: StoreReadRequest<Unit> = StoreReadRequest.cached(Unit, refresh = false),
    ): List<StoreReadResponse<List<Client>>> = mutableListOf<StoreReadResponse<List<Client>>>().also { seen ->
        store.stream(request).onEach { seen += it }.launchIn(backgroundScope)
    }

    /** Every roster a screen left open would show, in order. */
    private fun TestScope.watchedRosters(
        request: StoreReadRequest<Unit> = StoreReadRequest.cached(Unit, refresh = false),
    ): List<List<Client>> = mutableListOf<List<Client>>().also { seen ->
        store.stream(request)
            .filterIsInstance<StoreReadResponse.Data<List<Client>>>()
            .onEach { seen += it.value }
            .launchIn(backgroundScope)
    }

    private companion object {
        const val OFFICER = 10L
        const val ADMIN = 1L
        const val OFFICER_STAFF = 5
        const val OTHER_STAFF = 6
        const val MORE_THAN_A_PAGE = 450
    }
}
