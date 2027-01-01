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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kpt.core.data.devtools.impl.SandboxFineractSession
import kpt.core.datastore.prefs.UserPreferencesRepository
import kpt.core.model.user.DarkThemeConfig
import kpt.core.model.user.LanguageConfig
import kpt.core.model.user.ThemeBrand
import kpt.core.model.user.UserData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * The auth-header showcase, end to end over fakes: a successful sign-in stores the key where the
 * `AuthTokenSource` reads it BEFORE the authenticated read, a refusal stores nothing, and sign-out clears.
 */
class SandboxFineractSessionTest {

    private class FakeFineractApi(
        private val auth: FineractAuthResponseDto,
        private val offices: List<FineractOfficeDto> = emptyList(),
        private val officesFail: Throwable? = null,
    ) : FineractApi {
        var tokenWhenOfficesRead: String? = null
        var tokenReader: () -> String? = { null }

        override suspend fun authenticate(request: Map<String, String>): FineractAuthResponseDto = auth

        override suspend fun offices(): List<FineractOfficeDto> {
            tokenWhenOfficesRead = tokenReader()
            officesFail?.let { throw it }
            return offices
        }
    }

    /** Records the token; every other member is unused by the session and fails loudly if touched. */
    private class TokenPreferences : UserPreferencesRepository {
        var token: String? = null
        override val userData: StateFlow<UserData> = MutableStateFlow(UserData.DEFAULT)
        override val authToken: String? get() = token
        override val observeAuthToken: Flow<String?> get() = MutableStateFlow(token)
        override val hasPasscode: Boolean get() = unused()
        override suspend fun verifyPasscode(candidate: String): Boolean = unused()
        override val observeLanguage: Flow<LanguageConfig> get() = unused()
        override val observeDarkThemeConfig: Flow<DarkThemeConfig> get() = unused()
        override val observeDynamicColorPreference: Flow<Boolean> get() = unused()
        override val observeScreenCapturePreference: Flow<Boolean> get() = unused()
        override val observeAnalyticsConsent: Flow<Boolean> get() = unused()
        override val observeCrashReportingConsent: Flow<Boolean> get() = unused()
        override suspend fun setAuthToken(token: String?) {
            this.token = token
        }
        override suspend fun setLanguage(language: LanguageConfig) = unused()
        override suspend fun setThemeBrand(themeBrand: ThemeBrand) = unused()
        override suspend fun setDarkThemeConfig(darkThemeConfig: DarkThemeConfig) = unused()
        override suspend fun setDynamicColorPreference(useDynamicColor: Boolean) = unused()
        override suspend fun setIsAuthenticated(isAuthenticated: Boolean) = unused()
        override suspend fun setIsUnlocked(isUnlocked: Boolean) = unused()
        override suspend fun setIsPasscodeEnabled(isPasscodeEnabled: Boolean) = unused()
        override suspend fun setIsBiometricsEnabled(isBiometricsEnabled: Boolean) = unused()
        override suspend fun setShowOnboarding(showOnboarding: Boolean) = unused()
        override suspend fun setFirstTimeState(firstTimeState: Boolean) = unused()
        override suspend fun setPasscode(passcode: String) = unused()
        override suspend fun setScreenCapturePreference(isScreenCaptureEnabled: Boolean) = unused()
        override suspend fun setAnalyticsConsent(granted: Boolean) = unused()
        override suspend fun setCrashReportingConsent(granted: Boolean) = unused()
        override suspend fun clearUserData() = unused()

        private fun unused(): Nothing = throw AssertionError("SandboxFineractSession must not touch this member")
    }

    private val accepted = FineractAuthResponseDto(
        username = "mifos",
        base64EncodedAuthenticationKey = "bWlmb3M6cGFzc3dvcmQ=",
        authenticated = true,
        officeName = "Head Office",
    )

    @Test
    fun signInStoresTheKeyBeforeTheAuthenticatedRead() = runTest {
        val prefs = TokenPreferences()
        val api = FakeFineractApi(accepted, offices = List(3) { FineractOfficeDto(id = it.toLong(), name = "O$it") })
        api.tokenReader = { prefs.token }

        val result = SandboxFineractSession(api, prefs).signIn("mifos", "password")

        val signedIn = assertIs<FineractSignIn.SignedIn>(result)
        assertEquals("mifos", signedIn.username)
        assertEquals("Head Office", signedIn.officeName)
        assertEquals(3, signedIn.officeCount)
        assertEquals("bWlmb3M6cGFzc3dvcmQ=", api.tokenWhenOfficesRead)
    }

    @Test
    fun aRefusedSignInStoresNothing() = runTest {
        val prefs = TokenPreferences()
        val api = FakeFineractApi(FineractAuthResponseDto(authenticated = false))

        val result = SandboxFineractSession(api, prefs).signIn("mifos", "wrong")

        assertIs<FineractSignIn.Rejected>(result)
        assertNull(prefs.token)
    }

    @Test
    fun aFailedAuthenticatedReadIsReportedNotThrown() = runTest {
        val prefs = TokenPreferences()
        val api = FakeFineractApi(accepted, officesFail = IllegalStateException("401 Unauthorized"))

        val result = SandboxFineractSession(api, prefs).signIn("mifos", "password")

        assertEquals("401 Unauthorized", assertIs<FineractSignIn.Rejected>(result).message)
    }

    @Test
    fun signOutClearsTheKey() = runTest {
        val prefs = TokenPreferences().apply { token = "stale" }

        SandboxFineractSession(FakeFineractApi(accepted), prefs).signOut()

        assertNull(prefs.token)
    }
}
