/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.datatable

import kotlinx.coroutines.flow.map
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.infra.StoreFactory
import kpt.core.database.datatable.dao.EntityDatatableCheckDao
import kpt.core.model.datatable.EntityDatatableCheck
import kpt.core.network.mifos.datatable.api.DataTableApi
import kpt.core.network.mifos.datatable.mapper.toDomain
import kpt.core.store.mapping.toEntity
import kpt.core.store.mapping.toModel
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store

/**
 * The tenant's entity-datatable checks — the global list that decides which `m_loan` datatables a
 * loan application must show for a chosen product.
 *
 * Keyed by [Unit]: one list for the whole tenant, cached offline so a loan can still be started with
 * the right datatables out of signal. `loans/template` omits these, so without this store the
 * product filter would have no offline input (the web-app's `getEntityDataTableChecks`).
 */
@StoreProvider(id = "entityDatatableChecks", ttl = "24h")
@CacheKey(name = "KEY", key = "entityDatatableChecks")
fun provideEntityDatatableChecksStore(
    service: DataTableApi,
    dao: EntityDatatableCheckDao,
): Store<Unit, List<EntityDatatableCheck>> = StoreFactory.createStore(
    fetcher = Fetcher.of { _: Unit ->
        service.getEntityDatatableChecks().pageItems.map { it.toDomain() }
    },
    sourceOfTruth = SourceOfTruth.of(
        reader = { _: Unit -> dao.observeAll().map { rows -> rows.map { it.toModel() } } },
        writer = { _: Unit, checks: List<EntityDatatableCheck> -> dao.replaceAll(checks.map { it.toEntity() }) },
        delete = { _: Unit -> dao.deleteAll() },
        // What the logout purge (`Store.clear()`) calls — without it the purge clears the in-memory
        // cache and leaves every row in the database.
        deleteAll = { dao.deleteAll() },
    ),
)
