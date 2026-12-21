/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.client

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.FromQualifier
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.infra.StoreFactory
import kpt.core.database.client.dao.ClientDao
import kpt.core.model.client.Client
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.objects.clients.Page
import kpt.core.network.mifos.client.api.ClientApi
import kpt.core.store.mapping.toEntity
import kpt.core.store.mapping.toModel
import kpt.core.store.paging.fetchAllPages
import kpt.core.store.session.SessionSource
import kpt.core.store.session.SignedInStaff
import kpt.core.store.session.StaffScope
import kpt.core.store.session.StaffScopedStore
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.MutableStore
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store

/**
 * Clients — READ-CACHE (`createStore`).
 *
 * The app's hub entity: most other features are reached THROUGH a client, so this is the store a
 * field officer depends on most when offline. Room answers from cache immediately and a reconnect
 * refreshes it.
 *
 * The roster is the signed-in loan officer's own: the store reads who that is ([SignedInStaff]), so no
 * caller passes a staff id. A user with no staff record gets every client the server lets them see.
 */
@StoreProvider(id = "clients", ttl = "1h")
@CacheKey(name = "LIST", key = "clients")
fun provideClientStore(
    service: ClientApi,
    dao: ClientDao,
    session: SessionSource,
    @FromQualifier("dashboardUser") users: Store<Long, DashboardUser>,
): Store<Unit, List<Client>> = clientRosterStore(
    staff = SignedInStaff(session, users),
    fetchPage = { staffId, offset, limit ->
        service.getAllClients(b = true, offset = offset, limit = limit, staffId = staffId)
    },
    saved = { staffId ->
        val rows = if (staffId != null) dao.getClientsByStaffId(staffId) else dao.getAllClients()
        rows.map { list -> list.map { it.toModel() } }
    },
    save = { clients -> clients.map { it.toEntity() }.forEach { dao.insertClient(it) } },
    deleteAll = { dao.deleteAllClients() },
)

/**
 * The roster store over its network and database calls; a null staff id in either means every client.
 *
 * @param staff who is signed in
 * @param fetchPage reads one page of the clients from the server
 * @param saved observes the saved clients
 * @param save saves fetched clients
 * @param deleteAll deletes every saved client
 */
internal fun clientRosterStore(
    staff: SignedInStaff,
    fetchPage: suspend (staffId: Long?, offset: Int, limit: Int) -> Page<Client>,
    saved: (staffId: Long?) -> Flow<List<Client>>,
    save: suspend (List<Client>) -> Unit,
    deleteAll: suspend () -> Unit,
): Store<Unit, List<Client>> = StaffScopedStore(
    staff = staff,
    byStaff = StoreFactory.createStore(
        // Walks EVERY page, not just the first. `getAllClients(offset=0, limit=100)` kept one page, so an
        // office with >100 clients showed only 100 (mifos-bank-1 has 1,113). The directory needs the whole
        // roster in memory for the A–Z fast-scroll rail and a complete offline cache, so we assemble all pages.
        fetcher = Fetcher.of { scope: StaffScope ->
            fetchAllPages { offset, limit -> fetchPage(scope.staffId, offset, limit) }
        },
        sourceOfTruth = SourceOfTruth.of(
            // An empty table is an empty LIST, never null — a null-for-empty reader stops the stream from
            // ever showing "empty" once data existed (measured, `NullReaderStreamTest` in core/data).
            reader = { scope: StaffScope -> saved(scope.staffId) },
            writer = { _: StaffScope, clients: List<Client> -> save(clients) },
            delete = { _: StaffScope -> deleteAll() },
            // What the logout purge (`Store.clear()`) reaches the `Client` table through. Without it the
            // roster survived sign-out for the next officer to read.
            deleteAll = { deleteAll() },
        ),
    ),
)

/**
 * The WRITE half for the roster: one `Client` row. Local-only (`createOfflineMutableStore`) — the
 * network leg already ran in the `ClientCommandRepository` command, which records the server's
 * accepted client here so the roster's reader re-emits with no refresh. `logout = false`: purged by
 * [provideClientStore]'s `deleteAll` over the same table (pairing as in `queue/OfflineQueueStores.kt`).
 */
// logout-exempt: MutableStore is outside the purge; the paired read store's deleteAll clears its rows
@StoreProvider(id = "clientRow", logout = false)
@CacheKey(fn = "byId", key = "clientRow:{id}", params = ["id:Int"])
fun provideClientRowStore(
    dao: ClientDao,
): MutableStore<Int, Client> = StoreFactory.createOfflineMutableStore(
    sourceOfTruth = SourceOfTruth.of(
        reader = { id: Int -> dao.getClientByClientId(id).map { it?.toModel() } },
        writer = { _: Int, client: Client -> dao.insertClient(client.toEntity()) },
        delete = { id: Int -> dao.deleteClientById(id) },
    ),
)
