/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.loan

import kotlinx.coroutines.flow.map
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.infra.StoreFactory
import kpt.core.base.store.scope.CurrentOwner
import kpt.core.base.store.scope.OwnerKey
import kpt.core.base.store.scope.OwnerKeyedStore
import kpt.core.database.loan.dao.LoanDao
import kpt.core.model.objects.account.loan.loanWithAssociations.LoanWithAssociations
import kpt.core.network.mifos.loan.api.LoanApi
import kpt.core.network.mifos.loan.dto.LoanWithAssociationsDto
import kpt.core.network.mifos.loan.mapper.toDomain
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store

/**
 * The one place the loan's three representations meet: the wire DTO (175 fields), the Room entity
 * (56 — the subset worth persisting) and the domain model the UI reads. The fetcher lands the DTO,
 * the writer narrows it to the entity, and the reader widens the entity back to the domain, so no
 * caller ever sees a `*Dto` or a `*Entity`.
 *
 * OWNER-PARTITIONED by loan id: [OwnerKeyedStore] folds the signed-in owner (the fork's `CurrentOwner`,
 * by officeId) in beside the loan id, so Store5 keeps each owner's cached loan in its own partition
 * and FAILS CLOSED — a signed-out / unresolved user reads nothing, and a sign-out → sign-in on a
 * shared device never observes the previous owner's cached loan. Callers still read
 * `Store<Int, LoanWithAssociations>` and pass only the loan id; the owner is injected, never passed.
 */
@StoreProvider(id = "loans", ttl = "15m")
@CacheKey(fn = "byId", key = "loan:{loanId}", params = ["loanId:Int"])
fun provideLoanStore(
    service: LoanApi,
    dao: LoanDao,
    owner: CurrentOwner,
): Store<Int, LoanWithAssociations> = OwnerKeyedStore(
    owner = owner,
    byOwner = StoreFactory.createStore(
        fetcher = Fetcher.of { key: OwnerKey<Int> -> service.getLoanByIdWithAllAssociations(key.key) },
        sourceOfTruth = SourceOfTruth.of(
            reader = { key: OwnerKey<Int> ->
                dao.getLoanById(key.key).map { row -> row?.let(LoanAccountMapper::mapFromEntity) }
            },
            writer = { _: OwnerKey<Int>, dto: LoanWithAssociationsDto ->
                dao.saveLoanWithAssociations(LoanAccountMapper.mapToEntity(dto.toDomain()))
            },
            delete = { key: OwnerKey<Int> -> dao.deleteLoanById(key.key) },
            // The logout purge (`Store.clear()` → OwnerKeyedStore.clear → byOwner.clear) reaches the
            // database only through this; without it a signed-out officer's loans stayed in the table.
            deleteAll = { dao.deleteAllLoans() },
        ),
    ),
)
