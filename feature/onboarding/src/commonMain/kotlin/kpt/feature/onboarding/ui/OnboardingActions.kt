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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.motion
import kpt.core.designsystem.theme.spacing
import kpt.feature.onboarding.generated.resources.Res
import kpt.feature.onboarding.generated.resources.feature_onboarding_allow_get_started
import kpt.feature.onboarding.generated.resources.feature_onboarding_back
import kpt.feature.onboarding.generated.resources.feature_onboarding_continue
import kpt.feature.onboarding.generated.resources.feature_onboarding_continue_choices
import kpt.feature.onboarding.generated.resources.feature_onboarding_continue_without
import kpt.feature.onboarding.generated.resources.feature_onboarding_get_started
import kpt.feature.onboarding.generated.resources.feature_onboarding_next
import kpt.feature.onboarding.generated.resources.feature_onboarding_not_now
import kpt.feature.onboarding.generated.resources.feature_onboarding_powered_by
import kpt.feature.onboarding.generated.resources.feature_onboarding_save_failed
import org.jetbrains.compose.resources.stringResource

/** Height of every onboarding button (Stitch: 56dp pills). */
private val ButtonHeight: Dp = 56.dp // design-token:skip — M3 large button height from the Stitch screens

/** Animation debug label (Compose tooling only), not shown to anyone. */
private const val ACTIONS_ANIMATION_LABEL = "onboarding-actions" // i18n:skip — tooling label

// ─────────────────────────────── actions ───────────────────────────────

/**
 * Compact bottom bar: dots, then the page's buttons — Next / Get started; Continue + Not now on Before you start;
 * the error line (when a save failed) and the two equally sized finishing buttons on privacy. The buttons
 * crossfade when the page swaps them.
 */
