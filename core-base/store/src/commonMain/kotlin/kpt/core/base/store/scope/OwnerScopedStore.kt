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
 * Presents an owner-partitioned [Store] as an unscoped `Store<Unit, T>`, injecting the signed-in
 * owner from [CurrentOwner] as the inner store's key. Consumers — features, repositories — read
 * `Store<Unit, T>` exactly as they always have and never see, pass, or can forge the scope.
 *
 * Generic over [T]: wrap ANY `Store<OwnerScope, T>`, so one decorator scopes every owner-owned
 * record type (clients, groups, …). The decorator carries NO policy: what `OwnerScope(null)` vs
 * `OwnerScope(id)` MEANS (whole set vs one owner) is decided by the inner store's fetcher and
 * source-of-truth, and which real identity an owner id is comes from the fork's [CurrentOwner].
 *
 * ## How a read resolves ([stream])
 * It follows [CurrentOwner.scope], latest-wins:
 * - `Data(scope)` → delegate to the inner store keyed by that [OwnerScope], preserving the original
 *   request's refresh / fall-back-to-source-of-truth intent.
 * - `Error` → re-emit the error, re-typed to [T]. **Fail-closed**: the screen errors; it NEVER
 *   falls back to the unscoped set. An unresolved user is shown nothing, not everyone.
 * - `Loading` → pass through as loading (the screen shows its loading state while identity resolves).
 * - `NoNewData` → nothing.
 *
 * Because the inner store is keyed by [OwnerScope], Store5 partitions cache and source-of-truth per
 * owner, so a sign-out → sign-in on a shared device never reads the previous owner's rows.
 */
class OwnerScopedStore<T : Any>(
    private val owner: CurrentOwner,
    private val byOwner: Store<OwnerScope, T>,
) : Store<Unit, T> {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun stream(request: StoreReadRequest<Unit>): Flow<StoreReadResponse<T>> =
        owner.scope().flatMapLatest { scope ->
            when (scope) {
                is StoreReadResponse.Data -> byOwner.stream(request.reKeyedTo(scope.value))
                is StoreReadResponse.Error -> flowOf(scope.asErrorOf())
                is StoreReadResponse.Loading -> flowOf(StoreReadResponse.Loading(scope.origin))
                // NoNewData / Initial: nothing to show yet — emit nothing (fail-closed: never Data).
                else -> emptyFlow()
            }
        }

    /**
     * Clears the CURRENT owner's rows. The logout purge uses [clear] (all owners); this is the
     * targeted per-owner purge. Suspends until the owner resolves to a concrete scope.
     */
    override suspend fun clear(key: Unit) {
        val scope = owner.scope()
            .mapNotNull { (it as? StoreReadResponse.Data)?.value }
            .first()
        byOwner.clear(scope)
    }

    /** Clears EVERY owner's rows — the logout purge path (`StoreCacheManager` → `Store.clear()`). */
    override suspend fun clear() = byOwner.clear()

    private fun StoreReadRequest<Unit>.reKeyedTo(scope: OwnerScope): StoreReadRequest<OwnerScope> =
        if (refresh) {
            StoreReadRequest.fresh(scope, fallBackToSourceOfTruth = fallBackToSourceOfTruth)
        } else {
            StoreReadRequest.cached(scope, refresh = false)
        }

    // Re-types an owner-resolution error to T — the inner value type never carries across, so this
    // rebuilds the same error typed for the output. Still an Error on every branch, so the
    // fail-closed guarantee holds (a resolution failure is never silently a Data).
    private fun <T : Any> StoreReadResponse.Error.asErrorOf(): StoreReadResponse<T> = when (this) {
        is StoreReadResponse.Error.Exception -> StoreReadResponse.Error.Exception(error, origin)
        is StoreReadResponse.Error.Message -> StoreReadResponse.Error.Message(message, origin)
        is StoreReadResponse.Error.Custom<*> -> StoreReadResponse.Error.Message(error.toString(), origin)
    }
}
