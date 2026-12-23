/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.serverconfig

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kpt.core.model.utils.DemoCredentials

/**
 * "Try as {role}" (D2a): server configuration hands a demo instance's PUBLISHED sign-in to the sign-in form.
 *
 * In memory and one-shot — offered, then taken once and cleared — so a published demo password is never persisted and
 * never fills the form twice. A flow rather than a value because sign-in sits under server configuration on the back
 * stack: its ViewModel is already alive when the officer comes back, so it observes [pending] instead of reading once.
 */
class SignInPrefill {
    private val offered = MutableStateFlow<DemoCredentials?>(null)

    /** The sign-in waiting to be taken, or null. */
    val pending: StateFlow<DemoCredentials?> = offered.asStateFlow()

    /** Offers [credentials] to the sign-in form, replacing anything not yet taken. */
    fun offer(credentials: DemoCredentials) {
        offered.value = credentials
    }

    /** Takes the waiting sign-in and clears it; null when there is none. */
    fun take(): DemoCredentials? = offered.getAndUpdate { null }
}
