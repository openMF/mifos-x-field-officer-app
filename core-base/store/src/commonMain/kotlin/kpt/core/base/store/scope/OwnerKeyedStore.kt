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

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse

/**
 * Presents an owner-partitioned KEYED [Store] as an ordinary `Store<K, V>`, folding the signed-in
 * owner from [CurrentOwner] into the inner store's [OwnerKey]. Callers — features, repositories — read
 * `Store<K, V>` exactly as they always have (passing a loan id, an account key, …) and never see,
 * pass, or can forge the owner.
 *
 * This is the per-id sibling of [OwnerScopedStore]: that decorator serves a whole owner-owned set
 * (`Store<Unit, List<T>>`); this one serves a per-id owner-owned record (`Store<Int, Loan>`), so the
 * natural key survives and the owner is added beside it. Because the inner store is keyed by
 * [OwnerKey], Store5 partitions cache and source-of-truth per owner, so a sign-out → sign-in on a
 * shared device never reads the previous owner's cached record.
 *
 * ## How a read resolves ([stream]) — identical policy to [OwnerScopedStore]
 * It follows [CurrentOwner.scope], latest-wins:
 * - `Data(scope)` → delegate to the inner store re-keyed to `OwnerKey(scope, request.key)`, preserving
 *   the original request's refresh / fall-back-to-source-of-truth intent.
 * - `Error` → re-emit the error, re-typed to [V]. **Fail-closed**: the screen errors; an unresolved
 *   user is shown nothing, never the previous owner's cached record.
 * - `Loading` → pass through as loading.
 * - `NoNewData` / `Initial` → nothing.
 */
class OwnerKeyedStore<K : Any, V : Any>(
    private val owner: CurrentOwner,
    private val byOwner: Store<OwnerKey<K>, V>,
) : Store<K, V> {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun stream(request: StoreReadRequest<K>): Flow<StoreReadResponse<V>> =
        owner.scope().flatMapLatest { scope ->
            when (scope) {
                is StoreReadResponse.Data -> byOwner.stream(request.reKeyedTo(OwnerKey(scope.value, request.key)))
                is StoreReadResponse.Error -> flowOf(scope.asErrorOf())
                is StoreReadResponse.Loading -> flowOf(StoreReadResponse.Loading(scope.origin))
                // NoNewData / Initial: nothing to show yet — emit nothing (fail-closed: never Data).
                else -> emptyFlow()
            }
        }

    /** Clears the CURRENT owner's cached record for [key]. Suspends until the owner resolves. */
    override suspend fun clear(key: K) {
        val scope = owner.scope()
            .mapNotNull { (it as? StoreReadResponse.Data)?.value }
            .first()
        byOwner.clear(OwnerKey(scope, key))
    }

    /** Clears EVERY owner's rows — the logout purge path (`StoreCacheManager` → `Store.clear()`). */
    override suspend fun clear() = byOwner.clear()

    private fun StoreReadRequest<K>.reKeyedTo(key: OwnerKey<K>): StoreReadRequest<OwnerKey<K>> =
        if (refresh) {
            StoreReadRequest.fresh(key, fallBackToSourceOfTruth = fallBackToSourceOfTruth)
        } else {
            StoreReadRequest.cached(key, refresh = false)
        }

    // Re-types an owner-resolution error to V — still an Error on every branch, so the fail-closed
    // guarantee holds (a resolution failure is never silently a Data).
    private fun <V : Any> StoreReadResponse.Error.asErrorOf(): StoreReadResponse<V> = when (this) {
        is StoreReadResponse.Error.Exception -> StoreReadResponse.Error.Exception(error, origin)
        is StoreReadResponse.Error.Message -> StoreReadResponse.Error.Message(message, origin)
        is StoreReadResponse.Error.Custom<*> -> StoreReadResponse.Error.Message(error.toString(), origin)
    }
}
