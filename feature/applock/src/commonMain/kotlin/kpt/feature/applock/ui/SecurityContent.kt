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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.designsystem.layout.currentWindowWidth
import kpt.core.base.ui.AppInfo
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.applock.AutoLockTimer
import kpt.feature.applock.generated.resources.Res
import kpt.feature.applock.generated.resources.feature_applock_autolock_1m
import kpt.feature.applock.generated.resources.feature_applock_autolock_30s
import kpt.feature.applock.generated.resources.feature_applock_autolock_5m
import kpt.feature.applock.generated.resources.feature_applock_autolock_5s
import kpt.feature.applock.generated.resources.feature_applock_autolock_header
import kpt.feature.applock.generated.resources.feature_applock_autolock_immediately
import kpt.feature.applock.generated.resources.feature_applock_biometric_switch
import kpt.feature.applock.generated.resources.feature_applock_cd_back
import kpt.feature.applock.generated.resources.feature_applock_change_passcode
import kpt.feature.applock.generated.resources.feature_applock_change_title
import kpt.feature.applock.generated.resources.feature_applock_confirm_title
import kpt.feature.applock.generated.resources.feature_applock_create_title
import kpt.feature.applock.generated.resources.feature_applock_current_title
import kpt.feature.applock.generated.resources.feature_applock_mismatch
import kpt.feature.applock.generated.resources.feature_applock_policy_note
import kpt.feature.applock.generated.resources.feature_applock_prompt_reason
import kpt.feature.applock.generated.resources.feature_applock_security_title
import kpt.feature.applock.generated.resources.feature_applock_wrong_attempts
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › Security (frame 10) and its Change passcode steps (frame 06 --change): a 64dp top bar over a 600dp
 * centred column at every size class (ui.yaml#layout.security_mode). No brand band and no credit here — it is a
 * settings sub-screen.
 */
@Composable
internal fun SecurityContent(state: AppLockState, onAction: (AppLockAction) -> Unit, modifier: Modifier = Modifier) {
    val changing = state.step != LockStep.Security
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        SecurityTopBar(
            title = stringResource(
                if (changing) Res.string.feature_applock_change_title else Res.string.feature_applock_security_title,
            ),
            onBack = { onAction(AppLockAction.Back) },
        )
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
            if (changing) ChangePasscode(state, onAction) else SecurityList(state, onAction)
        }
    }
}

