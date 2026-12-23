/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.access.impl

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kpt.core.base.common.manager.DispatcherManager
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.data.access.AccessControl
import kpt.core.datastore.prefs.ForkPreferencesRepository
import kpt.core.model.access.Access
import kpt.core.model.objects.users.User

/**
 * Derives [Access] from the stored session. A signed-out user (no authenticated session) gets
 * [Access.NONE], whatever an old record still holds.
 */
@RepositoryBinding(binds = AccessControl::class)
internal class AccessControlImpl(
    preferences: ForkPreferencesRepository,
    dispatchers: DispatcherManager,
) : AccessControl {

    override val access: StateFlow<Access> = preferences.fineractUser
        .map { it.toAccess() }
        .stateIn(dispatchers.appScope, SharingStarted.Eagerly, preferences.fineractUser.value.toAccess())
}

private fun User.toAccess(): Access = if (isAuthenticated) Access(permissions.toSet()) else Access.NONE
