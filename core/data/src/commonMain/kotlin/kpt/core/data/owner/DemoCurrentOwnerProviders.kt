/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.owner

import kotlinx.coroutines.flow.map
import kpt.core.base.data.annotation.DataProvider
import kpt.core.base.store.scope.CurrentOwner
import kpt.core.base.store.scope.OwnerScope
import kpt.core.datastore.account.DemoAccountStore
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.StoreReadResponseOrigin

/**
 * The template's [CurrentOwner] — the `owner-scoped-store` showcase's identity half.
 *
 * `CurrentOwner` is a PORT: "whose records" is decided in exactly one place, and every
 * `@StoreProvider(scope = Owner)` store is bound by store-ksp behind an `OwnerScopedStore` that
 * reads it. The template has no login, so its owner is the demo account the Profile tab selects
 * ([DemoAccountStore]); switching the account re-streams every owner-scoped store (Cloud Todo's
 * "My todos") for the new owner, and `StoreCacheManager.clearAll()` purges them on logout.
 *
 * Fail-closed contract: a selected demo account is always a concrete, record-owning principal, so this
 * emits `Data(OwnerScope(id))` and never `OwnerScope(null)` (the whole set). A fork binding a real
 * session emits `Error` whenever the identity cannot be resolved — never a fallback to everyone.
 */
@DataProvider
fun provideCurrentOwner(demoAccounts: DemoAccountStore): CurrentOwner = CurrentOwner {
    demoAccounts.accountId.map { id ->
        StoreReadResponse.Data(OwnerScope(id.toLong()), StoreReadResponseOrigin.SourceOfTruth)
    }
}
