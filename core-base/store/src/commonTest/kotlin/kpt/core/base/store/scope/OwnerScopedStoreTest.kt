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
 * Security contract of [OwnerScopedStore]: the signed-in owner, and ONLY the signed-in owner, picks
 * the rows — and an unresolved owner is shown nothing, never everyone.
 */
class OwnerScopedStoreTest {

    // ── fakes ──────────────────────────────────────────────────────────────────────────────────
    private class FakeOwnerStore(
        private val rowsByOwner: Map<Long?, String>,
    ) : Store<OwnerScope, String> {
        val streamedKeys = mutableListOf<OwnerScope>()
        val streamedRefresh = mutableListOf<Boolean>()
        var clearAllCount = 0
        val clearedKeys = mutableListOf<OwnerScope>()

        override fun stream(request: StoreReadRequest<OwnerScope>): Flow<StoreReadResponse<String>> {
            streamedKeys += request.key
            streamedRefresh += request.refresh
            val value = rowsByOwner[request.key.ownerId] ?: NONE
            return flowOf(StoreReadResponse.Data(value, StoreReadResponseOrigin.Fetcher()))
        }

        override suspend fun clear(key: OwnerScope) {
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
    fun aResolvedOfficerReadsOnlyTheirOwnRows() = runTest {
        val inner = FakeOwnerStore(mapOf(5L to "officer-5 clients"))
        val store = OwnerScopedStore(ownerEmitting(data(OwnerScope(5L))), inner)

        store.stream(StoreReadRequest.cached(Unit, refresh = false)).test {
            firstData("officer-5 clients")(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(OwnerScope(5L)), inner.streamedKeys)
    }

    @Test
    fun anUnscopedPrincipalReadsEveryone() = runTest {
        // OwnerScope(null) is the ONLY path to the whole set, and it only comes from a genuine
        // unscoped principal — the inner store maps null → all rows.
        val inner = FakeOwnerStore(mapOf(null to "every client"))
        val store = OwnerScopedStore(ownerEmitting(data(OwnerScope(null))), inner)

        store.stream(StoreReadRequest.cached(Unit, refresh = false)).test {
            firstData("every client")(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(OwnerScope(null), inner.streamedKeys.single())
    }

    @Test
    fun anUnresolvedUserErrorsAndIsNeverShownEveryone() = runTest {
        // The fail-closed property: a scope-resolution Error must surface as an Error and must NEVER
        // delegate to the inner store — so an unresolved officer reads NO ONE's rows, not everyone's.
        val inner = FakeOwnerStore(mapOf(null to "every client", 5L to "officer-5"))
        val boom = IllegalStateException("no session")
        val store = OwnerScopedStore(
            ownerEmitting(StoreReadResponse.Error.Exception(boom, StoreReadResponseOrigin.Fetcher())),
            inner,
        )

        store.stream(StoreReadRequest.cached(Unit, refresh = false)).test {
            val item = awaitItem()
            assertTrue(item is StoreReadResponse.Error.Exception, "expected Error, was $item")
            assertEquals("no session", item.error.message)
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(inner.streamedKeys.isEmpty(), "must not read any owner's rows when unresolved")
    }

    @Test
    fun switchingOwnerReStreamsWithTheNewOwnerOnly() = runTest {
        // Shared device: officer A signs out, officer B signs in — the stream re-keys to B, and the
        // inner store's per-owner partition means B never sees A's cached rows.
        val inner = FakeOwnerStore(mapOf(5L to "officer-5", 7L to "officer-7"))
        val scope = MutableStateFlow(data(OwnerScope(5L)))
        val store = OwnerScopedStore(CurrentOwner { scope }, inner)

        store.stream(StoreReadRequest.cached(Unit, refresh = false)).test {
            firstData("officer-5")(awaitItem())
            scope.value = data(OwnerScope(7L))
            firstData("officer-7")(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(OwnerScope(5L), OwnerScope(7L)), inner.streamedKeys)
    }

    @Test
    fun aRefreshRequestPropagatesAsFreshToTheInnerStore() = runTest {
        val inner = FakeOwnerStore(mapOf(5L to "officer-5"))
        val store = OwnerScopedStore(ownerEmitting(data(OwnerScope(5L))), inner)

        store.stream(StoreReadRequest.fresh(Unit, fallBackToSourceOfTruth = true)).test {
            firstData("officer-5")(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(true), inner.streamedRefresh)
    }

    @Test
    fun logoutClearsEveryOwnersRows() = runTest {
        val inner = FakeOwnerStore(emptyMap())
        val store = OwnerScopedStore(ownerEmitting(data(OwnerScope(5L))), inner)

        store.clear()

        assertEquals(1, inner.clearAllCount)
    }
}
