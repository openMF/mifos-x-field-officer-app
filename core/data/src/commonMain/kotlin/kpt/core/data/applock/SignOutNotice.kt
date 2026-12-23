/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.applock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Why the app lock signed the officer out, for sign-in to say so (FR-LOCK-04, signin `signed_out_notice`).
 *
 * The root navigation opens sign-in by itself once the session ends, without a route argument, so the reason travels
 * here: in memory and taken once — the next time sign-in opens it says nothing.
 */
class SignOutNotice {
    private val tooManyAttempts = MutableStateFlow(false)

    /** The lock signed out after the last allowed wrong passcode. */
    fun tooManyAttempts() {
        tooManyAttempts.value = true
    }

    /** Whether to show the notice; clears it. */
    fun take(): Boolean = tooManyAttempts.getAndUpdate { false }
}
