/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.shared.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kpt.core.base.security.VaultState
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Regression lock for the app-lock startup crash: with `app_lock_enabled: true` and a passcode set,
 * the vault is [VaultState.Locked] at launch, and `initKoin` used to run `createEagerInstances()` (the
 * `@DataProvider(createdAtStart = true)` submit syncers) + the worker bootstrap unconditionally — they
 * open the encrypted DB, so a locked vault threw `VaultLockedException` BEFORE the unlock screen could
 * show and the app crashed on every relaunch. [gateOnVaultReady] must defer that work until the vault
 * leaves the locked state, and run it immediately otherwise.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class KoinExtAppLockTest {

    @Test
    fun runsImmediately_whenNoVault() = runTest {
        var ran = 0
        gateOnVaultReady(vaultState = null, scope = backgroundScope) { ran++ }
        assertEquals(1, ran, "no credential vault (plaintext DB) → DB startup runs immediately")
    }

    @Test
    fun runsImmediately_whenNoCredential() = runTest {
        var ran = 0
        gateOnVaultReady(MutableStateFlow(VaultState.NoCredential), backgroundScope) { ran++ }
        assertEquals(1, ran, "device mode (app-lock off) → runs immediately")
    }

    @Test
    fun runsImmediately_whenUnlocked() = runTest {
        var ran = 0
        gateOnVaultReady(MutableStateFlow(VaultState.Unlocked(biometricEnabled = false)), backgroundScope) { ran++ }
        assertEquals(1, ran, "already unlocked → runs immediately")
    }

    @Test
    fun defersWhenLocked_thenRunsOnUnlock() = runTest {
        val state = MutableStateFlow<VaultState>(
            VaultState.Locked(failedAttempts = 0, lockedUntilMillis = 0L, biometricEnabled = false),
        )
        var ran = 0
        // UnconfinedTestDispatcher so the collector subscribes + resumes eagerly on each state change.
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        gateOnVaultReady(state, scope) { ran++ }
        assertEquals(0, ran, "a LOCKED vault must NOT open the encrypted DB at startup — this is the crash")
        state.value = VaultState.Unlocked(biometricEnabled = false)
        assertEquals(1, ran, "the deferred DB startup runs exactly once, after the vault unlocks")
        scope.cancel()
    }
}
