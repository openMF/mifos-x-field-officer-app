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

import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import kpt.core.base.store.scope.OwnerScope
import kpt.core.datastore.account.DemoAccountStore
import org.mobilenativefoundation.store.store5.StoreReadResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The demo [kpt.core.base.store.scope.CurrentOwner]: the selected account IS the owner, re-emitted on change. */
class DemoCurrentOwnerProvidersTest {

    private class FakeDemoAccountStore(initial: Int) : DemoAccountStore {
        private val state = MutableStateFlow(initial)
        override val accountId: StateFlow<Int> = state.asStateFlow()
        override fun select(id: Int) {
            state.value = id
        }
    }

    @Test
    fun resolvesTheSelectedAccountAndFollowsASwitch() = runTest {
        val accounts = FakeDemoAccountStore(initial = 1)
        val owner = provideCurrentOwner(accounts)

        owner.scope().test {
            assertEquals(OwnerScope(1L), assertIs<StoreReadResponse.Data<OwnerScope>>(awaitItem()).value)

            accounts.select(3)
            assertEquals(OwnerScope(3L), assertIs<StoreReadResponse.Data<OwnerScope>>(awaitItem()).value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun neverEmitsTheUnscopedWholeSet() = runTest {
        // OwnerScope(null) means "everyone" and is reserved for a verified office/admin principal —
        // a demo account is always a concrete owner.
        val owner = provideCurrentOwner(FakeDemoAccountStore(initial = 2))
        owner.scope().test {
            val scope = assertIs<StoreReadResponse.Data<OwnerScope>>(awaitItem()).value
            assertEquals(2L, scope.ownerId)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
