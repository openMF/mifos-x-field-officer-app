/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.savings

import kotlinx.coroutines.flow.map
import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.base.store.infra.StoreFactory
import kpt.core.base.store.scope.CurrentOwner
import kpt.core.base.store.scope.OwnerKey
import kpt.core.base.store.scope.OwnerKeyedStore
import kpt.core.database.savings.dao.SavingsDao
import kpt.core.model.savings.SavingsAccountWithAssociations
import kpt.core.network.mifos.savings.api.SavingsAccountApi
import kpt.core.store.mapping.toEntity
import kpt.core.store.mapping.toModel
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store

/**
 * Store reading the savings account, OWNER-PARTITIONED by account key.
 *
 * [OwnerKeyedStore] folds the signed-in owner (the fork's `CurrentOwner`, by officeId) in beside the
 * [SavingsAccountKey], so Store5 keeps each owner's cached account in its own partition and FAILS
 * CLOSED — a signed-out / unresolved user reads nothing, and a sign-out → sign-in on a shared device
 * never observes the previous owner's cached account. Callers still read
 * `Store<SavingsAccountKey, …>` and pass only the account key; the owner is injected, never passed.
 */
@StoreProvider(id = "savingsAccounts", ttl = "15m")
@CacheKey(
    fn = "forAccount",
    key = "savingsAccounts:{savingsAccountType}:{savingsAccountId}",
    params = ["savingsAccountType:String", "savingsAccountId:Int"],
)
fun provideSavingsAccountStore(
    service: SavingsAccountApi,
    dao: SavingsDao,
    owner: CurrentOwner,
): Store<SavingsAccountKey, SavingsAccountWithAssociations> = OwnerKeyedStore(
    owner = owner,
    byOwner = StoreFactory.createStore(
        fetcher = Fetcher.of { key: OwnerKey<SavingsAccountKey> ->
            service.getSavingsAccountWithAssociations(
                savingsAccountType = key.key.savingsAccountType,
                savingsAccountId = key.key.savingsAccountId,
                association = key.key.associations,
            ).let { account ->
                // A group account has no client: its owner's name is `groupName`, and the summary's header
                // read "Client name unavailable" (device, 2026-10-25). Folded in here so the cached row keeps it.
                account.copy(clientName = account.clientName ?: account.groupName)
            }
        },
        sourceOfTruth = SourceOfTruth.of(
            reader = { key: OwnerKey<SavingsAccountKey> ->
                dao.getSavingsAccountWithAssociations(key.key.savingsAccountId).map { it?.toModel() }
            },
            writer = { _: OwnerKey<SavingsAccountKey>, account: SavingsAccountWithAssociations ->
                dao.insertSavingsAccountWithAssociations(account.toEntity())
            },
            delete = { key: OwnerKey<SavingsAccountKey> ->
                dao.deleteSavingsAccountWithAssociations(key.key.savingsAccountId)
            },
            // What the logout purge (`Store.clear()`) reaches the database through; without it an
            // officer's account balances and transactions outlived the session that loaded them.
            deleteAll = { dao.deleteAllSavingsAccountsWithAssociations() },
        ),
    ),
)
