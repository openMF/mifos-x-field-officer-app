/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kpt.core.data.applock.AppLockGate
import kpt.core.data.applock.LockGate
import kpt.feature.applock.ui.AppLockScreen
import kpt.feature.applock.ui.LockMode
import org.koin.compose.koinInject

/**
 * Draws the app lock OVER [content] (the whole navigation) instead of navigating to it, so unlocking returns to the
 * exact screen the officer left — its back stack and state intact (appLock flow.yaml#flow_logic: `pop` to the
 * previous screen). While covered, [content] is hidden from accessibility, so nothing behind the lock is read out
 * (NFR-LOCK-01).
 *
 * Feeds [AppLockGate] what decides a lock: the app leaving and returning to the screen (lifecycle stop / start —
 * switched app on a phone, minimised window on desktop, hidden tab on the web), every touch, and a once-a-second idle
 * check (FR-LOCK-05).
 *
 * @param getReady the first-run "Get ready for offline" screen (feature offlineSync), shown after a first sign-in; it
 *   calls its argument when the officer continues
 */
@Composable
fun AppLockHost(
    getReady: @Composable (onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val gate = koinInject<AppLockGate>()
    val cover by gate.state.collectAsStateWithLifecycle()

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, gate) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> gate.background()
                Lifecycle.Event.ON_START -> gate.foreground()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(cover) {
        while (cover == LockGate.Open) {
            delay(IDLE_CHECK_MILLIS)
            gate.checkIdle()
        }
    }

    // A new lock is a new screen: each cover gets its own view model, so a lock never opens on the last one's state.
    val generation = remember { mutableIntStateOf(0) }
    LaunchedEffect(cover) { if (cover != LockGate.Open) generation.intValue++ }

    Box(
        modifier = modifier.fillMaxSize().pointerInput(gate) {
            awaitEachGesture {
                awaitFirstDown(pass = PointerEventPass.Initial)
                gate.touch()
            }
        },
    ) {
        Box(Modifier.fillMaxSize().then(if (cover == LockGate.Open) Modifier else Modifier.clearAndSetSemantics {})) {
            content()
        }
        when (cover) {
            LockGate.Open -> Unit
            LockGate.GetReady -> getReady(gate::getReadyDone)
            LockGate.Setup -> AppLockScreen(mode = LockMode.Setup, instance = generation.intValue)
            LockGate.Locked -> AppLockScreen(mode = LockMode.Unlock, instance = generation.intValue)
        }
    }
}

private const val IDLE_CHECK_MILLIS = 1_000L
