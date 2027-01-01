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

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.transformWhile
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.freshness.worst

/*
 * Stream-preserving operators — the reason a ViewModel never has to leave [ScreenDataStream].
 *
 * `Flow<ScreenState<T>>.mapContent` & co. (ScreenStateExtensions.kt) transform the STATE flow, but
 * the result is a bare Flow: `freshness`, `refresh()` and `retry()` are gone, so the only way to
 * hand it to a screen was `.stateIn(...)` + `ScreenContent(state = …)` + a second `freshness.stateIn`
 * + a hand-wired `onRetry`. Every template ViewModel that derived anything did exactly that, and
 * every fork copied it. These overloads keep the derivation INSIDE the stream type: the derived
 * stream's `state` is the transformed one, its `freshness` is the parent's (or the worst of the
 * parents'), and `refresh()` / `retry()` / `refreshFresh()` forward to the parent(s) — resolved at
 * call time, so a switching stream always hits the inner stream that is live NOW.
 *
 * The one idiom this leaves: repository builds the stream → ViewModel derives with these operators
 * and EXPOSES the stream → screen hands it to `ScreenContent(stream = …)` (or the paging / mutation /
 * card-layout wrapper). No `stateIn`, no `StateFlow<ScreenState<…>>`, no `collect { state = … }`.
 */

/**
 * A stream whose [ScreenDataStream.state] is [state] and whose refresh controls forward to [parents].
 * Shared constructor for every derived stream here. The trigger it is given is never collected —
 * every refresh entry point forwards before touching it.
 */
private fun <R> derivedStream(
    state: Flow<ScreenState<R>>,
    freshness: Flow<FreshnessSignal>,
    parents: () -> List<ScreenDataStream<*>>,
): ScreenDataStream<R> = ScreenDataStream(
    state = state,
    freshness = freshness,
    refreshTrigger = MutableSharedFlow(extraBufferCapacity = 1),
    refreshForwardsTo = parents,
)

/**
 * Transform the Content payload, keeping Loading / Empty / Error / NoNetwork — and keeping the stream.
 *
 * ```kotlin
 * val loans: ScreenDataStream<LoansListUiState> = repository.loansStream(viewModelScope)
 *     .mapContent { loans, _ -> LoansListUiState(loans, totalEmi = loans.sumOf { it.monthlyPayment }) }
 * // screen: ScreenContent(stream = viewModel.loans) { ui, _ -> … }
 * ```
 */
fun <T, R> ScreenDataStream<T>.mapContent(
    transform: (data: T, freshnessSignal: FreshnessSignal) -> R,
): ScreenDataStream<R> = derivedStream(state.mapContent(transform), freshness) { listOf(this) }

/**
 * Fold a sibling (non-store) flow into the Content payload — a search query, a local toggle, a
 * derived total. The sibling never decides Loading/Error; only this stream's state does.
 */
fun <T, S, R> ScreenDataStream<T>.combineContent(
    other: Flow<S>,
    transform: (data: T, extra: S, freshnessSignal: FreshnessSignal) -> R,
): ScreenDataStream<R> = derivedStream(state.combineContent(other, transform), freshness) { listOf(this) }

/** Demote a Content whose payload is "nothing to show" (an empty list after a filter) to [ScreenState.Empty]. */
fun <T> ScreenDataStream<T>.emptyIfContent(
    predicate: (T) -> Boolean,
): ScreenDataStream<T> = derivedStream(state.emptyIfContent(predicate), freshness) { listOf(this) }

/** Re-shape the error carried by [ScreenState.Error] (domain mapping) without touching any other state. */
fun <T> ScreenDataStream<T>.mapError(
    transform: (Throwable) -> Throwable,
): ScreenDataStream<T> = derivedStream(state.mapError(transform), freshness) { listOf(this) }

/**
 * Stop after the first [ScreenState.Content] — the edit-screen shape. Loading / Empty / Error keep
 * flowing (the retry surface stays live) but once Content lands the collector completes, so a
 * background write to the same row (another screen, the offline syncer) never overwrites the
 * user's in-progress edits. Same semantics as [asLoadOnceStream], applied to a stream you already have.
 */
fun <T> ScreenDataStream<T>.loadOnce(): ScreenDataStream<T> = derivedStream(
    state = state.transformWhile { current ->
        emit(current)
        current !is ScreenState.Content
    },
    freshness = freshness,
) { listOf(this) }

/**
 * Run [action] once, with the payload of the FIRST [ScreenState.Content] this stream delivers to its
 * collector — the "screen viewed with N items" analytics hook, or any one-shot reaction to data
 * arriving. The stream is unchanged; nothing is collected until the screen collects, so a ViewModel
 * never needs an `init { stream.state.onEach { … }.launchIn(scope) }` side-collector (which would start
 * the read before any screen subscribed, and is a second subscriber the stream idiom forbids).
 *
 * ```kotlin
 * val loans = repository.loansStream(viewModelScope)
 *     .mapContent { loans, _ -> LoansListUiState(loans) }
 *     .onFirstContent { tracker.trackListViewed(loanCount = it.loans.size) }
 * ```
 *
 * Fires once per stream instance (once per ViewModel), not once per re-collection.
 */
