/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.onboarding.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kpt.core.base.designsystem.theme.Motion
import kpt.core.base.designsystem.theme.motion
import kpt.core.base.platform.LocalUrlLauncher
import kpt.core.base.ui.motion.KptSharedAxis
import kpt.core.designsystem.theme.spacing
import kpt.core.model.config.AppOrgLinks
import kpt.core.model.config.AppPrivacyConfig
import org.koin.compose.viewmodel.koinViewModel

/**
 * Responsive breakpoints from ui.yaml#layout (compact < 600, medium 600–839, expanded ≥ 840) and the declared
 * widths. Layout constraints, not spacing — the spacing scale has no 560 step.
 */
private val MediumBreakpoint: Dp = 600.dp // design-token:skip — window-size breakpoint
private val ExpandedBreakpoint: Dp = 840.dp // design-token:skip — window-size breakpoint
private val MediumContentWidth: Dp = 560.dp // design-token:skip — ui.yaml medium max content width

/** Share of the height the compact hero takes: intro pages ~57%, Before you start and privacy ~30% (Stitch). */
private const val HERO_FRACTION = 0.57f
private const val SMALL_HERO_FRACTION = 0.30f

/** Share of the width the expanded hero panel takes (Stitch: illustration ~55%, content ~45%). */
private const val HERO_PANEL_WEIGHT = 0.55f
private const val CONTENT_PANEL_WEIGHT = 0.45f

/**
 * First-run onboarding (idea-layer/screens/onboarding, D1 redesign MIFOSAC-857). Shown once, for
 * `RootNavState.ShowOnboarding`; finishing it marks first run done, and RootNav moves to sign-in on its own.
 *
 * Design source: the 18 approved Stitch screens under idea-layer/mockups/onboarding/stitch/ (MANIFEST v2,
 * ui-source-ledger rows 2026-12-07). The privacy-policy and terms links open IN-APP from generated config —
 * `AppPrivacyConfig.PRIVACY_POLICY_URL` and `AppOrgLinks["terms"]`; the web store badges open
 * `AppOrgLinks["play_store" | "app_store"]` — never a literal.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun OnboardingScreen(
    onOpenServerConfig: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val urlLauncher = LocalUrlLauncher.current

    // System back steps to the previous page; on the first page it falls through to the system, which leaves
    // without saving — both choices stay off and onboarding shows again next launch.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !state.isFirstPage,
        onBackCompleted = { viewModel.trySendAction(OnboardingAction.Previous) },
    )

    // Device permissions are composition-bound (Calf); this reports every answer to the view model.
    val permissions = rememberOnboardingPermissions(
        onStatus = { permission, status ->
            viewModel.trySendAction(OnboardingAction.PermissionChanged(permission, status))
        },
    )

    OnboardingScreenContent(
        state = state,
        callbacks = OnboardingCallbacks(
            onAction = viewModel::trySendAction,
            onRequestPermission = permissions::request,
            onOpenAppSettings = permissions::openSettings,
            onOpenServerConfig = onOpenServerConfig,
            onOpenPrivacyPolicy = { urlLauncher.launchInApp(AppPrivacyConfig.PRIVACY_POLICY_URL) },
            onOpenTerms = { AppOrgLinks["terms"]?.let(urlLauncher::launchInApp) },
            // Store listings open in the browser (a new tab on web), never in-app.
            onOpenUrl = { url -> urlLauncher.launchInBrowser(url) },
        ),
        modifier = modifier,
    )
}

/** Everything a page can do besides render — the view model's actions plus the platform effects the screen owns. */
internal data class OnboardingCallbacks(
    val onAction: (OnboardingAction) -> Unit = {},
    val onRequestPermission: (OnboardingPermission) -> Unit = {},
    val onOpenAppSettings: (OnboardingPermission) -> Unit = {},
    val onOpenServerConfig: () -> Unit = {},
    val onOpenPrivacyPolicy: () -> Unit = {},
    val onOpenTerms: () -> Unit = {},
    val onOpenUrl: (String) -> Unit = {},
)

/** The stateless onboarding body — what the previews and UI tests render. */
@Composable
internal fun OnboardingScreenContent(
    state: OnboardingState,
    callbacks: OnboardingCallbacks,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = rememberReduceMotion(),
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag(OnboardingTestTags.SCREEN)
            .pointerInput(state.pageIndex) {
                // A horizontal swipe is the same as Next / back and never saves.
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragged < -SWIPE_THRESHOLD_PX && state.page.swipesForward() ->
                                callbacks.onAction(OnboardingAction.Next)
                            dragged > SWIPE_THRESHOLD_PX -> callbacks.onAction(OnboardingAction.Previous)
                        }
                        dragged = 0f
                    },
                    onHorizontalDrag = { _, delta -> dragged += delta },
                )
            },
    ) {
        if (maxWidth >= ExpandedBreakpoint) {
            ExpandedOnboarding(state = state, callbacks = callbacks, reduceMotion = reduceMotion)
        } else {
            CompactOnboarding(
                state = state,
                callbacks = callbacks,
                reduceMotion = reduceMotion,
                height = maxHeight,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = if (maxWidth >= MediumBreakpoint) MediumContentWidth else maxWidth),
            )
        }
    }
}

