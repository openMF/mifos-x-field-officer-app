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

/**
 * How the app lock leaves — implemented by the app shell (`cmp-navigation`), which owns the root navigation and the
 * security session (core-base/security `SessionManager` / `SecurityGate`). The feature only declares the intent.
 *
 * A fork that has an account overrides [restartSetup] to sign out to its sign-in instead of starting a new passcode.
 */
interface AppLockGate {
    /** Setup finished (a passcode was created, biometric offered): go to Home and start the session. */
    fun setupDone()

    /** The vault was unlocked: resume the screen the user left and start the session. */
    fun unlocked()

    /**
     * The passcode was forgotten or too many attempts failed. The template vault was already reset
     * ([AppLockController.reset]); start setup again. A fork with an account signs out here instead.
     */
    fun restartSetup()
}
