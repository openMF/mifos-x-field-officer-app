/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.devtools.impl

import kotlinx.coroutines.CancellationException
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.data.devtools.FineractSandbox
import kpt.core.data.devtools.FineractSignIn
import kpt.core.datastore.prefs.UserPreferencesRepository

/**
 * [FineractSandbox] over the generated [FineractApi] binding (`@ApiBinding("fineract")`, `auth: basic`
 * in app-profile). Sign-in writes the returned key through [UserPreferencesRepository.setAuthToken]; the
 * `AuthHeaderBridge` formats it as `Basic <key>` into the runtime header store, so the `offices()` call
 * that follows is the proof the header pipeline works with no client rebuild in between.
 */
@RepositoryBinding(binds = FineractSandbox::class)
class SandboxFineractSession(
    private val api: FineractApi,
    private val preferences: UserPreferencesRepository,
) : FineractSandbox {

    override suspend fun signIn(username: String, password: String): FineractSignIn = runCatching {
        val auth = api.authenticate(mapOf("username" to username, "password" to password))
        val key = auth.base64EncodedAuthenticationKey
        if (!auth.authenticated || key.isNullOrBlank()) return FineractSignIn.Rejected(NOT_AUTHENTICATED)
        preferences.setAuthToken(key)
        val offices = api.offices()
        FineractSignIn.SignedIn(
            username = auth.username ?: username,
            officeName = auth.officeName,
            officeCount = offices.size,
        )
    }.getOrElse { e ->
        // Cancellation must propagate; everything else (a 401 from expectSuccess, a parse failure, no
        // network) is what the developer reading the screen wants to see as text, not a crash.
        if (e is CancellationException) throw e
        FineractSignIn.Rejected(e.message ?: e::class.simpleName.orEmpty())
    }

    override suspend fun signOut() {
        preferences.setAuthToken(null)
    }

    private companion object {
        const val NOT_AUTHENTICATED = "Sandbox did not authenticate the credentials"
    }
}
