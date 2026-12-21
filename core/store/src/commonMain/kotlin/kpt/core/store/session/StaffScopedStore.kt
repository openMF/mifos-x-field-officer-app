/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.session

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kpt.core.model.dashboard.DashboardUser
import org.mobilenativefoundation.store.core5.ExperimentalStoreApi
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.StoreReadResponseOrigin
import kotlin.concurrent.Volatile

/** Whose records: one staff record's, or everyone's when [staffId] is null. */
internal data class StaffScope(val staffId: Long?)

/**
 * A store of "the signed-in officer's records": callers read it with no key, and it reads [byStaff] for whoever is
 * signed in, switching when their staff record does.
 *
 * The switch is an ordinary read of [byStaff], so it loads, fails and is dated like any other, and records kept in
 * memory or in flight for one officer are never given to another. While the user is unknown nothing is read.
 *
 * @param staff who is signed in
 * @param byStaff the records, by whose they are
 */
internal class StaffScopedStore<T : Any>(
    private val staff: SignedInStaff,
    private val byStaff: Store<StaffScope, T>,
) : Store<Unit, T> {

    /** Whose records the server last sent. A caller's "fetched recently" is about these, not the next officer's. */
    @Volatile
    private var fetched: StaffScope? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun stream(request: StoreReadRequest<Unit>): Flow<StoreReadResponse<T>> = flow {
        // A read that takes only the first answer stops before a background refresh of the user is saved, so it waits.
        val once = request == StoreReadRequest.fresh(Unit)
        if (once) staff.refresh()
        var shown: StaffScope? = null
        val responses = staff.observe(refresh = request.refresh && !once)
            .distinctUntilChanged { old, new -> old.scope() != null && old.scope() == new.scope() }
            .flatMapLatest { user ->
                val scope = user.scope()
                    ?: return@flatMapLatest (user as? StoreReadResponse.Error)?.let { flowOf(it) } ?: emptyFlow()
                val changed = (shown ?: fetched).let { it != null && it != scope }
                shown = scope
                byStaff.stream(request.of(scope, changed)).onEach { response ->
                    if (response is StoreReadResponse.Data && response.origin is StoreReadResponseOrigin.Fetcher) {
                        fetched = scope
                    }
                }
            }
        emitAll(responses)
    }

    override suspend fun clear(key: Unit) = clear()

    @OptIn(ExperimentalStoreApi::class)
    override suspend fun clear() {
        fetched = null
        byStaff.clear()
    }
}

private fun StoreReadResponse<DashboardUser>.scope(): StaffScope? =
    (this as? StoreReadResponse.Data)?.let { StaffScope(it.value.staffId) }

/**
 * The same request for [scope]. When the officer [changed], a screen gets the new officer's saved records first and
 * the server is asked too, so the previous officer's records are not left on screen while the request runs. A caller
 * that wants only the server's answer still gets only that.
 */
private fun StoreReadRequest<Unit>.of(scope: StaffScope, changed: Boolean): StoreReadRequest<StaffScope> = when {
    !fetch -> StoreReadRequest.localOnly(scope)
    this == StoreReadRequest.fresh(Unit) -> StoreReadRequest.fresh(scope)
    changed -> StoreReadRequest.cached(scope, refresh = true)
    this == StoreReadRequest.fresh(Unit, fallBackToSourceOfTruth = true) ->
        StoreReadRequest.fresh(scope, fallBackToSourceOfTruth = true)
    else -> StoreReadRequest.cached(scope, refresh = refresh)
}
