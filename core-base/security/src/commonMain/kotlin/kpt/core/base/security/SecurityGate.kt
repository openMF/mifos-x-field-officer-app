/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import co.touchlab.kermit.Logger
import org.koin.compose.koinInject

/**
 * Root security composable that auto-wires all runtime security behavior. `cmp-navigation`'s
 * `ComposeApp` mounts it around the whole app (KMPPT-106); before that it was used nowhere.
 *
 * It gives the app:
 * - Tamper detection at startup (logs a warning, updates [SecurityState.isCompromised])
 * - The vault's state in [SecurityState.vaultState] — what the root navigation shows the lock screen from
 * - A session that follows the vault: unlocking starts it, and an idle timeout ([SecurityPolicy.sessionTimeoutMinutes])
 *   locks the vault again, which zeroes the data key in memory
 * - Session timeout check on every app resume, session touch on every pointer input
 * - [LocalSecurityState] provided to the entire composable tree
 *
 * This composable does NOT draw a lock screen or navigate: the app's root navigation reads
 * [SecurityState.vaultState] (or [SecureVault.state]) and routes to its own lock screen.
 *
 * Usage:
 * ```kotlin
 * @Composable
 * fun App() {
 *     SecurityGate {
 *         AppTheme { NavHost(...) }
 *     }
 * }
 * ```
 */
@Composable
fun SecurityGate(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tamperDetector = koinInject<TamperDetector>()
    val sessionManager = koinInject<SessionManager>()
    val vault = koinInject<SecureVault>()
    val securityState = remember { SecurityState() }

    val isSessionActive by sessionManager.isSessionActive.collectAsState()
    val vaultState by vault.state.collectAsState()
    securityState.isSessionActive = isSessionActive
    securityState.vaultState = vaultState

    // Track whether the session was previously active to detect the active → expired transition.
    val wasSessionActive = remember { mutableStateOf(false) }

    // One-time tamper check at startup
    LaunchedEffect(Unit) {
        val compromised = tamperDetector.isDeviceCompromised()
        securityState.isCompromised = compromised
        if (compromised) {
            Logger.w(tag = "SecurityGate") { "Device integrity check failed" }
        }
    }

    // An unlock (by credential or biometric, from any screen) starts the session; a lock ends it.
    LaunchedEffect(vaultState) {
        when (vaultState) {
            is VaultState.Unlocked -> if (!sessionManager.isSessionActive.value) sessionManager.startSession()
            is VaultState.Locked -> sessionManager.endSession()
            VaultState.NoCredential -> Unit
        }
    }

    // The session expired from inactivity: lock the vault, so the data key leaves memory.
    LaunchedEffect(isSessionActive) {
        if (wasSessionActive.value && !isSessionActive) vault.lock()
        wasSessionActive.value = isSessionActive
    }

    // Session timeout check on lifecycle resume
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                sessionManager.checkTimeout()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Auto-touch session on any pointer interaction
    Box(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(pass = PointerEventPass.Initial)
                sessionManager.checkTimeout()
                sessionManager.touch()
            }
        },
    ) {
        CompositionLocalProvider(LocalSecurityState provides securityState) {
            content()
        }
    }
}
