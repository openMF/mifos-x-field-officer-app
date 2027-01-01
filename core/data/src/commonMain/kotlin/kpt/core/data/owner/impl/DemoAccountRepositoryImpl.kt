/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.owner.impl

import kotlinx.coroutines.flow.StateFlow
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.data.owner.DemoAccountRepository
import kpt.core.datastore.account.DEMO_ACCOUNT_IDS
import kpt.core.datastore.account.DemoAccountStore

/** Thin adapter over the `Settings`-backed [DemoAccountStore]; the one place a feature reaches it. */
@RepositoryBinding(binds = DemoAccountRepository::class)
class DemoAccountRepositoryImpl(
    private val store: DemoAccountStore,
) : DemoAccountRepository {
    override val accountIds: IntRange = DEMO_ACCOUNT_IDS
    override val accountId: StateFlow<Int> = store.accountId
    override fun select(id: Int) = store.select(id)
}
