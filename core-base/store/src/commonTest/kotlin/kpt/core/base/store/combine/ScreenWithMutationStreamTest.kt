/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.store.combine

import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kpt.core.base.store.combine.internal.ScreenWithMutationStreamImpl
import kpt.core.base.store.infra.StoreFactory
import kpt.core.base.store.screen.ExperimentalScreenDataStreamTestingApi
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.screenDataStreamForTesting
import kpt.core.base.store.submit.SubmitState
import kpt.core.base.store.submit.submitHandler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Tests for the [ScreenWithMutationStream] seam — focuses on the combine semantics,
 * not on the underlying [SubmitHandler] (covered exhaustively in
 * `SubmitHandlerTest`) or read pipeline (covered in
 * `ScreenDataStreamIntegrationTest`).
 *
 * Uses [ScreenWithMutationStreamImpl] directly with caller-controlled read
 * + outbox flows so the fan-in can be observed in isolation.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, ExperimentalScreenDataStreamTestingApi::class)
class ScreenWithMutationStreamTest {

    /**
     * The read-stream overload: a repository-built [kpt.core.base.store.screen.ScreenDataStream]
     * (no Store5) is the read half, `refresh()` forwards to the stream's own trigger, and a
     * submit lands in the SAME combined value.
     */
    @Test
    fun factoryOverReadStreamFusesItsStateAndForwardsRefresh() = runTest(UnconfinedTestDispatcher()) {
        val readFlow = MutableStateFlow<ScreenState<List<String>>>(ScreenState.Content(listOf("btc", "eth")))
        val refreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val removed = mutableListOf<String>()
        val stream = StoreFactory.createScreenWithMutation(
            readStream = screenDataStreamForTesting(state = readFlow, refreshTrigger = refreshTrigger),
            submitHandler = backgroundScope.submitHandler(),
            submitBlock = { coinId: String ->
                removed += coinId
                coinId
            },
            scope = backgroundScope,
        )

        stream.state.test {
            var combined = awaitItem()
            while (combined.read !is ScreenState.Content<*>) combined = awaitItem()
            assertEquals(listOf("btc", "eth"), (combined.read as ScreenState.Content<List<String>>).data)
            assertIs<SubmitState.Idle>(combined.mutation)

            stream.submit("btc")
            var settled = awaitItem()
            while (settled.mutation !is SubmitState.Submitted<*>) settled = awaitItem()
            assertEquals("btc", (settled.mutation as SubmitState.Submitted<String>).result)
            assertEquals(listOf("btc"), removed)
            // The read half is untouched by the write half — only the repository's re-emit changes it.
            assertIs<ScreenState.Content<*>>(settled.read)
            cancelAndIgnoreRemainingEvents()
        }

        refreshTrigger.test {
            stream.refresh()
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun emitsLoadingThenContent() = runTest {
        val readFlow = MutableStateFlow<ScreenState<String>>(ScreenState.Loading)
        val submitHandler = backgroundScope.submitHandler<String>()

        val stream = ScreenWithMutationStreamImpl(
            readStream = readFlow,
            submitHandler = submitHandler,
            submitBlock = { it },
            pendingCountFlow = flowOf(0),
            syncingFlow = flowOf(false),
            scope = backgroundScope,
            onRefresh = {},
        )

        stream.state.test {
            // Initial value before WhileSubscribed materialises the upstream combine —
            // stateIn's initialValue is CombinedState(Loading, Idle, 0, false).
            val first = awaitItem()
            assertIs<ScreenState.Loading>(first.read)
            assertIs<SubmitState.Idle>(first.mutation)
            assertEquals(0, first.outboxPending)
            assertTrue(!first.isSyncing)

            // Push Content into the read flow — Combined state should advance.
            readFlow.value = ScreenState.Content("hello")
            val withContent = awaitItem()
            val content = withContent.read
            assertIs<ScreenState.Content<String>>(content)
            assertEquals("hello", content.data)
            assertIs<SubmitState.Idle>(withContent.mutation)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun outboxPendingThreadsThrough() = runTest(UnconfinedTestDispatcher()) {
        val readFlow = MutableStateFlow<ScreenState<String>>(
            ScreenState.Content("data"),
        )
        val pendingFlow = MutableStateFlow(0)
        val syncingFlow = MutableStateFlow(false)
        val submitHandler = backgroundScope.submitHandler<String>()

        val stream = ScreenWithMutationStreamImpl(
            readStream = readFlow,
            submitHandler = submitHandler,
            submitBlock = { it },
            pendingCountFlow = pendingFlow,
            syncingFlow = syncingFlow,
            scope = backgroundScope,
            onRefresh = {},
        )

        stream.state.test {
            // Drain initial value + any combine-stabilisation emissions until we see
            // pendingCount=0 from the upstream pipeline (not just the stateIn seed).
            var current = awaitItem()
            while (current.read is ScreenState.Loading) {
                current = awaitItem()
            }
            assertEquals(0, current.outboxPending)
            assertTrue(!current.isSyncing)

            // Flip pending count to 2 and assert it threads through.
            pendingFlow.value = 2
            val withPending = awaitItem()
            assertEquals(2, withPending.outboxPending)

            // Flip syncing on and assert.
            syncingFlow.value = true
            val withSyncing = awaitItem()
            assertTrue(withSyncing.isSyncing)
            assertEquals(2, withSyncing.outboxPending)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
