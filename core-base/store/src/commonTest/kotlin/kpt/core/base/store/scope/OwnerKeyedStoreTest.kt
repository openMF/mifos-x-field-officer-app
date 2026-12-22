/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.store.scope

import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.StoreReadResponseOrigin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Security contract of [OwnerKeyedStore]: the signed-in owner, paired with the caller's own key, picks
 * the record — and an unresolved owner reads nothing. The per-id sibling of [OwnerScopedStore].
 */
class OwnerKeyedStoreTest {

    // ── fakes ──────────────────────────────────────────────────────────────────────────────────
    private class FakeOwnerKeyedStore(
        private val rows: Map<OwnerKey<Int>, String>,
    ) : Store<OwnerKey<Int>, String> {
        val streamedKeys = mutableListOf<OwnerKey<Int>>()
        val streamedRefresh = mutableListOf<Boolean>()
        var clearAllCount = 0
        val clearedKeys = mutableListOf<OwnerKey<Int>>()

        override fun stream(request: StoreReadRequest<OwnerKey<Int>>): Flow<StoreReadResponse<String>> {
            streamedKeys += request.key
            streamedRefresh += request.refresh
            val value = rows[request.key] ?: NONE
            return flowOf(StoreReadResponse.Data(value, StoreReadResponseOrigin.Fetcher()))
        }

        override suspend fun clear(key: OwnerKey<Int>) {
            clearedKeys += key
        }

        override suspend fun clear() {
            clearAllCount++
        }

        companion object {
            const val NONE = "<no rows>"
        }
    }

    private fun ownerEmitting(vararg responses: StoreReadResponse<OwnerScope>): CurrentOwner =
        CurrentOwner { flowOf(*responses) }

    private fun data(scope: OwnerScope): StoreReadResponse<OwnerScope> =
        StoreReadResponse.Data(scope, StoreReadResponseOrigin.Fetcher())

    private fun firstData(value: String) = { r: StoreReadResponse<String> ->
        assertTrue(r is StoreReadResponse.Data, "expected Data, was $r")
        assertEquals(value, r.value)
    }

    // ── tests ──────────────────────────────────────────────────────────────────────────────────

    @Test
    fun aResolvedOwnerReadsTheRecordForTheirOwnerPlusKey() = runTest {
        val inner = FakeOwnerKeyedStore(mapOf(OwnerKey(OwnerScope(5L), 42) to "office-5 loan-42"))
        val store = OwnerKeyedStore(ownerEmitting(data(OwnerScope(5L))), inner)

        store.stream(StoreReadRequest.cached(42, refresh = false)).test {
            firstData("office-5 loan-42")(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(OwnerKey(OwnerScope(5L), 42)), inner.streamedKeys)
    }

    @Test
    fun switchingOwnerReKeysWithTheNewOwnerKeepingTheCallersKey() = runTest {
        // Shared device: officer A signs out, officer B signs in — same loan id 42, different owner
        // partition, so B never sees A's cached loan-42.
        val inner = FakeOwnerKeyedStore(
            mapOf(
                OwnerKey(OwnerScope(5L), 42) to "office-5 loan-42",
                OwnerKey(OwnerScope(7L), 42) to "office-7 loan-42",
            ),
        )
        val scope = MutableStateFlow(data(OwnerScope(5L)))
        val store = OwnerKeyedStore(CurrentOwner { scope }, inner)

        store.stream(StoreReadRequest.cached(42, refresh = false)).test {
            firstData("office-5 loan-42")(awaitItem())
            scope.value = data(OwnerScope(7L))
            firstData("office-7 loan-42")(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(OwnerKey(OwnerScope(5L), 42), OwnerKey(OwnerScope(7L), 42)), inner.streamedKeys)
    }

    @Test
    fun anUnresolvedUserErrorsAndNeverReads() = runTest {
        val inner = FakeOwnerKeyedStore(mapOf(OwnerKey(OwnerScope(5L), 42) to "office-5 loan-42"))
        val boom = IllegalStateException("no session")
        val store = OwnerKeyedStore(
            ownerEmitting(StoreReadResponse.Error.Exception(boom, StoreReadResponseOrigin.Fetcher())),
            inner,
        )

        store.stream(StoreReadRequest.cached(42, refresh = false)).test {
            val item = awaitItem()
            assertTrue(item is StoreReadResponse.Error.Exception, "expected Error, was $item")
            assertEquals("no session", item.error.message)
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(inner.streamedKeys.isEmpty(), "must not read any owner's record when unresolved")
    }

    @Test
    fun aRefreshRequestPropagatesAsFreshToTheInnerStore() = runTest {
        val inner = FakeOwnerKeyedStore(mapOf(OwnerKey(OwnerScope(5L), 42) to "office-5 loan-42"))
        val store = OwnerKeyedStore(ownerEmitting(data(OwnerScope(5L))), inner)

        store.stream(StoreReadRequest.fresh(42, fallBackToSourceOfTruth = true)).test {
            firstData("office-5 loan-42")(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(true), inner.streamedRefresh)
    }

    @Test
    fun clearKeyTargetsTheCurrentOwnersRecord() = runTest {
        val inner = FakeOwnerKeyedStore(emptyMap())
        val store = OwnerKeyedStore(ownerEmitting(data(OwnerScope(5L))), inner)

        store.clear(42)

        assertEquals(listOf(OwnerKey(OwnerScope(5L), 42)), inner.clearedKeys)
    }

    @Test
    fun logoutClearsEveryOwnersRows() = runTest {
        val inner = FakeOwnerKeyedStore(emptyMap())
        val store = OwnerKeyedStore(ownerEmitting(data(OwnerScope(5L))), inner)

        store.clear()

        assertEquals(1, inner.clearAllCount)
    }
}