/**
 * Compact / medium: a full-bleed hero from behind the status bar with the institution row and Skip over it, the
 * page's text below it, and a fixed bottom bar. The hero and text slide together (shared-axis X); the institution
 * row and the bottom bar stay put.
 */
@Composable
private fun CompactOnboarding(
    state: OnboardingState,
    callbacks: OnboardingCallbacks,
    reduceMotion: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val sp = MaterialTheme.spacing
    val motion = MaterialTheme.motion
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.pageIndex,
                transitionSpec = { pageTransition(motion, reduceMotion) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "onboarding-page",
            ) { index ->
                // The outgoing page keeps rendering its own content while it slides away.
                val pageState = state.copy(pageIndex = index)
                val page = pageState.page
                // The hero and the text scroll as one; only the bottom bar stays put.
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    OnboardingHero(
                        page = page,
                        reduceMotion = reduceMotion,
                        compact = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(height * if (page.hasSmallHero()) SMALL_HERO_FRACTION else HERO_FRACTION),
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(sp.xl),
                        verticalArrangement = Arrangement.spacedBy(sp.lg),
                    ) {
                        PageBody(state = pageState, callbacks = callbacks, expanded = false)
                    }
                }
            }
            CompactBottomBar(
                state = state,
                callbacks = callbacks,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(start = sp.xl, end = sp.xl, bottom = sp.xl),
            )
        }
        OnboardingTopRow(
            page = state.page,
            onSkip = { callbacks.onAction(OnboardingAction.Skip) },
            modifier = Modifier.statusBarsPadding().padding(horizontal = sp.lg, vertical = sp.sm),
        )
    }
}

/**
 * Expanded (tablet, desktop, web): the hero fills the left panel; the right panel holds the stepper, the text and
 * the page's rows, with "Powered by Mifos" and the actions at the bottom.
 */
@Composable
private fun ExpandedOnboarding(state: OnboardingState, callbacks: OnboardingCallbacks, reduceMotion: Boolean) {
    val sp = MaterialTheme.spacing
    val motion = MaterialTheme.motion
    Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(HERO_PANEL_WEIGHT).fillMaxHeight()) {
            // The hero crossfades a little slower than the text slides — the parallax of the Stitch design.
            AnimatedContent(
                targetState = state.page,
                transitionSpec = {
                    fadeIn(tween(motion.durationLong2)) togetherWith fadeOut(tween(motion.durationLong2))
                },
                label = "onboarding-hero",
            ) { page ->
                OnboardingHero(
                    page = page,
                    reduceMotion = reduceMotion,
                    compact = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(CONTENT_PANEL_WEIGHT)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface)
                .safeDrawingPadding()
                .padding(horizontal = sp.xxxl, vertical = sp.xl),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                if (state.page.showsSkip()) OnboardingSkip(onSkip = { callbacks.onAction(OnboardingAction.Skip) })
            }
            AnimatedContent(
                targetState = state.pageIndex,
                transitionSpec = { pageTransition(motion, reduceMotion) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "onboarding-content",
            ) { index ->
                val pageState = state.copy(pageIndex = index)
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(sp.lg, Alignment.CenterVertically),
                ) {
                    OnboardingStepper(current = pageState.pageIndex, total = pageState.pages.size)
                    PageBody(state = pageState, callbacks = callbacks, expanded = true)
                }
            }
            ExpandedFooter(state = state, callbacks = callbacks)
        }
    }
}

/** Forward when the target page is later, back otherwise; a crossfade under reduce motion. */
private fun AnimatedContentTransitionScope<Int>.pageTransition(
    motion: Motion,
    reduceMotion: Boolean,
): ContentTransform =
    when {
        reduceMotion -> fadeIn(tween(motion.durationMedium1)) togetherWith fadeOut(tween(motion.durationMedium1))
        targetState > initialState -> KptSharedAxis.enterForward(motion) togetherWith KptSharedAxis.exitForward(motion)
        else -> KptSharedAxis.enterBack(motion) togetherWith KptSharedAxis.exitBack(motion)
    }

/** The intro pages swipe forward; Before you start and privacy move on only through their own buttons. */
private fun OnboardingPage.swipesForward(): Boolean =
    this != OnboardingPage.Permissions && this != OnboardingPage.Privacy

/** Before you start and privacy use the small hero, so their content fits above the buttons on a phone. */
internal fun OnboardingPage.hasSmallHero(): Boolean =
    this == OnboardingPage.Permissions || this == OnboardingPage.Privacy

/** Skip shows on the intro and step pages; Before you start has Not now, privacy has no way past it. */
internal fun OnboardingPage.showsSkip(): Boolean = !hasSmallHero()

/** A drag shorter than this is a tap or a scroll, not a page swipe. */
private const val SWIPE_THRESHOLD_PX = 120f
