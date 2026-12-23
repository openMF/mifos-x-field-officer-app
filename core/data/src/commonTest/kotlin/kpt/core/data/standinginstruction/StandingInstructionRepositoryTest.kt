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
import kpt.core.model.shared.EnumOptionData
import kpt.core.model.standinginstruction.StandingInstruction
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
    private val savings = StandingInstructionKey(3L, 42L, SAVINGS)
    private val otherSavings = StandingInstructionKey(3L, 43L, SAVINGS)
    private val rows = MutableStateFlow<Map<String, ApiResponseCacheEntity>>(emptyMap())
    private val cache = object : ApiResponseCacheDao {
        override fun observe(cacheKey: String) = rows.map { it[cacheKey] }

        override fun observeByPrefix(prefix: String) =
            rows.map { entries -> entries.filterKeys { it.startsWith(prefix) }.values.toList() }

        override suspend fun save(cacheKey: String, payload: String, fetchedAtMs: Long) {
            rows.value += cacheKey to ApiResponseCacheEntity(cacheKey, payload, fetchedAtMs)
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
            items = items.map {
                if (it.id == standingInstructionId) {
                    it.copy(
                        amount = payload.amount?.toDouble(),
                        validFrom = payload.validFrom?.split('-')?.map(String::toInt) ?: it.validFrom,
                    )
                } else {
                    it
                }
            }
        }

        override suspend fun deleteStandingInstruction(standingInstructionId: Long, command: String) {
            writes++
            assertEquals(7L, standingInstructionId)
            assertEquals("delete", command)
            rejection?.let { throw it }
            items = items.filterNot { it.id == standingInstructionId }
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
    fun firstReadFetchesTheSelectedSavingsAccount() = repositoryTest {
        content(savings).test {
            assertEquals(7L, awaitItem().single().id)
            assertEquals(42L to 2, requestedAccount)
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
                validFrom = listOf(2026, 6, 1),
                fromClient = ClientDto(id = 3, displayName = "Sender"),
                toClient = ClientDto(id = 4, displayName = "Recipient"),
                fromAccount = StandingInstructionAccountDto(id = 42, accountNo = "000042"),
                toAccount = StandingInstructionAccountDto(id = 43, accountNo = "000043", productName = "Savings"),
            ),
        )
        val result = store.fresh(savings).single()
        assertEquals(125.5, result.amount)
        assertEquals(listOf(2026, 6, 1), result.validFrom)
        assertEquals("Sender", result.fromClient?.displayName)
        assertEquals("Recipient", result.toClient?.displayName)
        assertEquals("000042", result.fromAccount?.accountNo)
        assertEquals("000043", result.toAccount?.accountNo)
        assertEquals("Savings", result.toAccount?.productName)
    }

    @Test
    fun deletedInstructionsAreExcludedFromTheSavingsList() = runTest {
        items = listOf(
            StandingInstructionDto(id = 7, status = EnumOptionData(id = 3)),
            StandingInstructionDto(id = 8, status = EnumOptionData(code = "standingInstructionStatus.deleted")),
            StandingInstructionDto(id = 9, status = EnumOptionData(id = 1)),
            StandingInstructionDto(id = 10),
        )
        assertEquals(listOf(9L, 10L), store.fresh(savings).map { it.id })
    }

    @Test
    fun cacheContainsTheMappedList() = runTest {
        val result = store.fresh(savings)
        val payload = rows.value.getValue(savings.cacheKey()).payload
        assertEquals(result, Json.decodeFromString<List<StandingInstruction>>(payload))
    }

    @Test
    fun newStoreReadsPersistedRowsOffline() = runTest {
        val result = store.fresh(savings)
        online = false
        // A new Store cannot satisfy this read from the first Store's memory.
        val reopened = provideStandingInstructionsStore(api, cache)
        assertEquals(result, reopened.get(savings))
        assertEquals(1, fetches)
    }

    @Test
    fun differentSavingsAccountsKeepSeparateRows() = runTest {
        store.fresh(savings)
        items = listOf(StandingInstructionDto(id = 8))
        store.fresh(otherSavings)
        assertEquals(43L to 2, requestedAccount)
        val reopened = provideStandingInstructionsStore(api, cache)
        assertEquals(7L, reopened.get(savings).single().id)
        assertEquals(8L, reopened.get(otherSavings).single().id)
        assertEquals(2, fetches)
    }

    @Test
    fun refreshReplacesTheCachedAmount() = repositoryTest {
        val stream = stream(savings)
        stream.state.filterIsInstance<ScreenState.Content<List<StandingInstruction>>>().test {
            assertEquals(125.5, awaitItem().data.single().amount)
            items = listOf(StandingInstructionDto(id = 7, amount = 250.0))
            stream.refresh(forceFresh = true)
            while (awaitItem().data.single().amount != 250.0) {
                // Cached content may be emitted again while refreshing.
            }
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(250.0, provideStandingInstructionsStore(api, cache).get(savings).single().amount)
    }

    @Test
    fun emptyPageIsValidContent() = repositoryTest {
        items = emptyList()
        content(savings).test {
            assertTrue(awaitItem().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refreshAfterLastDeletionEmitsAnEmptyList() = repositoryTest {
        val stream = stream(savings)
        stream.state.filterIsInstance<ScreenState.Content<List<StandingInstruction>>>().test {
            assertEquals(7L, awaitItem().data.single().id)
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
        assertFailsWith<IllegalArgumentException> { StandingInstructionKey(3L, accountType = SAVINGS) }
    }

    @OptIn(ExperimentalStoreApi::class)
    @Test
    fun clearingStoreRemovesAllCachedScopes() = runTest {
        store.fresh(savings)
        store.fresh(otherSavings)
        assertEquals(2, rows.value.size)
        store.clear()
        assertTrue(rows.value.isEmpty())
    }

    private fun commands(isOnline: Boolean = true) =
        StandingInstructionCommandRepositoryImpl(api, testMutationGateway(isOnline), store)

    @Test
    fun updateRefreshesTheObservedSavingsAccountAndMapsThePayload() = repositoryTest {
        content(savings).test {
            assertEquals(125.5, awaitItem().single().amount)
            val payload = StandingInstructionUpdate("250", "2026-12-19", "en", "yyyy-MM-dd")
            val result = commands().updateStandingInstruction(3L, 42L, SAVINGS, 7L, payload)
            assertEquals(MutationResult.Applied(StandingInstructionRefresh.UPDATED, synced = true), result)
            assertEquals(
                UpdateStandingInstructionDto(
                    amount = "250",
                    validFrom = "2026-12-19",
                    locale = "en",
                    dateFormat = "yyyy-MM-dd",
                ),
                update,
            )
            val refreshed = awaitItem().single()
            assertEquals(250.0, refreshed.amount)
            assertEquals(listOf(2026, 12, 19), refreshed.validFrom)
            assertEquals(42L to SAVINGS.id, requestedAccount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deletingLastInstructionUpdatesObservedList() = repositoryTest {
        content(savings).test {
            assertEquals(7L, awaitItem().single().id)
            val result = commands().deleteStandingInstruction(3L, 42L, SAVINGS, 7L)
            assertEquals(MutationResult.Applied(StandingInstructionRefresh.UPDATED, synced = true), result)
            assertTrue(awaitItem().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun offlineCommandsNeverReachTheServer() = runTest {
        val offline = commands(false)
        val payload = StandingInstructionUpdate(amount = "250")
        assertIs<MutationResult.Blocked>(offline.updateStandingInstruction(3L, 42L, SAVINGS, 7L, payload))
        assertIs<MutationResult.Blocked>(offline.deleteStandingInstruction(3L, 42L, SAVINGS, 7L))
        assertEquals(0, writes)
        assertEquals(0, fetches)
    }

    @Test
    fun rejectedWriteDoesNotRefresh() = runTest {
        rejection = IllegalStateException("Rejected")
        assertIs<MutationResult.Failed>(commands().deleteStandingInstruction(3L, 42L, SAVINGS, 7L))
        assertEquals(1, writes)
        assertEquals(0, fetches)
    }

    @Test
    fun cancelledWritePropagatesCancellation() = runTest {
        rejection = CancellationException()
        assertFailsWith<CancellationException> { commands().deleteStandingInstruction(3L, 42L, SAVINGS, 7L) }
        assertEquals(0, fetches)
    }

    @Test
    fun failedRefreshKeepsSuccessAndRetryOnlyReads() = runTest {
        store.fresh(savings)
        online = false
        val result = commands().deleteStandingInstruction(3L, 42L, SAVINGS, 7L)
        assertEquals(MutationResult.Applied(StandingInstructionRefresh.STALE, synced = true), result)
        assertEquals(2, fetches)
        online = true
        assertTrue(store.fresh(savings).isEmpty())
        assertEquals(1, writes)
    }
}
