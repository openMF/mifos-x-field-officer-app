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
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.error.ErrorCategory
import kpt.core.base.store.error.categorize
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.applock.SignOutNotice
import kpt.core.data.auth.AuthCommandRepository
import kpt.core.data.serverconfig.ServerConfigRepository
import kpt.core.data.serverconfig.SignInPrefill
import kpt.core.domain.validation.CredentialRules
import kpt.core.domain.validation.ValidationResult
import kpt.core.model.auth.PostAuthenticationRequest
import kpt.core.model.auth.PostAuthenticationResponse
import kpt.core.model.utils.ServerConfig
import kpt.feature.signin.SignInRoute

/**
 * Sign-in against the configured Fineract instance.
 *
 * Authentication is the one write that CANNOT be optimistic — there is no local credential store to
 * check against, so [AuthCommandRepository] runs it `OnlineRequired` and an offline attempt comes
 * back [MutationResult.Blocked]. That is surfaced as its own message rather than a generic failure:
 * "wrong password" and "no signal" are different problems and a field officer acts on them
 * differently.
 */
class SignInViewModel(
    private val auth: AuthCommandRepository,
    private val serverConfig: ServerConfigRepository,
    private val networkMonitor: NetworkMonitor,
    private val prefill: SignInPrefill,
    signOutNotice: SignOutNotice,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<SignInState, SignInEvent, SignInAction>(
    SignInState(
        // flow.yaml#signed_out_from_app_lock: the app lock signed the officer out after 5 wrong passcodes. Say why,
        // until they try again (FR-LOCK-04). The lock hands the reason over in SignOutNotice — the root navigation
        // opens this screen by itself when the session ends — and a route argument still works.
        showSignedOutNotice = signOutNotice.take() ||
            savedStateHandle.get<String>(SignInRoute.REASON_KEY) == SignInRoute.REASON_APP_LOCK_ATTEMPTS,
    ),
) {

    init {
        // The Server row states WHERE this sign-in goes. Collected rather than read once: a user who leaves for the
        // server-config screen and comes back must see the value they just saved, not the one captured when this
        // screen was first composed. Read through the store-backed repository stream, never `core/datastore`.
        viewModelScope.launch {
            serverConfig.serverConfigStream(viewModelScope).state
                .filterIsInstance<ScreenState.Content<ServerConfig>>()
                .collect { content ->
                    mutableStateFlow.value = state.copy(
                        instanceHost = content.data.endPoint,
                        instanceTenant = content.data.tenant,
                    )
                }
        }

        // ui.yaml#components.offline_notice: a first sign-in needs the server, so no connection is a standing
        // condition shown on entry — not an error after a failed submit. A signed-in officer never sees this screen
        // (the app lock works offline), so offline here always means "cannot sign in yet".
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online -> mutableStateFlow.value = state.copy(isOffline = !online) }
        }

        // D2a "Try as {role}": server configuration hands over a published demo sign-in. Observed, not read once —
        // this ViewModel is already alive under server configuration on the back stack when the officer returns.
        viewModelScope.launch {
            prefill.pending.filterNotNull().collect {
                val offered = prefill.take() ?: return@collect
                mutableStateFlow.value =
                    state.copy(username = offered.username, password = offered.password, error = null)
            }
        }
    }

    override fun handleAction(action: SignInAction) {
        when (action) {
            is SignInAction.UsernameChanged ->
                mutableStateFlow.value = state.copy(username = action.value, error = null)

            is SignInAction.PasswordChanged ->
                mutableStateFlow.value = state.copy(password = action.value, error = null)

            SignInAction.Submit -> submit()
        }
    }

    private fun submit() {
        // Disabled in the UI too, but guarded here as well: the ViewModel owns the invariant, and a
        // programmatic dispatch must not slip past a control's disabled state.
        if (state.isLockedOut) return
        val username = state.username.trim()
        val password = state.password
        // Validated here rather than on the server: a round trip to be told the field is too short
        // is a round trip a field officer often cannot afford.
        val validation = validate(username, password)
        if (validation != null) {
            mutableStateFlow.value = state.copy(error = validation)
            return
        }
        mutableStateFlow.value = state.copy(isSubmitting = true, error = null, showSignedOutNotice = false)
        viewModelScope.launch {
            when (val result = auth.authenticate(PostAuthenticationRequest(username = username, password = password))) {
                is MutationResult.Applied -> onAuthenticated(result.value)
                is MutationResult.Blocked ->
                    fail(if (result.reason == BlockReason.OFFLINE) SignInError.Offline else SignInError.Rejected)
                is MutationResult.Failed -> {
                    // The cause was being DISCARDED. A sign-in that fails for a transport reason —
                    // a wrong base path, a serialization mismatch, a TLS error — looks identical on
                    // screen to a wrong password, and with nothing in the log there is no way to
                    // tell them apart from a device. Diagnosing the 2026-10-01 "Login failed"
                    // (a 404 from a wrong `base_path`) took a packet-level probe for exactly this
                    // reason. The message the user sees is unchanged.
                    Logger.e(tag = TAG, throwable = result.cause) { "authenticate failed" }
                    // Only the SERVER saying no is a credential failure. A server that could not be
                    // reached (TLS down, DNS, refused) must say so — and must NOT count toward the
                    // lockout, or a bad server choice locks the officer out with the right password.
                    when (categorize(result.cause)) {
                        ErrorCategory.Auth, is ErrorCategory.ClientError -> fail(SignInError.Rejected)
                        else -> fail(SignInError.Unreachable, countsTowardLockout = false)
                    }
                }
                is MutationResult.Conflicted -> fail(SignInError.Rejected)
            }
        }
    }

    /**
     * Fineract answers 200 with `authenticated = false` for a bad credential rather than a 4xx, so
     * a successful CALL is not a successful LOGIN — the flag has to be checked explicitly.
     */
    private fun onAuthenticated(response: PostAuthenticationResponse) {
        if (response.authenticated != true) {
            fail(SignInError.Rejected)
            return
        }
        // The session is already persisted — `AuthCommandRepository.authenticate` writes it as the
        // command's local effect (and never the password; see `toSessionUser`).
        // A success clears the counter. Lockout throttles CONSECUTIVE failures; a user who gets it
        // right on the fourth try should not stay one mistake from being locked out.
        mutableStateFlow.value = state.copy(isSubmitting = false, failedAttempts = 0, isLockedOut = false)
        sendEvent(SignInEvent.LoggedIn)
    }

    /**
     * A failure that reached the server (or failed to) counts toward lockout. A LOCAL validation
     * failure does NOT: mistyping a short password is not an authentication attempt, and counting
     * it would lock a user out without a single credential ever being checked.
     */
    private fun fail(error: SignInError, countsTowardLockout: Boolean = true) {
        val attempts = if (countsTowardLockout) state.failedAttempts + 1 else state.failedAttempts
        val locked = attempts >= LOCK_AFTER_ATTEMPTS
        mutableStateFlow.value = state.copy(
            isSubmitting = false,
            error = if (locked) SignInError.LockedOut else error,
            failedAttempts = attempts,
            isLockedOut = locked,
        )
    }

    /**
     * Credential rules come from [CredentialRules], never from a local constant.
     *
     * This ViewModel previously declared its own `MIN_USERNAME = 5` while the original app's
     * `UsernameValidationUseCase` rejected `length < 4` (`897ffdac1`). Nothing related the two, so a
     * four-character username that signed in on the original was refused here — a regression
     * introduced by re-authoring the screen rather than porting it, and then baked into the
     * user-facing copy ("at least 5 characters"). Reading through the shared rules is what makes the
     * thresholds impossible to diverge again.
     */
    internal companion object {
        const val TAG = "SignInViewModel"

        /**
         * Mirrors `core-base/security/SecurityPolicy.lockAfterFailedAttempts` (default 5). Named
         * here rather than hardcoded inline so the relationship is greppable; when the policy
         * becomes DI-injected this constant is the single place to replace.
         */
        const val LOCK_AFTER_ATTEMPTS = 5
    }

    private fun validate(username: String, password: String): SignInError? = when {
        CredentialRules.username(username) is ValidationResult.Invalid -> SignInError.UsernameTooShort
        CredentialRules.password(password) is ValidationResult.Invalid -> SignInError.PasswordTooShort
        else -> null
    }
}

