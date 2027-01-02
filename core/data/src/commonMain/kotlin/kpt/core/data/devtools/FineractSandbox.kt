/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.devtools

/** What signing in to the Fineract sandbox produced. */
sealed interface FineractSignIn {
    /**
     * The sandbox accepted the credentials and the first authenticated read succeeded with the runtime
     * `Authorization` header — the end-to-end proof.
     *
     * @property username the user the sandbox echoed back
     * @property officeName the user's office, the first authenticated field worth showing
     * @property officeCount how many offices the authenticated `GET offices` returned
     */
    data class SignedIn(val username: String, val officeName: String?, val officeCount: Int) : FineractSignIn

    /**
     * The sandbox refused, or the authenticated read failed afterwards.
     *
     * @property message what went wrong, for the developer reading the screen
     */
    data class Rejected(val message: String) : FineractSignIn
}

/**
 * The auth-header showcase (KMPPT-128): sign in to the public Fineract sandbox, store the credential where
 * the network layer's `AuthTokenSource` reads it, and prove the runtime `Authorization` header reached
 * the server with the smallest authenticated call. The developer tools screen in Settings is its home.
 */
interface FineractSandbox {
    /** Authenticates, stores the returned key as the app's auth token, then reads the offices. */
    suspend fun signIn(username: String, password: String): FineractSignIn

    /** Clears the stored token; the next authenticated call goes out without a header again. */
    suspend fun signOut()
}
