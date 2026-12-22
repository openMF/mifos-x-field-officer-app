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

import kotlinx.coroutines.flow.map
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.annotation.StoreScope
import kpt.core.base.store.infra.StoreFactory
import kpt.core.base.store.scope.OwnerScope
import kpt.core.database.client.dao.ClientDao
import kpt.core.model.client.Client
import kpt.core.network.mifos.client.api.ClientApi
import kpt.core.store.mapping.toEntity
import kpt.core.store.mapping.toModel
import kpt.core.store.paging.fetchAllPages
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.MutableStore
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store

/**
 * Clients — READ-CACHE (`createStore`), OWNER-SCOPED.
 *
 * The app's hub entity: most other features are reached THROUGH a client, so this is the store a
 * field officer depends on most when offline. Room answers from cache immediately and a reconnect
 * refreshes it.
 *
 * `scope = Owner` is the whole records-scoping wiring: store-ksp binds this provider behind
 * `OwnerScopedStore` (owner = the fork's `CurrentOwner` = `SignedInOwner`, by `officeId`), so the
 * Store5 cache is partitioned per signed-in office and FAILS CLOSED — a signed-out / unresolved user
 * reads nothing, never the previous user's rows. This provider returns the INNER owner-keyed
 * `Store<OwnerScope, …>`; features still read `Store<Unit, List<Client>>` and the wrap + logout purge
 * are generated, not hand-written here.
 *
 * The ROSTER is the server's data-scope for that user: Fineract scopes a field officer by OFFICE
 * (mifos-bank-1 → 1,116 clients) and the `/clients` list carries NO staffId, so the reader narrows
 * the cached roster to the signed-in office — the one column the list actually carries — as
 * defense-in-depth with the logout purge. A null owner id reads the whole table (the unscoped
 * principal). Empty table is an empty LIST (`NullReaderStreamTest`).
 */
@StoreProvider(id = "clients", ttl = "1h", scope = StoreScope.Owner)
@CacheKey(name = "LIST", key = "clients")
fun provideClientStore(
    service: ClientApi,
    dao: ClientDao,
): Store<OwnerScope, List<Client>> = StoreFactory.createStore(
    // Walks EVERY page, not just the first. `getAllClients(offset=0, limit=100)` kept one page, so an
    // office with >100 clients showed only 100 (mifos-bank-1 has 1,113). The directory needs the whole
    // roster for the A–Z fast-scroll rail and a complete offline cache, so we assemble all pages. The
    // server already data-scopes the roster to the signed-in user, so we cache exactly that set.
    fetcher = Fetcher.of { _: OwnerScope ->
        fetchAllPages { offset, limit -> service.getAllClients(b = true, offset = offset, limit = limit) }
    },
    sourceOfTruth = SourceOfTruth.of(
        // Keyed by OwnerScope(officeId): the reader narrows the cached roster to the signed-in user's
        // office — the dimension Fineract scopes by, and the one column the `/clients` list actually
        // carries. A null owner id reads the whole table (the unscoped principal).
        reader = { scope: OwnerScope ->
            val rows = scope.ownerId?.let { dao.getClientsByOfficeId(it.toInt()) } ?: dao.getAllClients()
            rows.map { list -> list.map { it.toModel() } }
        },
        writer = { _: OwnerScope, clients: List<Client> ->
            clients.map { it.toEntity() }.forEach { dao.insertClient(it) }
        },
        delete = { _: OwnerScope -> dao.deleteAllClients() },
        // What the logout purge (`Store.clear()` → OwnerScopedStore.clear → byOwner.clear) reaches the
        // `Client` table through. Without it the roster survived sign-out for the next officer to read.
        deleteAll = { dao.deleteAllClients() },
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
