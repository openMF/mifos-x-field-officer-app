/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.applock

import kpt.core.base.security.SessionManager
import kpt.core.data.applock.AppLockGate

/**
 * The app shell's [AppLockGate]: leaving the lock is a change of the vault + session state that root navigation
 * already follows. Unlocking or finishing setup starts the security session (so the idle auto-lock timer runs);
 * `RootNavViewModel` leaves `UserLocked` on its own once the vault is `Unlocked`. A forgotten passcode has already
 * reset the vault, so the session just ends and root navigation routes a fresh `NoCredential` install back to Setup.
 */
class AppLockGateImpl(private val session: SessionManager) : AppLockGate {
    override fun setupDone() {
        session.startSession()
    }

    override fun unlocked() {
        session.startSession()
    }

    override fun restartSetup() {
        session.endSession()
    }
}