@Composable
internal fun CompactBottomBar(state: OnboardingState, callbacks: OnboardingCallbacks, modifier: Modifier = Modifier) {
    val sp = MaterialTheme.spacing
    val motion = MaterialTheme.motion
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(sp.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PageIndicator(current = state.pageIndex, total = state.pages.size)
        AnimatedContent(
            targetState = state.page.actionKind(),
            transitionSpec = {
                fadeIn(tween(motion.durationMedium1)) togetherWith fadeOut(tween(motion.durationMedium1))
            },
            label = ACTIONS_ANIMATION_LABEL,
        ) { kind ->
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(sp.sm)) {
                when (kind) {
                    ActionKind.Next ->
                        NextButton(state = state, callbacks = callbacks, modifier = Modifier.fillMaxWidth())
                    ActionKind.Permissions -> {
                        PermissionsContinueButton(callbacks = callbacks, modifier = Modifier.fillMaxWidth())
                        NotNowButton(callbacks = callbacks, modifier = Modifier.align(Alignment.CenterHorizontally))
                        PoweredBy(modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                    ActionKind.Privacy -> {
                        if (state.saveFailed) SaveFailedText()
                        AllowButton(state = state, callbacks = callbacks, modifier = Modifier.fillMaxWidth())
                        ContinueChoicesButton(state = state, callbacks = callbacks, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

/** Expanded footer: "Powered by Mifos" at the start; Back and the page's buttons at the end, side by side. */
@Composable
internal fun ExpandedFooter(state: OnboardingState, callbacks: OnboardingCallbacks, modifier: Modifier = Modifier) {
    val sp = MaterialTheme.spacing
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(sp.sm)) {
        if (state.page == OnboardingPage.Privacy && state.saveFailed) SaveFailedText()
        // The two finishing buttons get a row of their own, equally wide — a narrow content panel cannot fit them
        // beside Back, and neither may be pushed out of view.
        if (state.page.actionKind() == ActionKind.Privacy) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sp.sm)) {
                ContinueChoicesButton(state = state, callbacks = callbacks, modifier = Modifier.weight(1f))
                AllowButton(state = state, callbacks = callbacks, modifier = Modifier.weight(1f))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sp.sm),
        ) {
            PoweredBy()
            Spacer(Modifier.weight(1f))
            if (!state.isFirstPage) {
                TextButton(
                    onClick = { callbacks.onAction(OnboardingAction.Previous) },
                    enabled = !state.saving,
                    modifier = Modifier.testTag(OnboardingTestTags.BACK),
                ) {
                    Text(stringResource(Res.string.feature_onboarding_back))
                }
            }
            when (state.page.actionKind()) {
                ActionKind.Next -> NextButton(state = state, callbacks = callbacks)
                ActionKind.Permissions -> {
                    NotNowButton(callbacks = callbacks)
                    PermissionsContinueButton(callbacks = callbacks)
                }
                // Above, in their own row.
                ActionKind.Privacy -> Unit
            }
        }
    }
}

@Composable
private fun NextButton(state: OnboardingState, callbacks: OnboardingCallbacks, modifier: Modifier = Modifier) {
    Button(
        onClick = { callbacks.onAction(OnboardingAction.Next) },
        modifier = modifier.heightIn(min = ButtonHeight).testTag(OnboardingTestTags.NEXT),
    ) {
        Text(
            stringResource(
                if (state.isLastIntro) {
                    Res.string.feature_onboarding_get_started
                } else {
                    Res.string.feature_onboarding_next
                },
            ),
        )
    }
}

@Composable
private fun PermissionsContinueButton(callbacks: OnboardingCallbacks, modifier: Modifier = Modifier) {
    Button(
        onClick = { callbacks.onAction(OnboardingAction.PermissionsDone) },
        modifier = modifier.heightIn(min = ButtonHeight).testTag(OnboardingTestTags.PERMISSIONS_CONTINUE),
    ) {
        Text(stringResource(Res.string.feature_onboarding_continue))
    }
}

@Composable
private fun NotNowButton(callbacks: OnboardingCallbacks, modifier: Modifier = Modifier) {
    TextButton(
        onClick = { callbacks.onAction(OnboardingAction.PermissionsDone) },
        modifier = modifier.testTag(OnboardingTestTags.PERMISSIONS_NOT_NOW),
    ) {
        Text(stringResource(Res.string.feature_onboarding_not_now))
    }
}

@Composable
private fun AllowButton(state: OnboardingState, callbacks: OnboardingCallbacks, modifier: Modifier = Modifier) {
    Button(
        onClick = { callbacks.onAction(OnboardingAction.AllowAll) },
        enabled = !state.saving,
        modifier = modifier.heightIn(min = ButtonHeight).testTag(OnboardingTestTags.ALLOW_GET_STARTED),
    ) {
        Text(stringResource(Res.string.feature_onboarding_allow_get_started))
    }
}

/** Equally visible, never buried: refusing must be as easy as agreeing. */
@Composable
private fun ContinueChoicesButton(
    state: OnboardingState,
    callbacks: OnboardingCallbacks,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = { callbacks.onAction(OnboardingAction.ContinueWithChoices) },
        enabled = !state.saving,
        modifier = modifier.heightIn(min = ButtonHeight).testTag(OnboardingTestTags.CONTINUE_CHOICES),
    ) {
        Text(
            stringResource(
                if (state.anyShared) {
                    Res.string.feature_onboarding_continue_choices
                } else {
                    Res.string.feature_onboarding_continue_without
                },
            ),
        )
    }
}

@Composable
private fun SaveFailedText() {
    Text(
        text = stringResource(Res.string.feature_onboarding_save_failed),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag(OnboardingTestTags.SAVE_FAILED),
    )
}

@Composable
private fun PoweredBy(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.feature_onboarding_powered_by),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.testTag(OnboardingTestTags.POWERED_BY),
    )
}

// ─────────────────────────────── page tables ───────────────────────────────

/** Which buttons a page's bar shows. */
internal enum class ActionKind { Next, Permissions, Privacy }

internal fun OnboardingPage.actionKind(): ActionKind = when (this) {
    OnboardingPage.Permissions -> ActionKind.Permissions
    OnboardingPage.Privacy -> ActionKind.Privacy
    else -> ActionKind.Next
}
