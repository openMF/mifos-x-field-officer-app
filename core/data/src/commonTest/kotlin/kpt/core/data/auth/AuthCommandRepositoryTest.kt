/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.auth

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.test.runTest
import kpt.core.base.common.manager.DispatcherManager
import kpt.core.base.network.AccessPoint
import kpt.core.base.network.AccessPointKind
import kpt.core.base.network.AccessPointRegistry
import kpt.core.base.network.HeaderSpec
import kpt.core.base.network.NetworkConfigRepository
import kpt.core.base.store.infra.StoreCacheManager
import kpt.core.base.store.mutation.MutationResult
import kpt.core.data.testVault
import kpt.core.data.auth.impl.AuthCommandRepositoryImpl
import kpt.core.data.infra.testMutationGateway
import kpt.core.datastore.prefs.ForkPreferencesRepositoryImpl
import kpt.core.datastore.prefs.UserPreferencesRepositoryImpl
import kpt.core.model.auth.ChangePasswordRequest
import kpt.core.model.auth.PostAuthenticationRequest
import kpt.core.model.auth.PostAuthenticationResponse
import kpt.core.model.shared.RoleData
import kpt.core.network.mifos.auth.api.AuthApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Sign-in writes the session into `core/datastore` as the command's own local effect — the REAL
 * preferences over in-memory settings, so what is asserted is what the app persists.
 *
 * These assertions moved here from `SignInViewModelTest` when the write moved out of the ViewModel.
 */
class AuthCommandRepositoryTest {

