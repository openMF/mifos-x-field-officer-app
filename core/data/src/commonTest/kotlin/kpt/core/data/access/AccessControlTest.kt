/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.access

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.test.runTest
import kpt.core.base.common.manager.DispatcherManager
import kpt.core.data.testVault
import kpt.core.data.access.impl.AccessControlImpl
import kpt.core.datastore.prefs.ForkPreferencesRepositoryImpl
import kpt.core.datastore.prefs.UserPreferencesRepositoryImpl
import kpt.core.model.access.AppFeature
import kpt.core.model.access.UserAction
import kpt.core.model.objects.users.User
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Access follows the stored session — the REAL preferences over in-memory settings. */
class AccessControlTest {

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

    private val fieldOfficer = User(
        username = "officer",
        userId = 32,
        base64EncodedAuthenticationKey = "a2V5",
        isAuthenticated = true,
        permissions = listOf("READ_LOAN", "CREATE_LOAN", "READ_CLIENT"),
    )

    @Test
    fun theSignedInUsersPermissionsDecide() = runTest {
        preferences.updateFineractUser(fieldOfficer)
        val access = AccessControlImpl(preferences, dispatchers)

        assertTrue(access.isAllowed(AppFeature.LOAN, UserAction.CREATE))
        assertFalse(access.isAllowed(AppFeature.LOAN, UserAction.APPROVE))
        assertTrue(access.canView(AppFeature.CLIENT))
        assertFalse(access.canView(AppFeature.COLLECTIONSHEET))
    }

    @Test
    fun accessFollowsSignInAndSignOut() = runTest {
        val access = AccessControlImpl(preferences, dispatchers)
        assertFalse(access.canView(AppFeature.LOAN))

        preferences.updateFineractUser(fieldOfficer)
        assertTrue(access.canView(AppFeature.LOAN))

        preferences.clearFineractUser()
        assertFalse(access.canView(AppFeature.LOAN))
    }

    @Test
    fun aStoredButSignedOutSessionAllowsNothing() = runTest {
        preferences.updateFineractUser(fieldOfficer.copy(isAuthenticated = false))
        assertFalse(AccessControlImpl(preferences, dispatchers).canView(AppFeature.LOAN))
    }

    @Test
    fun accessNeverPrintsThePermissionList() = runTest {
        preferences.updateFineractUser(fieldOfficer)
        val printed = AccessControlImpl(preferences, dispatchers).access.value.toString()
        assertFalse("READ_LOAN" in printed)
    }
}
