/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.designsystem.layout.currentWindowWidth
import kpt.core.ui.components.AppProgressIndicatorOverlay
import kpt.core.ui.components.BrandBand
import kpt.core.ui.components.BrandPane
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The app lock — the approved D3 design (MIFOSAC-859).
 *
 * **UI source: the Stitch frames under `idea-layer/mockups/appLock/stitch/`** (RULE-UI-SOURCE-001 US9), on the D1
 * theme. Setup and unlock share the sign-in frames' brand: a 240dp indigo band (280dp on medium) over the content, or
 * a 40% (max 560dp) start pane at the expanded size class; the content column is 480dp (medium) / 400dp (expanded),
 * and the fixed "Powered by Mifos Initiative" sits at the bottom. Settings › Security is [SecurityContent].
 *
 * @param mode setup, unlock or security
 * @param instance which showing of the lock this is; a new value starts from a fresh view model
 * @param onClose Settings › Security closed (security mode only)
 */
@Composable
fun AppLockScreen(mode: LockMode, modifier: Modifier = Modifier, instance: Int = 0, onClose: () -> Unit = {}) {
    val viewModel: AppLockViewModel = koinViewModel(key = "${mode.name}-$instance") { parametersOf(mode) }
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                AppLockEvent.Close -> onClose()
            }
        }
    }
    AppLockContent(state = state, onAction = viewModel::trySendAction, modifier = modifier)
}

@Composable
internal fun AppLockContent(state: AppLockState, onAction: (AppLockAction) -> Unit, modifier: Modifier = Modifier) {
    // ui.yaml#modes: setup cannot be skipped and unlock never steps behind the lock, so back is taken here; in
    // Settings › Security it closes the change-passcode steps, then the screen.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = { onAction(AppLockAction.Back) },
    )
    val focus = remember { FocusRequester() }
    LaunchedEffect(state.showsPad) { if (state.showsPad) runCatching { focus.requestFocus() } }
    // The lock is drawn OVER the navigation (AppLockHost), so the screen it covers is still composed
    // underneath. Its own controls consume their taps, but a tap on empty space or the heading would
    // otherwise fall THROUGH to that backstack screen, which stays live. Swallow every touch the lock
    // didn't handle so nothing behind the lock is reachable (FR-LOCK: the lock blocks all input).
    val keys = modifier.padKeys(state.showsPad, focus, onAction).blockTouchPassThrough()
    if (state.mode == LockMode.Security) {
        SecurityContent(state = state, onAction = onAction, modifier = keys)
    } else {
        LockContent(state = state, onAction = onAction, modifier = keys)
    }
}

/** Setup and unlock: the brand band (or start pane) and the content column, as the sign-in frames. */
@Composable
private fun LockContent(state: AppLockState, onAction: (AppLockAction) -> Unit, modifier: Modifier = Modifier) {
    val width = currentWindowWidth()
    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
    ) {
        val windowWidth = maxWidth
        val windowHeight = maxHeight
        if (width == WindowWidth.Expanded) {
            // lg:flex-row — aside lg:w-[40%] lg:max-w-[560px], main flex-1.
            Row(Modifier.fillMaxSize()) {
                BrandPane(
                    Modifier.fillMaxHeight().width(min(windowWidth * 0.4f, 560.dp)).testTag(AppLockTestTags.BRAND_BAND),
                )
                MainPane(
                    state = state,
                    width = width,
                    onAction = onAction,
                    modifier = Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(WindowInsets.statusBars),
                )
            }
        } else {
            // Everything on one screen, never a scroll (user, 2026-12-09): the pad shrinks into the height left, and a
            // window too short for the band and a full pad drops the band while a pad is up.
            val band = !state.showsPad || windowHeight >= MIN_HEIGHT_FOR_BAND
            Column(Modifier.fillMaxSize()) {
                if (band) {
                    BrandBand(width = width, modifier = Modifier.testTag(AppLockTestTags.BRAND_BAND))
                }
                MainPane(
                    state = state,
                    width = width,
                    onAction = onAction,
                    centrePad = !band,
                    modifier = Modifier.fillMaxWidth().weight(1f).then(
                        if (band) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars),
                    ),
                )
            }
        }
        // signing_out: the app's one progress indicator (NFR-PROG-01) while the session is cleared.
        if (state.signingOut) {
            AppProgressIndicatorOverlay(modifier = Modifier.fillMaxSize().testTag(AppLockTestTags.PROGRESS))
        }
    }
}