/** `header`: h-16, border-b outline-variant/60, the back button 48dp at -12dp, title-lg — within the 600dp column. */
@Composable
private fun SecurityTopBar(title: String, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag(AppLockTestTags.SECURITY_TOP_BAR),
    ) {
        Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) {
                    Icon(
                        imageVector = AppIcons.Back,
                        contentDescription = stringResource(Res.string.feature_applock_cd_back),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.offset(x = (-12).dp),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
}

/**
 * `main`: px-4 py-6 md:py-8, gap-8 — "Lock the app" (title-sm on-surface-variant) over the timer radios (min-h 48,
 * body-lg; looser than the policy at 38%) and the policy note, then the biometric switch and Change passcode rows
 * (min-h 56).
 */
@Composable
private fun SecurityList(state: AppLockState, onAction: (AppLockAction) -> Unit) {
    val compact = currentWindowWidth() == WindowWidth.Compact
    val reason = stringResource(Res.string.feature_applock_prompt_reason, AppInfo.appDisplayName)
    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = if (compact) 24.dp else 32.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        Column(
            modifier = Modifier.testTag(AppLockTestTags.AUTOLOCK),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.feature_applock_autolock_header),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
                AutoLockTimer.entries.forEach { timer ->
                    TimerRow(
                        timer = timer,
                        selected = timer == state.autoLock,
                        allowed = timer <= state.maxAutoLock,
                        onSelect = { onAction(AppLockAction.SetAutoLock(timer)) },
                    )
                }
                if (AutoLockTimer.entries.any { it > state.maxAutoLock }) {
                    Text(
                        text = stringResource(Res.string.feature_applock_policy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        // A sibling of the radio group in the frame: the section's gap-2, then pt-1.
                        modifier = Modifier.padding(top = 12.dp).testTag(AppLockTestTags.POLICY_NOTE),
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (state.biometricAvailable) {
                SettingRow(
                    label = stringResource(Res.string.feature_applock_biometric_switch),
                    onClick = { onAction(AppLockAction.SetBiometric(!state.biometricEnabled, reason)) },
                    role = Role.Switch,
                    modifier = Modifier.testTag(AppLockTestTags.BIOMETRIC_SWITCH),
                ) {
                    Switch(
                        checked = state.biometricEnabled,
                        onCheckedChange = null,
                        thumbContent = if (state.biometricEnabled) {
                            { Icon(AppIcons.Check, contentDescription = null, Modifier.size(SwitchDefaults.IconSize)) }
                        } else {
                            null
                        },
                    )
                }
            }
            SettingRow(
                label = stringResource(Res.string.feature_applock_change_passcode),
                onClick = { onAction(AppLockAction.ChangePasscode) },
                role = Role.Button,
                modifier = Modifier.testTag(AppLockTestTags.CHANGE_PASSCODE),
            ) {
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun TimerRow(timer: AutoLockTimer, selected: Boolean, allowed: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, enabled = allowed, role = Role.RadioButton, onClick = onSelect)
            .alpha(if (allowed) 1f else DISABLED_ALPHA)
            .padding(vertical = 8.dp)
            .testTag(AppLockTestTags.autolock(timer.name)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(TIMER_LABELS.getValue(timer)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        RadioButton(selected = selected, onClick = null, enabled = allowed, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingRow(
    label: String,
    onClick: () -> Unit,
    role: Role,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = role, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/**
 * Change passcode (frame 06 --change): px-4 py-8, centred — the step's title (headline-md), the dots, the pad (`pt-2`)
 * with `gap-8`; a mismatch or a wrong current passcode is said under the dots.
 */
@Composable
private fun ChangePasscode(state: AppLockState, onAction: (AppLockAction) -> Unit) {
    val title = when (state.step) {
        LockStep.Current -> Res.string.feature_applock_current_title
        LockStep.Confirm -> Res.string.feature_applock_confirm_title
        else -> Res.string.feature_applock_create_title
    }
    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(AppLockTestTags.PASSCODE_TITLE),
        )
        if (state.step == LockStep.Create) PasscodeLengthChips(state.length, state.entered == 0, onAction)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PasscodeDots(
                entered = state.entered,
                length = state.length,
                error = state.message != null,
                shake = state.shake,
            )
            state.message?.let { message ->
                Text(
                    text = when (message) {
                        PadMessage.Mismatch -> stringResource(Res.string.feature_applock_mismatch)
                        is PadMessage.Wrong -> pluralStringResource(
                            Res.plurals.feature_applock_wrong_attempts,
                            message.attemptsLeft,
                            message.attemptsLeft,
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag(AppLockTestTags.PASSCODE_MESSAGE),
                )
            }
        }
        FittedNumberPad(
            keySize = 72.dp,
            columnGap = 24.dp,
            enabled = !state.signingOut,
            onKey = { onAction(AppLockAction.Key(it)) },
            onBackspace = { onAction(AppLockAction.Backspace) },
            modifier = Modifier.weight(1f, fill = false).padding(top = 8.dp),
        )
    }
}

private const val DISABLED_ALPHA = 0.38f

private val TIMER_LABELS = mapOf(
    AutoLockTimer.IMMEDIATELY to Res.string.feature_applock_autolock_immediately,
    AutoLockTimer.S5 to Res.string.feature_applock_autolock_5s,
    AutoLockTimer.S30 to Res.string.feature_applock_autolock_30s,
    AutoLockTimer.M1 to Res.string.feature_applock_autolock_1m,
    AutoLockTimer.M5 to Res.string.feature_applock_autolock_5m,
)
