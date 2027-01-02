/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(ExperimentalSerializationApi::class, ExperimentalSettingsApi::class)

package kpt.core.datastore.prefs

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.Settings
import com.russhwolf.settings.serialization.decodeValueOrNull
import com.russhwolf.settings.serialization.encodeValue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kpt.core.base.common.manager.DispatcherManager
import kpt.core.base.security.SecureVault
import kpt.core.base.security.UnlockResult
import kpt.core.base.security.VaultState
import kpt.core.model.user.DarkThemeConfig
import kpt.core.model.user.LanguageConfig
import kpt.core.model.user.ThemeBrand
import kpt.core.model.user.UserData

internal const val USER_DATA_KEY = "user_data_key"
internal const val SECURE_DATA_KEY = "secure_data_key"

/** Encrypted-store key for the API credential. Secure store, never the plain one. */
private const val AUTH_TOKEN_KEY = "auth_token"

/**
 * Splits user data storage between plain (UI preferences) and secure
 * (credentials/auth state) Settings backends.
 *
 * On first access, migrates any existing single-store data into the split
 * stores using a write-before-delete strategy to prevent data loss.
 */
class UserPreferencesRepositoryImpl(
    private val plainSettings: Settings,
    private val secureSettings: Settings,
    private val dispatcher: DispatcherManager,
    /**
     * The passcode IS the vault's credential (KMPPT-106): it is never stored, not even as a hash, and
     * checking it is unlocking the vault, which counts toward the persisted lockout.
     */
    private val vault: SecureVault,
) : UserPreferencesRepository {

    init {
        migrateIfNeeded()
        dropStoredPasscode()
    }

    /**
     * Deletes the passcode left in the record by earlier versions — typed before KMPPT-102, hashed
     * after it. A hash is still a target for an offline guess, and the vault now checks the passcode,
     * so the record has no use for it. A user who had one is asked to set the passcode again.
     */
    private fun dropStoredPasscode() {
        val secure = secureSettings.decodeValueOrNull(
            key = SECURE_DATA_KEY,
            serializer = UserData.serializer(),
        ) ?: return
        if (secure.passcode.isEmpty()) return
        secureSettings.putSecurePreference(secure.copy(passcode = ""))
    }

    /**
     * Moves secrets out of the plain store, once, on every install that still has them there.
     *
     * Two layouts carry them: the legacy single store (everything in plain only) and every install
     * written before KMPPT-102, where each preference write put the whole record in BOTH stores. In
     * both, the encrypted copy is made first and the plain record is rewritten without secrets only
     * after it, so a crash in between leaves the secret readable rather than lost.
     */
    private fun migrateIfNeeded() {
        val stored = plainSettings.decodeValueOrNull(
            key = USER_DATA_KEY,
            serializer = UserData.serializer(),
        ) ?: return

        // Already clean: nothing to move. Copying a clean record into an emptied encrypted store would
        // invent blank secrets; the load path treats that case as signed out instead.
        if (stored == stored.withoutSecrets()) return

        val existing = secureSettings.decodeValueOrNull(
            key = SECURE_DATA_KEY,
            serializer = UserData.serializer(),
        )
        if (existing == null) secureSettings.putSecurePreference(stored)
        plainSettings.putUserPreference(stored)
    }

    private fun loadCombinedUserData(): UserData {
        val plainData = plainSettings.decodeValueOrNull(
            key = USER_DATA_KEY,
            serializer = UserData.serializer(),
        )
        val secureData = secureSettings.decodeValueOrNull(
            key = SECURE_DATA_KEY,
            serializer = UserData.serializer(),
        )
        return when {
            plainData != null && secureData != null -> plainData.copy(
                activeUserId = secureData.activeUserId,
                passcode = secureData.passcode,
                isAuthenticated = secureData.isAuthenticated,
                isUnlocked = secureData.isUnlocked,
            )
            secureData != null -> secureData
            // The encrypted store is gone (reset Keystore, unreadable file recreated empty). The plain
            // record holds no secrets, so there is nothing to recover: treat it as signed out and locked.
            plainData != null -> plainData.copy(
                activeUserId = UserData.DEFAULT.activeUserId,
                passcode = UserData.DEFAULT.passcode,
                isAuthenticated = UserData.DEFAULT.isAuthenticated,
                isUnlocked = false,
            )
            else -> UserData.DEFAULT
        }
    }

    private val _userData = MutableStateFlow(loadCombinedUserData())

    override val userData: StateFlow<UserData>
        get() = _userData.asStateFlow()

    // Seeded from the ENCRYPTED store so a token survives process death: the bridge then restores
    // `Authorization` at startup, before the first request, without a round trip to the server.
    private val _authToken = MutableStateFlow(secureSettings.getStringOrNull(AUTH_TOKEN_KEY))

    override val authToken: String?
        get() = _authToken.value

    override val observeAuthToken: Flow<String?>
        get() = _authToken.asStateFlow()

    override suspend fun setAuthToken(token: String?) = withContext(dispatcher.io) {
        if (token.isNullOrBlank()) {
            // Remove, never store empty: a blank credential is indistinguishable from "signed in
            // with nothing" downstream, and the header layer would have to guess.
            secureSettings.remove(AUTH_TOKEN_KEY)
        } else {
            secureSettings.putString(AUTH_TOKEN_KEY, token)
        }
        _authToken.value = token?.takeIf { it.isNotBlank() }
    }

    override val hasPasscode: Boolean
        get() = vault.state.value != VaultState.NoCredential

    override suspend fun verifyPasscode(candidate: String): Boolean = vault.unlock(candidate) == UnlockResult.Unlocked

    override val observeLanguage: Flow<LanguageConfig>
        get() = _userData.map { it.appLanguage }

    override val observeDarkThemeConfig: Flow<DarkThemeConfig>
        get() = _userData.map { it.darkThemeConfig }

    override val observeDynamicColorPreference: Flow<Boolean>
        get() = _userData.map { it.useDynamicColor }

    override val observeScreenCapturePreference: Flow<Boolean>
        get() = _userData.map { it.enableScreenCapture }

    override val observeAnalyticsConsent: Flow<Boolean>
        get() = _userData.map { it.analyticsConsent }

    override val observeCrashReportingConsent: Flow<Boolean>
        get() = _userData.map { it.crashReportingConsent }

    private suspend fun updatePreference(transform: (UserData) -> UserData) {
        withContext(dispatcher.io) {
            val current = loadCombinedUserData()
            val updated = transform(current)
            plainSettings.putUserPreference(updated)
            secureSettings.putSecurePreference(updated)
            _userData.value = updated
        }
    }

    override suspend fun setLanguage(language: LanguageConfig) = updatePreference { it.copy(appLanguage = language) }

    override suspend fun setThemeBrand(themeBrand: ThemeBrand) = updatePreference { it.copy(themeBrand = themeBrand) }

    override suspend fun setDarkThemeConfig(darkThemeConfig: DarkThemeConfig) =
        updatePreference { it.copy(darkThemeConfig = darkThemeConfig) }

    override suspend fun setDynamicColorPreference(useDynamicColor: Boolean) =
        updatePreference { it.copy(useDynamicColor = useDynamicColor) }

    override suspend fun setIsAuthenticated(isAuthenticated: Boolean) =
        updatePreference { it.copy(isAuthenticated = isAuthenticated) }

    override suspend fun setIsUnlocked(isUnlocked: Boolean) = updatePreference { it.copy(isUnlocked = isUnlocked) }

    override suspend fun setIsPasscodeEnabled(isPasscodeEnabled: Boolean) =
        updatePreference { it.copy(isPasscodeEnabled = isPasscodeEnabled) }

    override suspend fun setIsBiometricsEnabled(isBiometricsEnabled: Boolean) =
        updatePreference { it.copy(isBiometricsEnabled = isBiometricsEnabled) }

    override suspend fun setShowOnboarding(showOnboarding: Boolean) =
        updatePreference { it.copy(showOnboarding = showOnboarding) }

    override suspend fun setFirstTimeState(firstTimeState: Boolean) =
        updatePreference { it.copy(firstTimeUser = firstTimeState) }

    override suspend fun setPasscode(passcode: String) = vault.setCredential(passcode)

    override suspend fun setScreenCapturePreference(isScreenCaptureEnabled: Boolean) =
        updatePreference { it.copy(enableScreenCapture = isScreenCaptureEnabled) }

    override suspend fun setAnalyticsConsent(granted: Boolean) =
        updatePreference { it.copy(analyticsConsent = granted) }

    override suspend fun setCrashReportingConsent(granted: Boolean) =
        updatePreference { it.copy(crashReportingConsent = granted) }

    /**
     * Discards everything belonging to the signed-in PERSON, and nothing belonging to the DEVICE.
     *
     * The boundary is not invented here — it is the one [loadCombinedUserData] already uses when it
     * prefers the secure store: `activeUserId`, `passcode`, `isAuthenticated`, `isUnlocked` are
     * user/session state; theme, language, onboarding, screen-capture, biometric and privacy-consent
     * toggles are device preferences a person expects to survive signing out.
     *
     * This previously flipped `isAuthenticated` alone, which left `activeUserId` and `passcode`
     * readable on disk. Since KMPPT-102 the plain store never holds them ([putUserPreference] writes
     * [withoutSecrets]); this clears the encrypted copy, so the next person on a shared device
     * inherits nothing. The auth token is removed too; it lives under its own
     * key and no `UserData` write touches it.
     *
     * Device-scoped counters (e.g. `AppReviewPromptStore`) are deliberately NOT part of `UserData`
     * and are unaffected — see RULE-KMP-DATASTORE-SCOPE-001.
     */
    override suspend fun clearUserData() {
        withContext(dispatcher.io) {
            val cleared = loadCombinedUserData().copy(
                activeUserId = UserData.DEFAULT.activeUserId,
                passcode = UserData.DEFAULT.passcode,
                // NOT UserData.DEFAULT for these two: the default describes a FRESH INSTALL, where
                // both are `true`. Signing out must leave the app locked and unauthenticated, so the
                // sign-out value is stated explicitly rather than inherited.
                isAuthenticated = false,
                isUnlocked = false,
            )
            plainSettings.putUserPreference(cleared)
            secureSettings.putSecurePreference(cleared)
            secureSettings.remove(AUTH_TOKEN_KEY)
            _authToken.value = null
            _userData.value = cleared
        }
        // The passcode was this person's too. Signing out happens from inside the app, so the vault is
        // open and drops the credential; the data key stays, held by the device key, until a wipe.
        if (vault.state.value is VaultState.Unlocked) vault.removeCredential()
    }
}

/**
 * Writes the PLAIN (unencrypted) copy, always without secrets. This is the only writer of
 * [USER_DATA_KEY], so no caller can put the passcode or identity on disk unencrypted.
 */
private fun Settings.putUserPreference(preference: UserData) {
    encodeValue(
        key = USER_DATA_KEY,
        serializer = UserData.serializer(),
        value = preference.withoutSecrets(),
    )
}

/**
 * The record with its secret and session fields blanked: what the plain store may hold. The real
 * values live only in the encrypted store, which [UserPreferencesRepositoryImpl] always prefers.
 */
internal fun UserData.withoutSecrets(): UserData = copy(
    activeUserId = "",
    passcode = "",
    isAuthenticated = false,
    isUnlocked = false,
)

private fun Settings.putSecurePreference(preference: UserData) {
    encodeValue(
        key = SECURE_DATA_KEY,
        serializer = UserData.serializer(),
        value = preference,
    )
}