    private val dispatchers = object : DispatcherManager {
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val main: MainCoroutineDispatcher = Dispatchers.Main
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        override val appScope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined)
    }

    private val preferences = run {
        val plain = MapSettings()
        val secure = MapSettings()
        ForkPreferencesRepositoryImpl(
            delegate = UserPreferencesRepositoryImpl(plain, secure, dispatchers, testVault(secure)),
            plainSettings = plain,
            secureSettings = secure,
            dispatcher = dispatchers,
        )
    }

    // Password changes the fake server received, what it answers them with, and the passwords it
    // refuses at sign-in — enough to script the change → re-sign-in sequence.
    private val passwordChanges = mutableListOf<Pair<Long, ChangePasswordRequest>>()
    private var passwordChangeError: Throwable? = null
    private val refusedPasswords = mutableSetOf<String>()
    private var signInError: Throwable? = null

    private fun api(authenticated: Boolean) = object : AuthApi {
        override suspend fun authenticate(postAuthenticationRequest: PostAuthenticationRequest) =
            signInError?.let { throw it } ?: PostAuthenticationResponse(
                authenticated = authenticated && postAuthenticationRequest.password !in refusedPasswords,
                username = postAuthenticationRequest.username,
                userId = 7,
                // The key depends on the password, as Fineract's Basic key does.
                base64EncodedAuthenticationKey =
                if (postAuthenticationRequest.password == request.password) {
                    "a2V5"
                } else {
                    "key-${postAuthenticationRequest.password}"
                },
                officeId = 1,
                officeName = "Head Office",
                roles = listOf(RoleData(id = 12, name = "Field officer")),
                permissions = listOf("READ_LOAN", "CREATE_CLIENT"),
            )

        override suspend fun changePassword(userId: Long, request: ChangePasswordRequest) {
            passwordChangeError?.let { throw it }
            passwordChanges += userId to request
        }
    }

    // Records what sign-out purged. The real one clears every registered store through its
    // SourceOfTruth `deleteAll` — that half is store-level and covered by each store's DAO tests.
    private class FakeCacheManager(private val fail: Boolean = false) : StoreCacheManager {
        var cleared = 0
        override suspend fun clearAll() {
            if (fail) error("disk full")
            cleared++
        }
        override suspend fun pruneExpiredDrafts(maxAgeMs: Long) = Unit
    }

    private val cache = FakeCacheManager()

    private fun repository(
        authenticated: Boolean = true,
        online: Boolean = true,
        cacheManager: StoreCacheManager = cache,
    ) =
        AuthCommandRepositoryImpl(
            api(authenticated),
            testMutationGateway(isOnline = online),
            preferences,
            cacheManager,
            servers,
        )

    // The server the app talks to: one main access point, switched with `servers.update(...)`.
    private val servers = NetworkConfigRepository(
        AccessPointRegistry(
            listOf(
                AccessPoint(
                    id = "mifos",
                    kind = AccessPointKind.REST,
                    baseUrl = "https://apis.mifos.community/",
                    loggableHost = "apis.mifos.community",
                    headers = listOf(HeaderSpec(name = "Fineract-Platform-TenantId", value = "mifos-bank-1")),
                    isMain = true,
                ),
            ),
        ),
    )

    private val request = PostAuthenticationRequest(username = "officer", password = "s3cret!")

    @Test
    fun signingInAsSomeoneElseClearsTheDataThePreviousOfficerLeftOnTheDevice() = runTest {
        // A rejected session signs out but KEEPS local data (same officer, unsynced work). The next sign-in
        // decides: the same officer on the same server keeps it; anyone else must never see it.
        repository().authenticate(request)
        assertEquals(0, cache.cleared, "the first sign-in on a clean device has nothing to clear")
        repository().authenticate(request)
        assertEquals(0, cache.cleared, "the same officer on the same server keeps their data")
        repository().authenticate(request.copy(username = "supervisor"))
        assertEquals(1, cache.cleared, "a different user must not see the previous officer's clients")
    }

    @Test
    fun theSameUsernameOnAnotherServerIsSomeoneElse() = runTest {
        repository().authenticate(request)
        servers.update("mifos", baseUrl = "https://sandbox.mifos.community/")
        repository().authenticate(request)
        assertEquals(1, cache.cleared, "another server's records never mix with this one's")
    }

    @Test
    fun aRefusedSignInClearsNothing() = runTest {
        repository().authenticate(request)
        repository(authenticated = false).authenticate(request.copy(username = "intruder"))
        assertEquals(0, cache.cleared)
    }

    @Test
    fun aGrantedSignInIsPersistedWhenTheCommandReturns() = runTest {
        assertIs<MutationResult.Applied<PostAuthenticationResponse>>(repository().authenticate(request))

        val user = preferences.fineractUser.value
        assertEquals("officer", user.username)
        assertEquals("a2V5", user.base64EncodedAuthenticationKey)
        assertTrue(user.isAuthenticated)
        // The token the network layer reads is the RAW credential, not a pre-formatted header —
        // a stored "Basic …" produced `Authorization: Basic Basic <token>` and 401'd every call.
        assertEquals("a2V5", preferences.authToken)
    }

    @Test
    fun theRawPasswordIsNeverPersisted() = runTest {
        // Cited as the lock in the original port's comment, but it never existed until now.
        repository().authenticate(request)
        assertNull(preferences.fineractUser.value.password)
    }

    @Test
    fun theRolesAndPermissionsOfTheSignInAreKept() = runTest {
        // Roles used to be parsed and then dropped here, leaving `User.roles` always empty.
        repository().authenticate(request)

        val user = preferences.fineractUser.value
        assertEquals(listOf(12 to "Field officer"), user.roles.map { it.id to it.name })
        assertEquals(listOf("READ_LOAN", "CREATE_CLIENT"), user.permissions)
    }

    @Test
    fun aRefusedCredentialPersistsNoSession() = runTest {
        // Fineract answers 200 with authenticated=false for a bad credential.
        repository(authenticated = false).authenticate(request)
        assertFalse(preferences.fineractUser.value.isAuthenticated)
        assertNull(preferences.fineractUser.value.base64EncodedAuthenticationKey)
    }

    @Test
    fun offlineSignInIsBlockedAndPersistsNothing() = runTest {
        assertIs<MutationResult.Blocked>(repository(online = false).authenticate(request))
        assertNull(preferences.fineractUser.value.base64EncodedAuthenticationKey)
    }

    @Test
    fun resumingTheStoredSessionMarksItAuthenticated() = runTest {
        repository().authenticate(request)
        preferences.updateFineractUser(preferences.fineractUser.value.copy(isAuthenticated = false))

        repository().resumeStoredSession()

        assertTrue(preferences.fineractUser.value.isAuthenticated)
        assertEquals("a2V5", preferences.fineractUser.value.base64EncodedAuthenticationKey)
    }

    // ---- sign-out ----

    @Test
    fun signOutClearsBothHalvesOfTheSession() = runTest {
        // `RootNavViewModel` gates on the framework's `isAuthenticated`; clearing only the Fineract
        // half would leave the shell believing the officer is signed in.
        repository().authenticate(request)

        assertIs<MutationResult.Applied<Unit>>(repository().signOut(clearLocalData = false))

        assertNull(preferences.fineractUser.value.base64EncodedAuthenticationKey)
        assertFalse(preferences.userData.value.isAuthenticated)
    }

    @Test
    fun signOutOnlyKeepsTheData() = runTest {
        repository().signOut(clearLocalData = false)
        assertEquals(0, cache.cleared)
    }

    @Test
    fun signOutAndClearPurgesEveryStore() = runTest {
        repository().signOut(clearLocalData = true)
        assertEquals(1, cache.cleared)
    }

    @Test
    fun signOutNeedsNoNetwork() = runTest {
        // An officer who cannot sign out without signal is stranded.
        repository().authenticate(request)
        assertIs<MutationResult.Applied<Unit>>(repository(online = false).signOut(clearLocalData = true))
        assertNull(preferences.fineractUser.value.base64EncodedAuthenticationKey)
    }

    @Test
    fun aFailedPurgeLeavesTheOfficerSignedIn() = runTest {
        // Data first, then the session: never "signed out, but the data you asked to remove is
        // still here".
        repository().authenticate(request)

        val result = repository(cacheManager = FakeCacheManager(fail = true)).signOut(clearLocalData = true)

        assertIs<MutationResult.Failed>(result)
        assertEquals("a2V5", preferences.fineractUser.value.base64EncodedAuthenticationKey)
    }

    // ---- change password ----

    private val newPassword = "Field#Office2026"

    @Test
    fun aChangedPasswordSignsInAgainSoTheSessionKeyIsTheNewOne() = runTest {
        repository().authenticate(request)

        assertIs<MutationResult.Applied<Unit>>(repository().changePassword(newPassword, newPassword))

        assertEquals(listOf(7L to ChangePasswordRequest(newPassword, newPassword)), passwordChanges)
        // The old key was derived from the old password; every later request would 401 with it.
        assertEquals("key-$newPassword", preferences.fineractUser.value.base64EncodedAuthenticationKey)
        assertTrue(preferences.fineractUser.value.isAuthenticated)
        assertNull(preferences.fineractUser.value.password)
    }

    @Test
    fun aRefusedPasswordKeepsTheOldSessionAndDoesNotSignInAgain() = runTest {
        repository().authenticate(request)
        passwordChangeError = IllegalStateException("400 Validation errors exist.")

        assertIs<MutationResult.Failed>(repository().changePassword("abc", "abc"))

        assertEquals("a2V5", preferences.fineractUser.value.base64EncodedAuthenticationKey)
        assertTrue(preferences.fineractUser.value.isAuthenticated)
    }

    @Test
    fun changingThePasswordNeedsTheNetwork() = runTest {
        repository().authenticate(request)
        assertIs<MutationResult.Blocked>(repository(online = false).changePassword(newPassword, newPassword))
        assertTrue(passwordChanges.isEmpty())
    }

    @Test
    fun ifSigningInWithTheNewPasswordFailsTheSessionEndsButTheDataStays() = runTest {
        repository().authenticate(request)
        refusedPasswords += newPassword

        val result = repository().changePassword(newPassword, newPassword)

        assertIs<PasswordChangedSignInFailed>(assertIs<MutationResult.Failed>(result).cause)
        assertFalse(preferences.fineractUser.value.isAuthenticated)
        assertEquals(0, cache.cleared)
    }

    @Test
    fun aSignInThatCannotReachTheServerAfterTheChangeAlsoEndsTheSession() = runTest {
        repository().authenticate(request)
        // The change landed, then the connection dropped: the stored key is the OLD password's.
        signInError = IllegalStateException("connection reset")

        val result = repository().changePassword(newPassword, newPassword)

        assertEquals(listOf(7L to ChangePasswordRequest(newPassword, newPassword)), passwordChanges)
        val failure = assertIs<PasswordChangedSignInFailed>(assertIs<MutationResult.Failed>(result).cause)
        assertEquals("connection reset", failure.cause?.message)
        assertFalse(preferences.fineractUser.value.isAuthenticated)
        assertEquals(0, cache.cleared)
    }
}
