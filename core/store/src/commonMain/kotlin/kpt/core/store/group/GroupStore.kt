/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.group

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.annotation.StoreScope
import kpt.core.base.store.infra.StoreFactory
import kpt.core.base.store.scope.OwnerScope
import kpt.core.database.group.dao.GroupsDao
import kpt.core.model.group.Group
import kpt.core.network.mifos.group.api.GroupApi
import kpt.core.store.mapping.toEntity
import kpt.core.store.mapping.toModel
import kpt.core.store.offline.keepingDownloadedFlag
import kpt.core.store.paging.fetchAllPages
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.MutableStore
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store

/**
 * Groups — READ-CACHE (`createStore`), OWNER-SCOPED. Same shape as centers; groups sit under a center
 * in the Fineract hierarchy and are read on the same offline paths.
 *
 * `scope = Owner`: store-ksp binds this behind `OwnerScopedStore` (owner = the fork's `CurrentOwner`,
 * by officeId), so the Store5 cache is partitioned per signed-in office and FAILS CLOSED — a
 * signed-out / unresolved user reads nothing. This provider returns the inner owner-keyed
 * `Store<OwnerScope, …>`; the wrap + logout purge are generated, not hand-written.
 */
@StoreProvider(id = "groups", ttl = "1h", scope = StoreScope.Owner)
@CacheKey(name = "LIST", key = "groups")
fun provideGroupStore(
    service: GroupApi,
    dao: GroupsDao,
): Store<OwnerScope, List<Group>> = StoreFactory.createStore(
    // Walks EVERY page, not just the first — a single `limit = 100` call hid every group past the first
    // hundred. The directory needs the whole list for the A–Z rail and a complete offline cache.
    fetcher = Fetcher.of { _: OwnerScope ->
        fetchAllPages { offset, limit -> service.getGroups(b = true, offset = offset, limit = limit) }
    },
    sourceOfTruth = SourceOfTruth.of(
        // Keyed by OwnerScope(officeId): the reader narrows the cached roster to the signed-in office
        // (defense-in-depth with the logout purge). A null owner id reads the whole table.
        reader = { scope: OwnerScope ->
            val rows = scope.ownerId?.let { dao.getGroupsByOfficeId(it.toInt()) } ?: dao.getAllGroups()
            rows.map { list -> list.map { it.toModel() } }
        },
        writer = { _: OwnerScope, groups: List<Group> ->
            // Keep the local "downloaded" flag — the server's rows do not carry it (KeepDownloadedFlag.kt).
            val existing = dao.getAllGroups().first()
            groups.map { it.toEntity() }.keepingDownloadedFlag(existing).forEach { dao.insertGroup(it) }
        },
        // The list IS the table, so clearing its one key and the logout purge (`Store.clear()`) both
        // empty it. Without these the purge cleared memory and left every group for the next officer.
        delete = { _: OwnerScope -> dao.deleteAllGroups() },
        deleteAll = { dao.deleteAllGroups() },
    ),
)

/**
 * The WRITE half for groups: one row of `GroupTable`, keyed by group id.
 *
 * `GroupCommandRepository` records an accepted create / activate by writing THROUGH this store —
 * never a DAO call in `core/data` (S5-1). It shares the table with [provideGroupStore], so the group
 * list and detail re-emit with no refresh.
 *
 * Local-only (`createOfflineMutableStore`): the command already ran the network leg. `logout = false`
 * because Store5 keeps `MutableStore` outside the purged `Store` hierarchy; the rows are still purged
 * by the paired `groups` store's `deleteAll` (same pairing as `document/DocumentStore.kt`).
 */
// logout-exempt: MutableStore is outside the purge; the paired read store's deleteAll clears its rows
@StoreProvider(id = "groupItem", logout = false)
@CacheKey(fn = "item", key = "groupItem:{id}", params = ["id:Int"])
fun provideGroupItemStore(
    dao: GroupsDao,
): MutableStore<Int, Group> = StoreFactory.createOfflineMutableStore(
    sourceOfTruth = SourceOfTruth.of(
        reader = { id: Int -> dao.observeGroup(id).map { it?.toModel() } },
        writer = { _: Int, group: Group -> dao.insertGroup(group.toEntity()) },
        delete = { id: Int -> dao.deleteGroupById(id) },
    ),
)