/**
 * `main`: px-4 md:px-6, pt-6 md:pt-12 lg:pt-8, pb-4, justify-between — the content column, then the footer at the
 * bottom of the window. Content marked `my-auto` in a frame is centred in the space above the footer.
 */
@Composable
private fun MainPane(
    state: AppLockState,
    width: WindowWidth,
    onAction: (AppLockAction) -> Unit,
    modifier: Modifier = Modifier,
    centrePad: Boolean = false,
) {
    val column = contentColumn(width)
    // my-auto: the lock and the biometric offer are centred on a phone; everything is at the expanded size class.
    val centred = width == WindowWidth.Expanded ||
        (width == WindowWidth.Compact && state.step in setOf(LockStep.Locked, LockStep.BiometricOffer))
    Column(
        modifier = modifier
            .padding(horizontal = if (width == WindowWidth.Compact) 16.dp else 24.dp)
            .padding(top = topPadding(width), bottom = 16.dp)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (centred) Spacer(Modifier.height(0.dp))
        when (state.step) {
            LockStep.Locked -> LockedColumn(state, width, onAction, column)
            LockStep.BiometricOffer -> BiometricOfferColumn(state, column)
            LockStep.Create, LockStep.Confirm -> SetPasscodeColumn(state, width, onAction, column.weight(1f), centrePad)
            else -> PasscodeColumn(state, width, onAction, column.weight(1f), centrePad)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (state.step == LockStep.BiometricOffer) BiometricOfferActions(onAction, column)
            LockFooter(state = state, width = width, onAction = onAction, modifier = column)
        }
    }
}

/** Desktop and web: the digits and Backspace on the keyboard work on the pad (ui.yaml#number_pad.hardware_keys). */
private fun Modifier.padKeys(showsPad: Boolean, focus: FocusRequester, onAction: (AppLockAction) -> Unit): Modifier =
    this
        .focusRequester(focus)
        .onPreviewKeyEvent { event ->
            if (!showsPad || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val digit = DIGIT_KEYS.indexOf(event.key).takeIf { it >= 0 } ?: NUMPAD_KEYS.indexOf(event.key)
            when {
                digit >= 0 -> onAction(AppLockAction.Key(digit)).let { true }
                event.key == Key.Backspace -> onAction(AppLockAction.Backspace).let { true }
                else -> false
            }
        }
        .focusable()

/**
 * Swallows any tap the lock's own controls did not handle, so it never falls through to the screen
 * composed behind the lock overlay (AppLockHost keeps the covered screen in the back stack). Uses the
 * standard tap detector, which lets the lock's child controls claim their own taps first (they are
 * higher in the hit order) and only consumes the leftovers — the heading and empty space. Consuming
 * the whole pointer-event stream instead would cancel `clickable`'s gesture (it claims the tap on the
 * UP, not the DOWN) and break the lock's own buttons.
 */
private fun Modifier.blockTouchPassThrough(): Modifier =
    pointerInput(Unit) { detectTapGestures { /* swallow — the screen behind the lock must not react */ } }

private val DIGIT_KEYS = listOf(
    Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine,
)
private val NUMPAD_KEYS = listOf(
    Key.NumPad0, Key.NumPad1, Key.NumPad2, Key.NumPad3, Key.NumPad4,
    Key.NumPad5, Key.NumPad6, Key.NumPad7, Key.NumPad8, Key.NumPad9,
)

/** Below this window height the brand band would squeeze the pad below full-size keys, so it is left out. */
private val MIN_HEIGHT_FOR_BAND = 840.dp

/** The content column: full width on a phone, md:max-w-[480px], lg:max-w-[400px]. */
internal fun contentColumn(width: WindowWidth): Modifier {
    val max = when (width) {
        WindowWidth.Compact -> Dp.Unspecified
        WindowWidth.Medium -> 480.dp
        WindowWidth.Expanded -> 400.dp
    }
    // The cap first, then fill: fillMaxWidth() before widthIn(max) would pin the width to the whole pane.
    return (if (max == Dp.Unspecified) Modifier else Modifier.widthIn(max = max)).fillMaxWidth()
}

/** pt-6 md:pt-12 lg:pt-8. */
private fun topPadding(width: WindowWidth): Dp = when (width) {
    WindowWidth.Compact -> 24.dp
    WindowWidth.Medium -> 48.dp
    WindowWidth.Expanded -> 32.dp
}