/**
 * What the sign-in screen shows: the typed credentials, the server, lockout progress and the standing notices.
 */
data class SignInState(
    /** The username as typed. */
    val username: String = "",
    /** The password as typed; never persisted. */
    val password: String = "",
    /** True while the sign-in request is in flight. */
    val isSubmitting: Boolean = false,
    /** Why the last attempt failed; null when it has not failed. */
    val error: SignInError? = null,
    /**
     * The instance this sign-in will authenticate against, shown BEFORE the user types — the Server row's subtitle.
     *
     * This is the screen's answer to the 2026-10-01 incident: every call 404'd against a wrong base path, sign-in
     * reported a credential failure, and diagnosing it needed a packet-level probe — precisely because the screen
     * displayed nothing about where it was connecting.
     */
    val instanceHost: String = "",
    /** The tenant of the server being signed in to — the Server row's title. */
    val instanceTenant: String = "",

    /**
     * Consecutive failed credential attempts, and whether sign-in is currently paused.
     *
     * Counted here rather than through `core-base/security/FailedAttemptTracker` on purpose: that component bundles
     * count + lock with an irreversible `SecureWiper` data wipe once failures reach
     * `SecurityPolicy.wipeAfterFailedAttempts` (default 10). Throttling a login screen should not silently arm data
     * destruction, so the threshold is taken from the shipped policy while the wipe path is deliberately not wired.
     */
    val failedAttempts: Int = 0,
    /** True once the failure limit is reached and sign-in is paused. */
    val isLockedOut: Boolean = false,

    /** No connection: a first sign-in on this device cannot happen yet (`offline_notice`). */
    val isOffline: Boolean = false,
    /** Arrived from the app lock after 5 wrong passcodes; cleared by the next submit (`signed_out_notice`). */
    val showSignedOutNotice: Boolean = false,
) {
    /** How many attempts remain before sign-in pauses. Drives the warn-before-lock line. */
    val attemptsRemaining: Int get() = (SignInViewModel.LOCK_AFTER_ATTEMPTS - failedAttempts).coerceAtLeast(0)

    /** Warn only as the limit approaches; a counter shown from attempt one is noise. */
    val isApproachingLockout: Boolean get() = !isLockedOut && failedAttempts > 0 && attemptsRemaining <= 2
}

/** Distinct causes, because the officer's next step differs for each. */
enum class SignInError {
    /** The username is shorter than the minimum length. */
    UsernameTooShort,

    /** The password is shorter than the minimum length. */
    PasswordTooShort,

    /** The server rejected the credentials. */
    Rejected,

    /** The device has no network. */
    Offline,

    /** The server could not be reached (DNS, timeout, TLS). */
    Unreachable,

    /** Too many failed attempts; sign-in is paused. */
    LockedOut,
}

/** What the officer did on the sign-in screen. */
sealed interface SignInAction {
    /**
     * The username field changed.
     *
     * @property value the new text
     */
    data class UsernameChanged(val value: String) : SignInAction

    /**
     * The password field changed.
     *
     * @property value the new text
     */
    data class PasswordChanged(val value: String) : SignInAction

    /** Sign in with the typed credentials. */
    data object Submit : SignInAction
}

/** One-off effects of the sign-in screen, for the screen to act on. */
sealed interface SignInEvent {
    /** The officer is signed in — the screen moves on. */
    data object LoggedIn : SignInEvent
}
