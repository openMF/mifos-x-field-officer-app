/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.standinginstruction

import app.cash.turbine.test
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.ScreenStreamContext
import kpt.core.data.infra.InMemoryFetchedAtRepository
import kpt.core.data.infra.onlineNetworkMonitor
import kpt.core.data.infra.testMutationGateway
import kpt.core.data.standinginstruction.impl.StandingInstructionCommandRepositoryImpl
import kpt.core.data.standinginstruction.impl.StandingInstructionRepositoryImpl
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.database.cache.entity.ApiResponseCacheEntity
import kpt.core.model.objects.clients.Page
import kpt.core.model.standinginstruction.StandingInstruction
import kpt.core.model.standinginstruction.StandingInstructionAccountType.LOAN
import kpt.core.model.standinginstruction.StandingInstructionAccountType.SAVINGS
import kpt.core.model.standinginstruction.StandingInstructionUpdate
import kpt.core.network.mifos.standinginstruction.api.StandingInstructionApi
import kpt.core.network.mifos.standinginstruction.dto.ClientDto
import kpt.core.network.mifos.standinginstruction.dto.StandingInstructionAccountDto
import kpt.core.network.mifos.standinginstruction.dto.StandingInstructionDto
import kpt.core.network.mifos.standinginstruction.dto.UpdateStandingInstructionDto
import kpt.core.store.standinginstruction.StandingInstructionKey
import kpt.core.store.standinginstruction.cacheKey
import kpt.core.store.standinginstruction.provideStandingInstructionsStore
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.mobilenativefoundation.store.core5.ExperimentalStoreApi
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import org.mobilenativefoundation.store.store5.impl.extensions.get
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StandingInstructionRepositoryTest {
    private val loan = StandingInstructionKey(3L, 42L, LOAN)
    private val savings = StandingInstructionKey(3L, 42L, SAVINGS)
    private val client = StandingInstructionKey(3L)
    private val rows = MutableStateFlow<Map<String, ApiResponseCacheEntity>>(emptyMap())
    private val cache = object : ApiResponseCacheDao {
        override fun observe(cacheKey: String) = rows.map { it[cacheKey] }

        override fun observeByPrefix(prefix: String) =
            rows.map { entries -> entries.filterKeys { it.startsWith(prefix) }.values.toList() }

        override suspend fun upsert(row: ApiResponseCacheEntity) {
            rows.value += row.cacheKey to row
        }

        override suspend fun delete(cacheKey: String) {
            rows.value -= cacheKey
        }

        override suspend fun deleteByPrefix(prefix: String) {
            rows.value = rows.value.filterKeys { !it.startsWith(prefix) }
        }

        override suspend fun deleteAll() {
            rows.value = emptyMap()
        }
    }

    private var online = true
    private var items = listOf(StandingInstructionDto(id = 7, amount = 125.5))
    private var writes = 0
    private var rejection: Exception? = null
    private var update: UpdateStandingInstructionDto? = null
    private var fetches = 0
    private var requestedAccount: Pair<Long?, Int?>? = null
    private val api = object : StandingInstructionApi {
        override suspend fun getStandingInstructions(
            clientId: Long,
            clientName: String?,
            fromAccountId: Long?,
            fromAccountType: Int?,
            locale: String,
            dateFormat: String,
            limit: Int,
            offset: Int,
        ): Page<StandingInstructionDto> {
            fetches++
            check(online) { "Offline" }
            assertEquals(3L, clientId)
            assertNull(clientName)
            assertEquals(0, offset)
            assertEquals(14, limit)
            requestedAccount = fromAccountId to fromAccountType
            return Page(totalFilteredRecords = items.size, pageItems = items)
        }

        override suspend fun updateStandingInstruction(
            standingInstructionId: Long,
            payload: UpdateStandingInstructionDto,
            command: String,
        ) {
            writes++
            assertEquals(7L, standingInstructionId)
            assertEquals("update", command)
            rejection?.let { throw it }
            update = payload
            items = items.map { it.copy(amount = payload.amount?.toDouble(), validFrom = payload.validFrom) }
        }

        override suspend fun deleteStandingInstruction(standingInstructionId: Long, command: String) {
            writes++
            assertEquals(7L, standingInstructionId)
            assertEquals("delete", command)
            rejection?.let { throw it }
            items = emptyList()
        }
    }

    private val store = provideStandingInstructionsStore(api, cache)
    private val repository = StandingInstructionRepositoryImpl(store)

    // The repository's asScreenStream overload resolves this context from Koin.
    private fun repositoryTest(block: suspend TestScope.() -> Unit) = runTest {
        val monitor = onlineNetworkMonitor()
        startKoin {
            modules(module { single { ScreenStreamContext(monitor, InMemoryFetchedAtRepository()) } })
        }
        try {
            block()
        } finally {
            stopKoin()
            monitor.close()
        }
    }

    private fun TestScope.stream(key: StandingInstructionKey) =
        repository.instructionsStream(key.clientId, key.accountId, key.accountType, backgroundScope)

    private fun TestScope.content(key: StandingInstructionKey) =
        stream(key).state.filterIsInstance<ScreenState.Content<List<StandingInstruction>>>().map { it.data }

    @Test
    fun firstReadFetchesTheSelectedLoan() = repositoryTest {
        content(loan).test {
            assertEquals(7, awaitItem().single().id)
            assertEquals(42L to 1, requestedAccount)
            assertEquals(1, fetches)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun mapsBothSidesOfTheTransfer() = runTest {
        items = listOf(
            StandingInstructionDto(
                id = 7,
                amount = 125.5,
                validFrom = "01 June 2026",
                fromClient = ClientDto(id = 3, displayName = "Sender"),
                toClient = ClientDto(id = 4, displayName = "Recipient"),
                fromAccount = StandingInstructionAccountDto(id = 12, accountNo = "000012"),
                toAccount = StandingInstructionAccountDto(id = 42, accountNo = "000042", productName = "Loan"),
            ),
        )
        val result = store.fresh(loan).single()
        assertEquals(125.5, result.amount)
        assertEquals("01 June 2026", result.validFrom)
        assertEquals("Sender", result.fromClient?.displayName)
        assertEquals("Recipient", result.toClient?.displayName)
        assertEquals("000012", result.fromAccount?.accountNo)
        assertEquals("000042", result.toAccount?.accountNo)
        assertEquals("Loan", result.toAccount?.productName)
    }

    @Test
    fun cacheContainsTheMappedList() = runTest {
        val result = store.fresh(loan)
        val payload = rows.value.getValue(loan.cacheKey()).payload
        assertEquals(result, Json.decodeFromString<List<StandingInstruction>>(payload))
    }

    @Test
    fun newStoreReadsPersistedRowsOffline() = runTest {
        val result = store.fresh(loan)
        online = false
        // A new Store cannot satisfy this read from the first Store's memory.
        val reopened = provideStandingInstructionsStore(api, cache)
        assertEquals(result, reopened.get(loan))
        assertEquals(1, fetches)
    }

    @Test
    fun identicalLoanAndSavingsIdsKeepSeparateRows() = runTest {
        store.fresh(loan)
        items = listOf(StandingInstructionDto(id = 8))
        store.fresh(savings)
        assertEquals(42L to 2, requestedAccount)
        val reopened = provideStandingInstructionsStore(api, cache)
        assertEquals(7, reopened.get(loan).single().id)
        assertEquals(8, reopened.get(savings).single().id)
        assertEquals(2, fetches)
    }

    @Test
    fun clientReadOmitsBothAccountFilters() = repositoryTest {
        content(client).test {
            assertEquals(7, awaitItem().single().id)
            assertEquals(null to null, requestedAccount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refreshReplacesTheCachedAmount() = repositoryTest {
        val stream = stream(loan)
        stream.state.filterIsInstance<ScreenState.Content<List<StandingInstruction>>>().test {
            assertEquals(125.5, awaitItem().data.single().amount)
            items = listOf(StandingInstructionDto(id = 7, amount = 250.0))
            stream.refresh(forceFresh = true)
            while (awaitItem().data.single().amount != 250.0) {
                // Cached content may be emitted again while refreshing.
            }
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(250.0, provideStandingInstructionsStore(api, cache).get(loan).single().amount)
    }

    @Test
    fun emptyPageIsValidContent() = repositoryTest {
        items = emptyList()
        content(client).test {
            assertTrue(awaitItem().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refreshAfterLastDeletionEmitsAnEmptyList() = repositoryTest {
        val stream = stream(savings)
        stream.state.filterIsInstance<ScreenState.Content<List<StandingInstruction>>>().test {
            assertEquals(7, awaitItem().data.single().id)
            items = emptyList()
            stream.refresh(forceFresh = true)
            while (awaitItem().data.isNotEmpty()) {
                // Wait for the refreshed list to replace the last row.
            }
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals("[]", rows.value.getValue(savings.cacheKey()).payload)
    }

    @Test
    fun accountFiltersMustBeSuppliedTogether() {
        assertFailsWith<IllegalArgumentException> { StandingInstructionKey(3L, accountId = 42L) }
        assertFailsWith<IllegalArgumentException> { StandingInstructionKey(3L, accountType = LOAN) }
    }

    @OptIn(ExperimentalStoreApi::class)
    @Test
    fun clearingStoreRemovesAllCachedScopes() = runTest {
        store.fresh(loan)
        store.fresh(savings)
        assertEquals(2, rows.value.size)
        store.clear()
        assertTrue(rows.value.isEmpty())
    }

    private fun commands(isOnline: Boolean = true) =
        StandingInstructionCommandRepositoryImpl(api, testMutationGateway(isOnline), store)

    @Test
    fun updateRefreshesTheObservedLoanAndMapsThePayload() = repositoryTest {
        content(loan).test {
            assertEquals(125.5, awaitItem().single().amount)
            val payload = StandingInstructionUpdate("250", "2026-12-19", "en", "yyyy-MM-dd")
            assertIs<MutationResult.Applied<Unit>>(commands().updateStandingInstruction(3L, 42L, LOAN, 7L, payload))
            assertEquals(
                UpdateStandingInstructionDto(amount = "250", validFrom = "2026-12-19", locale = "en", dateFormat = "yyyy-MM-dd"),
                update,
            )
            assertEquals(250.0, awaitItem().single().amount)
            assertEquals(42L to LOAN.id, requestedAccount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deletingLastInstructionUpdatesObservedList() = repositoryTest {
        content(loan).test {
            assertEquals(7, awaitItem().single().id)
            assertIs<MutationResult.Applied<Unit>>(commands().deleteStandingInstruction(3L, 42L, LOAN, 7L))
            assertTrue(awaitItem().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun offlineCommandsNeverReachTheServer() = runTest {
        val offline = commands(false)
        val payload = StandingInstructionUpdate(amount = "250")
        assertIs<MutationResult.Blocked>(offline.updateStandingInstruction(3L, 42L, LOAN, 7L, payload))
        assertIs<MutationResult.Blocked>(offline.deleteStandingInstruction(3L, 42L, LOAN, 7L))
        assertEquals(0, writes)
        assertEquals(0, fetches)
    }

    @Test
    fun rejectedWriteDoesNotRefresh() = runTest {
        rejection = IllegalStateException("Rejected")
        assertIs<MutationResult.Failed>(commands().deleteStandingInstruction(3L, 42L, LOAN, 7L))
        assertEquals(1, writes)
        assertEquals(0, fetches)
    }

    @Test
    fun cancelledWritePropagatesCancellation() = runTest {
        rejection = CancellationException()
        assertFailsWith<CancellationException> { commands().deleteStandingInstruction(3L, 42L, LOAN, 7L) }
        assertEquals(0, fetches)
    }

    @Test
    fun failedRefreshKeepsSuccessAndRetryOnlyReads() = runTest {
        store.fresh(loan)
        online = false
        assertIs<MutationResult.Applied<Unit>>(commands().deleteStandingInstruction(3L, 42L, LOAN, 7L))
        assertEquals(2, fetches)
        online = true
        assertTrue(store.fresh(loan).isEmpty())
        assertEquals(1, writes)
    }
}
