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
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kpt.core.model.dashboard.DashboardUser
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.StoreReadResponseOrigin

/**
 * The staff record (loan officer) of whoever is signed in, for a store that reads only that officer's records.
 *
 * Sign-in does not return the staff record; `GET users/{id}` does, and the `dashboardUser` store already keeps
 * that answer in Room. Reading it here keeps the staff id in one place and available offline.
 *
 * @param session the stored session, which says who is signed in
 * @param users the `dashboardUser` store, by user id
 */
internal class SignedInStaff(
    private val session: SessionSource,
    private val users: Store<Long, DashboardUser>,
) {

    /**
     * The signed-in user from the cache or else the server, again on every change. An error while nobody is signed
     * in or the user cannot be read — which is NOT the same as a user with no staff record, so a caller never
     * mistakes "unknown" for "may see everyone".
     *
     * @param refresh also ask the server for the user, so a staff record changed there is picked up
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(refresh: Boolean = false): Flow<StoreReadResponse<DashboardUser>> = session.observe()
        .map { it.userId }
        .distinctUntilChanged()
        .flatMapLatest { userId -> if (userId > 0) user(userId, refresh) else flowOf(nobody) }

    /** Asks the server for the signed-in user and waits for the answer. A failed request keeps the saved user. */
    suspend fun refresh() {
        val userId = session.observe().first().userId
        if (userId > 0) users.stream(StoreReadRequest.fresh(userId)).first { it.isAnswer() }
    }

    /**
     * The saved user comes first, so the user is known offline. With [refresh] the server is then asked once: its
     * answer replaces the saved user through the store, and a failed request keeps the saved one.
     */
    private fun user(userId: Long, refresh: Boolean): Flow<StoreReadResponse<DashboardUser>> = channelFlow {
        var asked = !refresh
        users.stream(StoreReadRequest.cached(userId, refresh = false))
            .filter { it.isAnswer() }
            .collect { response ->
                send(response)
                if (response is StoreReadResponse.Data && !asked) {
                    asked = true
                    if (response.origin !is StoreReadResponseOrigin.Fetcher) {
                        launch { users.stream(StoreReadRequest.fresh(userId)).first { it.isAnswer() } }
                    }
                }
            }
    }

    private val nobody = StoreReadResponse.Error.Message("Nobody is signed in", StoreReadResponseOrigin.SourceOfTruth)
}

private fun StoreReadResponse<*>.isAnswer() = this is StoreReadResponse.Data || this is StoreReadResponse.Error
