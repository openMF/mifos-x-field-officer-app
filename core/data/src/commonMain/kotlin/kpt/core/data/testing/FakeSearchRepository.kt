/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kpt.core.base.store.screen.ExperimentalScreenDataStreamTestingApi::class)

package kpt.core.data.testing

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.screenDataStreamForTesting
import kpt.core.data.search.SearchRepository
import kpt.core.model.search.GlobalSearchKey
import kpt.core.model.search.SearchHit

/**
 * Test double for [SearchRepository], owned by the module that owns the CONTRACT.
 *
 * Lives in `core/data` for the same reason [FakeClientCommandRepository] does: `SearchRepository`
 * is a `core/data` interface and its signature names `SearchResourcesKey`, a `core/network` type.
 * Faking it inside `feature/home` would drag `core:network` onto that feature's test classpath,
 * which inverts the layering — a feature talking to network types.
 *
 * ## One state PER KEY
 *
 * Deliberately not a single shared state flow. Search is the only read in this port with a DYNAMIC
 * key, so the behaviour worth testing is what happens when the key CHANGES mid-flight — a slow
 * first query answering after a second has been submitted. A shared state cannot express that; a
 * per-key map can, by resolving the keys out of order on purpose.
 */
@ExperimentalDataTestingApi
class FakeSearchRepository : SearchRepository {

    /** Live state per key, so a test can resolve searches out of order. */
    val states = mutableMapOf<GlobalSearchKey, MutableStateFlow<ScreenState<List<SearchHit>>>>()

    /** Every key asked for, in order — proves WHAT was searched, not merely that something was. */
    val requested = mutableListOf<GlobalSearchKey>()

    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    /** Retry asks for a fresh fetch; replayed so a test can count them. */
    private val forced = MutableSharedFlow<Unit>(replay = 8)

    /** How many times Retry reached a stream. */
    val retries: Int get() = forced.replayCache.size

    override fun searchStream(key: GlobalSearchKey, scope: CoroutineScope): ScreenDataStream<List<SearchHit>> {
        requested += key
        return screenDataStreamForTesting(
            stateFor(key),
            refreshTrigger = refreshes,
            forceFreshTrigger = forced,
            freshness = freshnessFor(key),
        )
    }

    /** The device's rows for [key], with the server still asked. */
    fun device(key: GlobalSearchKey, vararg hits: SearchHit) {
        stateFor(key).value = ScreenState.Content(hits.toList(), freshnessSignal = refreshing(true))
    }

    /** The merged answer for [key] once the server replied — an empty Content when nothing is passed. */
    fun resolve(key: GlobalSearchKey, vararg hits: SearchHit) {
        stateFor(key).value = ScreenState.Content(hits.toList(), freshnessSignal = refreshing(false))
    }

    /**
     * The server failed with [error]; the device's [hits] stay. As the real stream does, the failure is NOT on the
     * Content (DecisionEngine keeps network state off it) — it arrives on the sibling freshness flow.
     */
    fun fail(key: GlobalSearchKey, error: Throwable, vararg hits: SearchHit) {
        stateFor(key).value = ScreenState.Content(hits.toList(), freshnessSignal = refreshing(false))
        freshnessFor(key).value = FreshnessSignal.initial().copy(lastError = error)
    }

    private fun refreshing(on: Boolean) = FreshnessSignal.initial().copy(isRefreshing = on)

    private val freshness = mutableMapOf<GlobalSearchKey, MutableStateFlow<FreshnessSignal>>()

    private fun freshnessFor(key: GlobalSearchKey) =
        freshness.getOrPut(key) { MutableStateFlow(FreshnessSignal.initial()) }

    private fun stateFor(key: GlobalSearchKey) =
        states.getOrPut(key) { MutableStateFlow(ScreenState.Loading) }
}
