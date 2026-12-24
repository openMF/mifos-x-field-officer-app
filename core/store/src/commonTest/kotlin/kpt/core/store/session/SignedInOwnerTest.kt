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

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kpt.core.base.store.scope.OwnerScope
import kpt.core.model.objects.users.User
import org.mobilenativefoundation.store.store5.StoreReadResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [SignedInOwner] names whose records the signed-in user sees — the user's **office**, the dimension
 * Fineract actually data-scopes a field officer by. It returns their office when signed in, the
 * unscoped principal when no office resolves, and — fail-closed — an error when the session can't be
 * resolved.
 */
class SignedInOwnerTest {

    private fun ownerFor(user: User) = SignedInOwner { flowOf(user) }

    @Test
    fun aSignedInUserScopesToTheirOffice() = runTest {
        // staffId is NOT the roster axis — the office is. staffId stays null here to prove it is ignored.
        val scope = ownerFor(User(userId = 10, officeId = 3, staffId = null)).scope().first()
        assertTrue(scope is StoreReadResponse.Data, "expected Data, was $scope")
        assertEquals(OwnerScope(3), scope.value)
    }

    @Test
    fun aUserWithNoResolvableOfficeIsUnscoped() = runTest {
        // officeId 0 → the legitimate unscoped principal → OwnerScope(null) (server-scoped set as-is).
        val scope = ownerFor(User(userId = 10, officeId = 0)).scope().first()
        assertTrue(scope is StoreReadResponse.Data, "expected Data, was $scope")
        assertEquals(OwnerScope(null), scope.value)
    }

    @Test
    fun anEmptySessionFailsClosed() = runTest {
        // Sign-out re-emits an empty user (userId 0). It must error, not resolve to "see all".
        val scope = ownerFor(User()).scope().first()
        assertTrue(scope is StoreReadResponse.Error, "signed-out must error, not resolve; was $scope")
    }
}
