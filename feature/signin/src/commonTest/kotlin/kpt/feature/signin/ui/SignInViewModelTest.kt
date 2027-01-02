/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.signin.ui

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.dataOrNull
import kpt.core.data.applock.SignOutNotice
import kpt.core.data.auth.AuthCommandRepository
import kpt.core.data.serverconfig.SignInPrefill
import kpt.core.data.testing.ExperimentalDataTestingApi
import kpt.core.data.testing.FakeNetworkMonitor
import kpt.core.data.testing.FakeServerConfigRepository
import kpt.core.domain.validation.CredentialRules
import kpt.core.model.auth.PostAuthenticationRequest
import kpt.core.model.auth.PostAuthenticationResponse
import kpt.core.model.utils.DemoCredentials
import kpt.feature.signin.SignInRoute
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalDataTestingApi::class)
class SignInViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    /** Records whether the server was reached, so local validation can be proven to short-circuit. */
    private class FakeAuth(private val result: MutationResult<PostAuthenticationResponse>) : AuthCommandRepository {
        var calls = 0
        override suspend fun authenticate(
            postAuthenticationRequest: PostAuthenticationRequest,
        ): MutationResult<PostAuthenticationResponse> {
            calls++
            return result
        }

        var resumed = 0
        override suspend fun resumeStoredSession(): MutationResult<Unit> {
            resumed++
            return MutationResult.Applied(Unit, synced = true)
        }

        override suspend fun signOut(clearLocalData: Boolean): MutationResult<Unit> = error("not used by sign-in")

        override suspend fun changePassword(
            newPassword: String,
            repeatPassword: String,
        ): MutationResult<Unit> = error("not used by sign-in")
    }

    private fun signInViewModel(
        auth: AuthCommandRepository,
        network: FakeNetworkMonitor = FakeNetworkMonitor(online = true),
        reason: String? = null,
        prefill: SignInPrefill = SignInPrefill(),
        signOutNotice: SignOutNotice = SignOutNotice(),
    ) = SignInViewModel(
        auth = auth,
        serverConfig = FakeServerConfigRepository(),
        networkMonitor = network,
        prefill = prefill,
        signOutNotice = signOutNotice,
        savedStateHandle = SavedStateHandle(listOfNotNull(reason?.let { SignInRoute.REASON_KEY to it }).toMap()),
    )

    private fun response(authenticated: Boolean) = PostAuthenticationResponse(
        authenticated = authenticated,
        base64EncodedAuthenticationKey = "a2V5",
        userId = 7,
        officeId = 3,
        officeName = "Head Office",
        permissions = listOf("ALL_FUNCTIONS"),
    )

    private fun submitValid(model: SignInViewModel) {
        model.actionChannel.trySend(SignInAction.UsernameChanged("officer"))
        model.actionChannel.trySend(SignInAction.PasswordChanged("password1"))
        model.actionChannel.trySend(SignInAction.Submit)
    }

    @Test
    fun shortUsernameIsRejectedWithoutCallingTheServer() = runTest(dispatcher) {
        val auth = FakeAuth(MutationResult.Applied(response(true), synced = true))
        val model = signInViewModel(auth)
        model.actionChannel.trySend(SignInAction.UsernameChanged("abc"))
        model.actionChannel.trySend(SignInAction.PasswordChanged("longenough"))
        model.actionChannel.trySend(SignInAction.Submit)
        runCurrent()
        assertEquals(SignInError.UsernameTooShort, model.stateFlow.value.error)
        // Validating locally exists to save a round trip the officer may not be able to make.
        assertEquals(0, auth.calls)
    }

    @Test
    fun offlineIsReportedAsOfflineNotAsBadCredentials() = runTest(dispatcher) {
        val model = signInViewModel(FakeAuth(MutationResult.Blocked(BlockReason.OFFLINE)))
        submitValid(model)
        runCurrent()
        // Different problems: one is solved by finding signal, the other by retyping a password.
        assertEquals(SignInError.Offline, model.stateFlow.value.error)
    }

    @Test
    fun authenticatedFalseIsAFailedLoginEvenThoughTheCallSucceeded() = runTest(dispatcher) {
        // Fineract answers 200 with authenticated=false for a bad credential rather than a 4xx,
        // so a successful CALL is not a successful LOGIN.
        val model = signInViewModel(FakeAuth(MutationResult.Applied(response(false), synced = true)))
        submitValid(model)
        runCurrent()
        assertEquals(SignInError.Rejected, model.stateFlow.value.error)
    }

    @Test
    fun successSignalsTheShellAndLeavesPersistenceToTheRepository() = runTest(dispatcher) {
        val model = signInViewModel(FakeAuth(MutationResult.Applied(response(true), synced = true)))
        var loggedIn = false
        val job = launch { model.eventFlow.collect { if (it is SignInEvent.LoggedIn) loggedIn = true } }
        submitValid(model)
        runCurrent()
        assertNull(model.stateFlow.value.error)
        assertTrue(loggedIn)
        // The ViewModel does not write the session: `AuthCommandRepository.authenticate` persists it as the
        // command's local effect (asserted in core/data's AuthCommandRepositoryTest), so the ViewModel takes no
        // session dependency at all.
        job.cancel()
    }

    /**
     * A username of exactly the minimum length must be ACCEPTED.
     *
     * This is the boundary the authored replacement broke. `shortUsernameIsRejectedWithoutCallingTheServer`
     * above uses "abc" — 3 characters, refused by both the original rule (`< 4`) and the invented one
     * (`< 5`), so it passes either way and cannot see the difference. At exactly 4 the two rules
     * disagree: the original app signed such a user in, the rewrite locked them out.
     *
     * Asserted against `CredentialRules.MIN_USERNAME_LENGTH` rather than a literal 4, so the test
     * tracks the rule instead of a number someone can edit to make it pass.
     */
    @Test
    fun aUsernameAtExactlyTheMinimumLengthIsAccepted() = runTest(dispatcher) {
        val auth = FakeAuth(MutationResult.Applied(response(true), synced = true))
        val model = signInViewModel(auth)
        model.actionChannel.trySend(
            SignInAction.UsernameChanged("u".repeat(CredentialRules.MIN_USERNAME_LENGTH)),
        )
        model.actionChannel.trySend(SignInAction.PasswordChanged("longenough"))
        model.actionChannel.trySend(SignInAction.Submit)
        runCurrent()
        assertNull(model.stateFlow.value.error, "a username at the minimum length must not be refused")
        assertEquals(1, auth.calls, "the server should have been called")
    }

    /** One character below the minimum is still refused, and without a server call. */
    @Test
    fun aUsernameOneBelowTheMinimumIsRefusedLocally() = runTest(dispatcher) {
        val auth = FakeAuth(MutationResult.Applied(response(true), synced = true))
        val model = signInViewModel(auth)
        model.actionChannel.trySend(
            SignInAction.UsernameChanged("u".repeat(CredentialRules.MIN_USERNAME_LENGTH - 1)),
        )
        model.actionChannel.trySend(SignInAction.PasswordChanged("longenough"))
        model.actionChannel.trySend(SignInAction.Submit)
        runCurrent()
        assertEquals(SignInError.UsernameTooShort, model.stateFlow.value.error)
        assertEquals(0, auth.calls)
    }

    /** Same boundary for the password, against its own constant. */
    @Test
    fun aPasswordAtExactlyTheMinimumLengthIsAccepted() = runTest(dispatcher) {
        val auth = FakeAuth(MutationResult.Applied(response(true), synced = true))
        val model = signInViewModel(auth)
        model.actionChannel.trySend(SignInAction.UsernameChanged("officer"))
        model.actionChannel.trySend(
            SignInAction.PasswordChanged("p".repeat(CredentialRules.MIN_PASSWORD_LENGTH)),
        )
        model.actionChannel.trySend(SignInAction.Submit)
        runCurrent()
        assertNull(model.stateFlow.value.error)
        assertEquals(1, auth.calls)
    }

    /**
     * The ViewModel must not carry its own copy of the thresholds.
     *
     * The regression existed because it did: a private `MIN_USERNAME = 5` sat beside the original's
     * `< 4`, with nothing relating them. Reading through [CredentialRules] is what makes the two
     * impossible to diverge again.
     */
    @Test
    fun thresholdsComeFromTheSharedRulesNotALocalConstant() = runTest(dispatcher) {
        val auth = FakeAuth(MutationResult.Applied(response(true), synced = true))
        val model = signInViewModel(auth)
        val justBelow = "u".repeat(CredentialRules.MIN_USERNAME_LENGTH - 1)
        val atMinimum = "u".repeat(CredentialRules.MIN_USERNAME_LENGTH)

        model.actionChannel.trySend(SignInAction.UsernameChanged(justBelow))
        model.actionChannel.trySend(SignInAction.PasswordChanged("longenough"))
        model.actionChannel.trySend(SignInAction.Submit)
        runCurrent()
        assertEquals(SignInError.UsernameTooShort, model.stateFlow.value.error)

        model.actionChannel.trySend(SignInAction.UsernameChanged(atMinimum))
        model.actionChannel.trySend(SignInAction.Submit)
        runCurrent()
        assertNull(model.stateFlow.value.error, "the accept/reject edge must sit exactly on the shared constant")
    }

    @Test
    fun anUnreachableServerSaysSoAndDoesNotCountTowardTheLockout() = runTest(dispatcher) {
        // Measured on device 2026-10-25: a server with broken TLS told the officer to check their
        // credentials and burned a lockout attempt per tap.
        class SSLHandshakeException : RuntimeException("connection closed")
        val model = signInViewModel(FakeAuth(MutationResult.Failed(SSLHandshakeException(), rolledBack = false)))
        submitValid(model)
        runCurrent()
        assertEquals(SignInError.Unreachable, model.stateFlow.value.error)
        assertEquals(0, model.stateFlow.value.failedAttempts)
    }

    @Test
    fun aServerRejectionStillCountsTowardTheLockout() = runTest(dispatcher) {
        val rejected = MutationResult.Failed(RuntimeException("HTTP 401 Unauthorized"), rolledBack = false)
        val model = signInViewModel(FakeAuth(rejected))
        submitValid(model)
        runCurrent()
        assertEquals(SignInError.Rejected, model.stateFlow.value.error)
        assertEquals(1, model.stateFlow.value.failedAttempts)
    }

    /** ui.yaml#components.offline_notice — a standing condition, shown on entry, gone when the signal returns. */
    @Test
    fun noConnectionShowsTheOfflineNoticeUntilItReturns() = runTest(dispatcher) {
        val network = FakeNetworkMonitor(online = false)
        val model = signInViewModel(FakeAuth(MutationResult.Applied(response(true), synced = true)), network = network)
        runCurrent()
        assertTrue(model.stateFlow.value.isOffline)

        network.online.value = true
        runCurrent()
        assertFalse(model.stateFlow.value.isOffline)
    }

    /** flow.yaml#signed_out_from_app_lock — say why the officer is here, until they try again. */
    @Test
    fun aSignOutFromTheAppLockIsExplainedUntilTheNextSubmit() = runTest(dispatcher) {
        val model = signInViewModel(
            FakeAuth(MutationResult.Applied(response(false), synced = true)),
            reason = SignInRoute.REASON_APP_LOCK_ATTEMPTS,
        )
        runCurrent()
        assertTrue(model.stateFlow.value.showSignedOutNotice)

        submitValid(model)
        runCurrent()
        assertFalse(model.stateFlow.value.showSignedOutNotice)
    }

    /** The lock's sign-out is followed by the root navigation, which opens sign-in with no reason argument. */
    @Test
    fun theLocksSignOutNoticeIsShownOnceWhenSignInOpensWithoutAReason() = runTest(dispatcher) {
        val notice = SignOutNotice().apply { tooManyAttempts() }
        val auth = FakeAuth(MutationResult.Applied(response(false), synced = true))

        assertTrue(signInViewModel(auth, signOutNotice = notice).stateFlow.value.showSignedOutNotice)
        assertFalse(signInViewModel(auth, signOutNotice = notice).stateFlow.value.showSignedOutNotice)
    }

    @Test
    fun anOrdinaryEntryShowsNoSignedOutNotice() = runTest(dispatcher) {
        val model = signInViewModel(FakeAuth(MutationResult.Applied(response(true), synced = true)))
        runCurrent()
        assertFalse(model.stateFlow.value.showSignedOutNotice)
    }

    /** The form shows where it signs in: tenant over host, from the saved server. */
    @Test
    fun theServerRowNamesTheSavedTenantAndHost() = runTest(dispatcher) {
        val model = signInViewModel(FakeAuth(MutationResult.Applied(response(true), synced = true)))
        runCurrent()
        val config = model.server.state.first { it is ScreenState.Content }.dataOrNull
        assertTrue(config?.tenant?.isNotBlank() == true)
        assertTrue(config?.endPoint?.isNotBlank() == true)
    }

    /** D2a "Try as {role}": the published demo sign-in fills the form once, then is gone. */
    @Test
    fun aTryAsOfferFillsTheFormOnceAndIsCleared() = runTest(dispatcher) {
        val prefill = SignInPrefill()
        val model = signInViewModel(FakeAuth(MutationResult.Applied(response(true), synced = true)), prefill = prefill)
        runCurrent()

        prefill.offer(DemoCredentials(role = "Field officer", username = "fieldofficer", password = "password1"))
        runCurrent()
        assertEquals("fieldofficer", model.stateFlow.value.username)
        assertEquals("password1", model.stateFlow.value.password)
        assertNull(prefill.pending.value, "taken once — a published password is not kept around")
    }
}
