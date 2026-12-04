/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.objects.users

import kpt.core.model.objects.clients.Role
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserTest {

    private val user = User(
        username = "officer",
        password = "s3cret!",
        userId = 7,
        base64EncodedAuthenticationKey = "b2ZmaWNlcjpzM2NyZXQh",
        isAuthenticated = true,
        officeName = "Head Office",
        roles = listOf(Role(id = 12, name = "OFICIAL DE CAMPO")),
        permissions = listOf("APPROVE_LOAN", "READ_CLIENT"),
    )

    @Test
    fun printingAUserRevealsNoCredentialRoleOrPermission() {
        // A stray log line or a crash report must not carry the session's secrets.
        val printed = user.toString()
        listOf("s3cret!", "b2ZmaWNlcjpzM2NyZXQh", "OFICIAL DE CAMPO", "APPROVE_LOAN", "READ_CLIENT").forEach {
            assertFalse(it in printed, "toString() leaked $it")
        }
    }

    @Test
    fun printingAUserStillIdentifiesIt() {
        val printed = user.toString()
        assertTrue("officer" in printed && "7" in printed)
    }
}