fun <T> ScreenDataStream<T>.onFirstContent(action: (T) -> Unit): ScreenDataStream<T> {
    var fired = false
    return derivedStream(
        state = state.onEach { current ->
            if (!fired && current is ScreenState.Content) {
                fired = true
                action(current.data)
            }
        },
        freshness = freshness,
    ) { listOf(this) }
}

/**
 * Lift a plain `Flow<T>` (a Room query, a settings flow, an in-memory list — anything that is NOT a
 * Store) into a [ScreenDataStream]: Loading first, then Content per emission, Error on throw.
 * Refresh is a no-op — local data re-emits on change, there is nothing to refetch.
 */
fun <T> Flow<T>.asLocalScreenDataStream(): ScreenDataStream<T> =
    asLocalScreenStream().asScreenDataStream()

/** Wrap an already-decided `Flow<ScreenState<T>>` as a stream with no-op refresh. See [asLocalScreenDataStream]. */
fun <T> Flow<ScreenState<T>>.asScreenDataStream(): ScreenDataStream<T> =
    derivedStream(this, flowOf(FreshnessSignal.initial())) { emptyList() }

/**
 * Combine two streams into one: Content only when BOTH are Content (any Loading → Loading, any
 * Error → Error — see [combineScreenStates]); freshness is the worst band of the inputs; refresh and
 * retry fan out to both. The dashboard fan-in shape.
 */
fun <A, B, R> combineScreenStreams(
    a: ScreenDataStream<A>,
    b: ScreenDataStream<B>,
    transform: (A, B) -> R,
): ScreenDataStream<R> = derivedStream(
    state = combineScreenStates(a.state, b.state, transform),
    freshness = combine(a.freshness, b.freshness) { fa, fb -> listOf(fa, fb).worst() },
) { listOf(a, b) }

/** Three-way [combineScreenStreams]. */
fun <A, B, C, R> combineScreenStreams(
    a: ScreenDataStream<A>,
    b: ScreenDataStream<B>,
    c: ScreenDataStream<C>,
    transform: (A, B, C) -> R,
): ScreenDataStream<R> = derivedStream(
    state = combineScreenStates(a.state, b.state, c.state, transform),
    freshness = combine(a.freshness, b.freshness, c.freshness) { fa, fb, fc -> listOf(fa, fb, fc).worst() },
) { listOf(a, b, c) }

/** Four-way [combineScreenStreams]. */
fun <A, B, C, D, R> combineScreenStreams(
    a: ScreenDataStream<A>,
    b: ScreenDataStream<B>,
    c: ScreenDataStream<C>,
    d: ScreenDataStream<D>,
    transform: (A, B, C, D) -> R,
): ScreenDataStream<R> = derivedStream(
    state = combineScreenStates(a.state, b.state, c.state, d.state, transform),
    freshness = combine(a.freshness, b.freshness, c.freshness, d.freshness) { fa, fb, fc, fd ->
        listOf(fa, fb, fc, fd).worst()
    },
) { listOf(a, b, c, d) }

/**
 * The dynamic-key shape: every distinct key opens the stream [build] returns, replacing the previous
 * one (`flatMapLatest`). A `null` build means "nothing to load for this key" and renders
 * [ScreenState.Empty] — a calculator whose inputs are not yet computable, a detail with no selection.
 * `refresh()` / `retry()` target the inner stream that is live at the moment of the call.
 *
 * ```kotlin
 * val emi: ScreenDataStream<EmiResult> = stateFlow
 *     .map { EmiParams(it.principal, it.ratePercent, it.tenureMonths) }
 *     .switchScreenStream { params ->
 *         params.takeIf { it.isComputable }?.let { repository.emiStream(it, viewModelScope) }
 *     }
 * ```
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <K, T> Flow<K>.switchScreenStream(
    build: (key: K) -> ScreenDataStream<T>?,
): ScreenDataStream<T> {
    var current: ScreenDataStream<T>? = null
    val keyed = distinctUntilChanged()
    return derivedStream(
        state = keyed.flatMapLatest { key ->
            val inner = build(key)
            current = inner
            inner?.state ?: flowOf(ScreenState.Empty)
        },
        freshness = keyed.flatMapLatest { key ->
            // `current` is already the stream `build(key)` produced for this key (state's
            // flatMapLatest ran first on the same key); rebuilding here would open a second stream.
            current?.freshness ?: flowOf(FreshnessSignal.initial())
        },
    ) { listOfNotNull(current) }
}
