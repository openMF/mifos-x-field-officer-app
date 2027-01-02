/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.store.screen

import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kpt.core.base.store.freshness.FreshnessBand
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.freshness.worst
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.hours

/**
 * The stream-preserving operators are what let a ViewModel DERIVE content (totals, a search filter,
 * a two-stream combine) without leaving [ScreenDataStream] — and so without re-wrapping the result
 * in a `StateFlow` and re-wiring `retry` / `freshness` by hand. Two properties are load-bearing:
 * the derived stream's STATE is the transformed one, and its REFRESH still reaches the parent(s).
 */
@OptIn(ExperimentalScreenDataStreamTestingApi::class)
class ScreenDataStreamOperatorsTest {

    private fun signal(band: FreshnessBand) = FreshnessSignal(
        lastSyncedAt = null,
        ttl = 24.hours,
        lastError = null,
        band = band,
    )

    @Test
    fun `mapContent on a stream transforms Content and passes the other states through`() = runTest {
        val source = screenDataStreamForTesting(
            state = flowOf(ScreenState.Loading, ScreenState.Content(listOf(1, 2, 3)), ScreenState.Empty),
        )

        source.mapContent { data, _ -> data.sum() }.state.test {
            assertEquals(ScreenState.Loading, awaitItem())
            val content = awaitItem()
            assertIs<ScreenState.Content<Int>>(content)
            assertEquals(6, content.data)
            assertEquals(ScreenState.Empty, awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `a derived stream forwards retry to the parent's trigger`() = runTest {
        val trigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val source = screenDataStreamForTesting(
            state = flowOf(ScreenState.Content("x")),
            refreshTrigger = trigger,
        )
        val derived = source.mapContent { data, _ -> data.length }.emptyIfContent { it == 0 }

        trigger.test {
            derived.retry()
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a derived stream keeps the parent's freshness`() = runTest {
        val source = screenDataStreamForTesting(
            state = flowOf(ScreenState.Content("x")),
            freshness = flowOf(signal(FreshnessBand.Stale)),
        )

        source.mapContent { data, _ -> data }.freshness.test {
            assertEquals(FreshnessBand.Stale, awaitItem().band)
            awaitComplete()
        }
    }

    @Test
    fun `combineContent folds a sibling flow into Content`() = runTest {
        val source = screenDataStreamForTesting(state = flowOf(ScreenState.Content(listOf("a", "b"))))
        val extra = flowOf(10)

        source.combineContent(extra) { data, n, _ -> data.size + n }.state.test {
            val content = awaitItem()
            assertIs<ScreenState.Content<Int>>(content)
            assertEquals(12, content.data)
            awaitComplete()
        }
    }

    @Test
    fun `combineScreenStreams is Content only when every input is, and fans refresh out`() = runTest {
        val triggerA = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val triggerB = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val a = screenDataStreamForTesting(state = flowOf(ScreenState.Content(2)), refreshTrigger = triggerA)
        val gate = MutableStateFlow<ScreenState<Int>>(ScreenState.Loading)
        val b = screenDataStreamForTesting(state = gate, refreshTrigger = triggerB)

        val combined = combineScreenStreams(a, b) { x, y -> x * y }

        combined.state.test {
            // `a` is Content, `b` still Loading → the whole is Loading (combineScreenStates' rule).
            assertEquals(ScreenState.Loading, awaitItem())
            gate.value = ScreenState.Content(3)
            val content = awaitItem()
            assertIs<ScreenState.Content<Int>>(content)
            assertEquals(6, content.data)
            cancelAndIgnoreRemainingEvents()
        }
        triggerA.test {
            triggerB.test {
                combined.refresh()
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `combined freshness is the worst band across the inputs`() = runTest {
        val a = screenDataStreamForTesting(
            state = flowOf(ScreenState.Content(1)),
            freshness = flowOf(signal(FreshnessBand.Fresh)),
        )
        val b = screenDataStreamForTesting(
            state = flowOf(ScreenState.Content(1)),
            freshness = flowOf(signal(FreshnessBand.VeryStale)),
        )

        combineScreenStreams(a, b) { x, y -> x + y }.freshness.test {
            assertEquals(FreshnessBand.VeryStale, awaitItem().band)
            awaitComplete()
        }
    }

    @Test
    fun `worst picks the most severe band and falls back to initial when empty`() {
        val signals = listOf(signal(FreshnessBand.Fresh), signal(FreshnessBand.Stale), signal(FreshnessBand.Initial))
        assertEquals(FreshnessBand.Stale, signals.worst().band)
        assertEquals(FreshnessBand.Initial, emptyList<FreshnessSignal>().worst().band)
    }

    @Test
    fun `switchScreenStream re-keys, maps a null build to Empty, and refreshes the LIVE inner`() = runTest {
        val key = MutableStateFlow<Int?>(null)
        val triggers = mutableMapOf<Int, MutableSharedFlow<Unit>>()
        val switched = key.switchScreenStream { k ->
            k?.let {
                val trigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1).also { t -> triggers[k] = t }
                screenDataStreamForTesting(state = flowOf(ScreenState.Content("key-$k")), refreshTrigger = trigger)
            }
        }

        switched.state.test {
            assertEquals(ScreenState.Empty, awaitItem())
            key.value = 1
            val first = awaitItem()
            assertIs<ScreenState.Content<String>>(first)
            assertEquals("key-1", first.data)
            key.value = 2
            val second = awaitItem()
            assertIs<ScreenState.Content<String>>(second)
            assertEquals("key-2", second.data)

            // retry() reaches the inner stream that is live NOW (key 2), not the one that was replaced.
            triggers.getValue(2).test {
                switched.retry()
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `loadOnce stops after the first Content so later source updates never reach the screen`() = runTest {
        val source = screenDataStreamForTesting(
            state = flow {
                emit(ScreenState.Loading)
                emit(ScreenState.Content("v1"))
                emit(ScreenState.Content("v2"))
            },
        )

        source.loadOnce().state.test {
            assertEquals(ScreenState.Loading, awaitItem())
            val content = awaitItem()
            assertIs<ScreenState.Content<String>>(content)
            assertEquals("v1", content.data)
            awaitComplete()
        }
    }

    @Test
    fun `onFirstContent fires once with the first payload, only when collected, and keeps the stream`() = runTest {
        val seen = mutableListOf<String>()
        val source = screenDataStreamForTesting(
            state = flow {
                emit(ScreenState.Loading)
                emit(ScreenState.Content("v1"))
                emit(ScreenState.Content("v2"))
            },
        )
        val tapped = source.onFirstContent { seen += it }

        // Declaring the stream collects nothing — no side-collector started the read.
        assertEquals(emptyList(), seen)

        tapped.state.test {
            assertEquals(ScreenState.Loading, awaitItem())
            assertEquals("v1", assertIs<ScreenState.Content<String>>(awaitItem()).data)
            assertEquals("v2", assertIs<ScreenState.Content<String>>(awaitItem()).data)
            awaitComplete()
        }
        assertEquals(listOf("v1"), seen, "exactly one callback, with the first Content")
    }

    @Test
    fun `asLocalScreenDataStream lifts a plain flow into a stream that starts Loading`() = runTest {
        val local = flowOf(listOf("bill")).asLocalScreenDataStream()

        local.state.test {
            assertEquals(ScreenState.Loading, awaitItem())
            val content = awaitItem()
            assertIs<ScreenState.Content<List<String>>>(content)
            assertEquals(listOf("bill"), content.data)
            awaitComplete()
        }
        // Local data has nothing to refetch — refresh is a no-op: the stream neither crashes nor
        // changes, and re-collecting still yields the same Content.
        local.refresh()
        val again = local.state.first { it is ScreenState.Content }
        assertEquals(listOf("bill"), assertIs<ScreenState.Content<List<String>>>(again).data)
    }
}
