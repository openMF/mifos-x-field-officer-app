/*
 * Copyright 2024 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.objects.users

import kotlinx.serialization.Serializable
import kpt.core.model.objects.clients.Role

/**
 * A signed-in user.
 *
 * The password, the auth key, the roles and the permissions are sensitive: the record lives only in
 * the encrypted secure settings, and [toString] leaves them out so a log line or a crash report
 * never carries them. Features do not read [roles] or [permissions]; they ask `AccessControl`.
 */
@Serializable
data class User(
    /** The username. */
    val username: String? = null,
    /** The password. */
    val password: String? = null,
    /** The server id of the user. */
    val userId: Long = 0,
    /** The Basic-auth key for the session, base64-encoded. */
    val base64EncodedAuthenticationKey: String? = null,
    /** True once the session is authenticated. */
    val isAuthenticated: Boolean = false,
    /** The server id of the office. */
    val officeId: Long = 0,
    /** The name of the office. */
    val officeName: String? = null,
    /**
     * The server id of the staff (loan officer) this user IS, or null when the user is not linked to
     * a staff record (an admin / supervisor). Login returns it; it scopes the records the user owns
     * (their own clients / groups / centres) — see `SignedInOwner`.
     */
    val staffId: Long? = null,
    /** The user's roles. */
    val roles: List<Role> = emptyList(),
    /** The permission codes the user holds. */
    val permissions: List<String> = emptyList(),
) {
    /** Identifies the user without printing any credential, role or permission. */
    override fun toString(): String =
        "User(username=$username, userId=$userId, isAuthenticated=$isAuthenticated, officeId=$officeId, " +
            "roles=${roles.size}, permissions=${permissions.size})"
}
