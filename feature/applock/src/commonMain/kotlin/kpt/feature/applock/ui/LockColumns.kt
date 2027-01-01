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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.ui.AppInfo
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.applock.AppLockPolicy
import kpt.core.model.applock.BiometricMethod
import kpt.core.ui.components.PoweredByMifos
import kpt.feature.applock.generated.resources.Res
import kpt.feature.applock.generated.resources.feature_applock_account_line
import kpt.feature.applock.generated.resources.feature_applock_biometric_body
import kpt.feature.applock.generated.resources.feature_applock_biometric_changed
import kpt.feature.applock.generated.resources.feature_applock_biometric_title
import kpt.feature.applock.generated.resources.feature_applock_cd_length
import kpt.feature.applock.generated.resources.feature_applock_confirm_body
import kpt.feature.applock.generated.resources.feature_applock_confirm_title
import kpt.feature.applock.generated.resources.feature_applock_create_body
import kpt.feature.applock.generated.resources.feature_applock_create_title
import kpt.feature.applock.generated.resources.feature_applock_data_wiped
import kpt.feature.applock.generated.resources.feature_applock_forgot
import kpt.feature.applock.generated.resources.feature_applock_keyboard_hint
import kpt.feature.applock.generated.resources.feature_applock_length
import kpt.feature.applock.generated.resources.feature_applock_locked_out
import kpt.feature.applock.generated.resources.feature_applock_method_face_id
import kpt.feature.applock.generated.resources.feature_applock_method_fingerprint
import kpt.feature.applock.generated.resources.feature_applock_method_passkey
import kpt.feature.applock.generated.resources.feature_applock_method_touch_id
import kpt.feature.applock.generated.resources.feature_applock_method_windows_hello
import kpt.feature.applock.generated.resources.feature_applock_mismatch
import kpt.feature.applock.generated.resources.feature_applock_not_now
import kpt.feature.applock.generated.resources.feature_applock_not_you
import kpt.feature.applock.generated.resources.feature_applock_prompt_reason
import kpt.feature.applock.generated.resources.feature_applock_switch_account
import kpt.feature.applock.generated.resources.feature_applock_turn_on
import kpt.feature.applock.generated.resources.feature_applock_unlock_with
import kpt.feature.applock.generated.resources.feature_applock_use_passcode
import kpt.feature.applock.generated.resources.feature_applock_welcome
import kpt.feature.applock.generated.resources.feature_applock_welcome_no_name
import kpt.feature.applock.generated.resources.feature_applock_wrong_attempts
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * locked (frame 05): `gap-8` — the avatar and the greeting (`gap-4`), then the platform unlock and "Use passcode
 * instead" (`gap-3`). Centred on a phone; start-aligned on the tablet and wide frames.
 */
@Composable
internal fun LockedColumn(
    state: AppLockState,
    width: WindowWidth,
    onAction: (AppLockAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val start = width != WindowWidth.Compact
    val align = if (start) Alignment.Start else Alignment.CenterHorizontally
    val reason = stringResource(Res.string.feature_applock_prompt_reason, AppInfo.appDisplayName)
    Column(modifier = modifier, horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // No-account fallback (the template demo has no login): the avatar + account line only render when an
            // account identity is present; a fork with sign-in supplies one.
            if (state.officer.initials.isNotBlank()) Avatar(state.officer.initials)
            Column(horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Welcome(state.officer.firstName, if (start) TextAlign.Start else TextAlign.Center)
                if (state.officer.username.isNotBlank()) {
                    Text(
                        text = stringResource(
                            Res.string.feature_applock_account_line,
                            state.officer.username,
                            state.officer.tenant,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag(AppLockTestTags.ACCOUNT),
                    )
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = align,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // w-full py-1, then the h-10 rounded-full primary button: an 18dp icon, gap-2, label-lg.
            PillButton(
                text = stringResource(Res.string.feature_applock_unlock_with, methodName(state.method)),
                icon = methodIcon(state.method),
                onClick = { onAction(AppLockAction.UnlockBiometric(reason)) },
                modifier = Modifier.padding(vertical = 4.dp).testTag(AppLockTestTags.UNLOCK_BIOMETRIC),
            )
            LinkButton(
                text = stringResource(Res.string.feature_applock_use_passcode),
                onClick = { onAction(AppLockAction.UsePasscode) },
                // Tablet / wide: px-3 -ml-3, so the label lines up with the column's edge.
                modifier = (if (start) Modifier.offset(x = (-12).dp) else Modifier)
                    .testTag(AppLockTestTags.USE_PASSCODE),
                horizontalPadding = if (start) 12.dp else 16.dp,
            )
        }
    }
}

/**
 * passcode_entry / passcode_wrong / biometric_changed / signing_out (frames 06–09): `gap-5` (`gap-6` at the expanded
 * size class) — avatar and greeting (`gap-3`), the notice, the dots with their message (`gap-2`), the pad and
 * "Forgot passcode?". The wide frame adds the keyboard hint under it.
 */
@Composable
internal fun PasscodeColumn(
    state: AppLockState,
    width: WindowWidth,
    onAction: (AppLockAction) -> Unit,
    modifier: Modifier = Modifier,
    centred: Boolean = false,
) {
    val expanded = width == WindowWidth.Expanded
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        // Without the brand band (a short phone) the spare height sits evenly above and below, not all at the end.
        verticalArrangement = Arrangement.spacedBy(
            if (expanded) 24.dp else 20.dp,
            if (centred) Alignment.CenterVertically else Alignment.Top,
        ),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.officer.initials.isNotBlank()) Avatar(state.officer.initials)
            Welcome(state.officer.firstName, TextAlign.Center)
        }
        if (state.biometricChanged) BiometricChangedNotice()
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PasscodeDots(
                entered = state.entered,
                length = state.length,
                error = state.message != null,
                shake = state.shake,
            )
            state.message?.let { PadMessageText(it) }
        }
        FittedNumberPad(
            keySize = if (expanded) 64.dp else 72.dp,
            columnGap = if (expanded) 20.dp else 24.dp,
            enabled = state.padEnabled,
            onKey = { onAction(AppLockAction.Key(it)) },
            onBackspace = { onAction(AppLockAction.Backspace) },
            modifier = Modifier.weight(1f, fill = false),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LinkButton(
                text = stringResource(Res.string.feature_applock_forgot),
                onClick = { onAction(AppLockAction.Forgot) },
                enabled = !state.signingOut,
                modifier = Modifier.testTag(AppLockTestTags.FORGOT),
            )
            if (expanded) {
                Text(
                    text = stringResource(Res.string.feature_applock_keyboard_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * set_passcode / confirm_passcode / confirm_mismatch (frames 01–03): `gap-6` — the title over its line (`gap-1`; the
 * mismatch replaces the line in the error colour), the dots, and the pad (`pt-2`).
 */
@Composable
internal fun SetPasscodeColumn(
    state: AppLockState,
    width: WindowWidth,
    onAction: (AppLockAction) -> Unit,
    modifier: Modifier = Modifier,
    centred: Boolean = false,
) {
    val expanded = width == WindowWidth.Expanded
    val confirming = state.step == LockStep.Confirm
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        // Without the brand band (a short phone) the spare height sits evenly above and below, not all at the end.
        verticalArrangement = Arrangement.spacedBy(
            24.dp,
            if (centred) Alignment.CenterVertically else Alignment.Top,
        ),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Headline(
                text = stringResource(if (confirming) CONFIRM_TITLE else CREATE_TITLE),
                modifier = Modifier.testTag(AppLockTestTags.PASSCODE_TITLE),
            )
            val message = state.message
            if (message != null) {
                PadMessageText(message)
            } else {
                Text(
                    text = if (confirming) stringResource(CONFIRM_BODY, state.length) else stringResource(CREATE_BODY),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        // data_wiped: setup after the wipe threshold explains why the passcode is being set again.
        if (state.wipedNotice && !confirming) DataWipedNotice()
        if (!confirming) PasscodeLengthChips(state.length, enabled = state.entered == 0, onAction = onAction)
        PasscodeDots(
            entered = state.entered,
            length = state.length,
            error = state.message != null,
            shake = state.shake,
        )
        FittedNumberPad(
            keySize = if (expanded) 64.dp else 72.dp,
            columnGap = if (expanded) 20.dp else 24.dp,
            enabled = state.padEnabled,
            onKey = { onAction(AppLockAction.Key(it)) },
            onBackspace = { onAction(AppLockAction.Backspace) },
            modifier = Modifier.weight(1f, fill = false).padding(top = 8.dp),
        )
    }
}

/**
 * passcode_length: the officer picks how many digits the new passcode has ([AppLockPolicy.PASSCODE_LENGTHS]). Locked
 * once the first digit is typed — the length can't change under a half-typed passcode.
 */
@Composable
internal fun PasscodeLengthChips(length: Int, enabled: Boolean, onAction: (AppLockAction) -> Unit) {
    val description = stringResource(Res.string.feature_applock_cd_length)
    Row(
        modifier = Modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppLockPolicy.PASSCODE_LENGTHS.forEach { option ->
            FilterChip(
                selected = option == length,
                onClick = { onAction(AppLockAction.SetLength(option)) },
                enabled = enabled,
                label = { Text(stringResource(Res.string.feature_applock_length, option)) },
                modifier = Modifier.testTag(AppLockTestTags.length(option)),
            )
        }
    }
}

/**
 * biometric_offer (frame 04): `gap-6` — a 96dp primary-container circle with the 48dp method icon, the title over
 * body-lg (`gap-2`). Its buttons are [BiometricOfferActions].
 */
@Composable
internal fun BiometricOfferColumn(state: AppLockState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Box(
            modifier = Modifier.size(96.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = methodIcon(state.method),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(48.dp),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Headline(
                text = stringResource(Res.string.feature_applock_biometric_title, methodName(state.method)),
                modifier = Modifier.testTag(AppLockTestTags.BIOMETRIC_TITLE),
            )
            Text(
                text = stringResource(Res.string.feature_applock_biometric_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag(AppLockTestTags.BIOMETRIC_BODY),
            )
        }
    }
}

/**
 * The offer's buttons (frame 04): their own block in `main`, just above the footer — not under the text — so on a
 * phone the text is centred and the buttons sit at the bottom. `w-full flex-col gap-2 pt-6`.
 */
@Composable
internal fun BiometricOfferActions(onAction: (AppLockAction) -> Unit, modifier: Modifier = Modifier) {
    val reason = stringResource(Res.string.feature_applock_prompt_reason, AppInfo.appDisplayName)
    Column(modifier = modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PillButton(
            text = stringResource(Res.string.feature_applock_turn_on),
            icon = null,
            onClick = { onAction(AppLockAction.TurnOnBiometric(reason)) },
            modifier = Modifier.testTag(AppLockTestTags.TURN_ON),
        )
        LinkButton(
            text = stringResource(Res.string.feature_applock_not_now),
            onClick = { onAction(AppLockAction.NotNow) },
            modifier = Modifier.fillMaxWidth().testTag(AppLockTestTags.NOT_NOW),
        )
    }
}

/**
 * `footer`: in unlock, "Not {name}? Sign in with another account" (body-sm, the link label-md primary) over the fixed
 * credit (`gap-2`); setup shows only the credit. pt-8 under the lock, pt-6 wide, pt-4 under a pad, pt-3 in setup.
 */
@Composable
internal fun LockFooter(
    state: AppLockState,
    width: WindowWidth,
    onAction: (AppLockAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unlock = state.mode == LockMode.Unlock
    val top = when {
        !unlock -> 12.dp
        state.step == LockStep.Locked -> 32.dp
        width == WindowWidth.Expanded -> 24.dp
        else -> 16.dp
    }
    val start = unlock && state.step == LockStep.Locked && width != WindowWidth.Compact
    Column(
        modifier = modifier.padding(top = top),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // "Not {name}? Sign in with another account" is an account affordance — only when a fork has an account.
        if (unlock && state.officer.firstName.isNotBlank()) {
            Row(
                modifier = if (start) Modifier.fillMaxWidth() else Modifier,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.feature_applock_not_you, state.officer.firstName) + " ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(Res.string.feature_applock_switch_account),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(enabled = !state.signingOut) { onAction(AppLockAction.SwitchAccount) }
                        .testTag(AppLockTestTags.SWITCH_ACCOUNT),
                )
            }
        }
        PoweredByMifos(modifier = Modifier.testTag(AppLockTestTags.POWERED_BY))
    }
}

/** avatar: a 64dp primary-container circle with the officer's initials in title-lg. */
@Composable
private fun Avatar(initials: String) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .testTag(AppLockTestTags.AVATAR),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun Welcome(firstName: String, align: TextAlign) {
    Headline(
        // No-account fallback: greet with the app name instead of a dangling "Welcome back,".
        text = if (firstName.isBlank()) {
            stringResource(Res.string.feature_applock_welcome_no_name)
        } else {
            stringResource(Res.string.feature_applock_welcome, firstName)
        },
        align = align,
        modifier = Modifier.testTag(AppLockTestTags.WELCOME),
    )
}

@Composable
private fun Headline(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Center) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = align,
        modifier = modifier,
    )
}

/** The line under the dots for every [PadMessage] — shared by the lock and Settings › Security pads. */
@Composable
internal fun padMessageText(message: PadMessage): String = when (message) {
    PadMessage.Mismatch -> stringResource(Res.string.feature_applock_mismatch)
    is PadMessage.Wrong -> pluralStringResource(
        Res.plurals.feature_applock_wrong_attempts,
        message.attemptsLeft,
        message.attemptsLeft,
    )
    // locked_out: the FailedAttemptTracker delay as m:ss, re-rendered every second by the view model.
    is PadMessage.LockedOut -> stringResource(
        Res.string.feature_applock_locked_out,
        formatCountdown(message.remainingSeconds),
        message.attemptsBeforeWipe,
    )
}

/** `m:ss` — 29 → "0:29", 300 → "5:00". */
internal fun formatCountdown(seconds: Int): String {
    val minutes = seconds / SECONDS_PER_MINUTE
    val rest = seconds % SECONDS_PER_MINUTE
    return "$minutes:${rest.toString().padStart(2, '0')}"
}

private const val SECONDS_PER_MINUTE = 60

/** passcode_message in the error colour, announced politely. */
@Composable
private fun PadMessageText(message: PadMessage) {
    Text(
        text = padMessageText(message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(AppLockTestTags.PASSCODE_MESSAGE),
    )
}

/**
 * biometric_changed_notice: surface-container-high, px-4 py-3.5, a 24dp primary icon, body-md. Square: the frame's
 * `rounded-DEFAULT` is not a Tailwind class, so the approved render has no rounding (ui.yaml says 12dp; the frame
 * wins).
 */
@Composable
private fun BiometricChangedNotice() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(AppLockTestTags.BIOMETRIC_CHANGED),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = AppIcons.FingerprintOutlined,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp).size(24.dp),
        )
        Text(
            text = stringResource(Res.string.feature_applock_biometric_changed),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * data_wiped: the error-container notice on Create after the SecureWiper ran at the wipe threshold. Same chrome as
 * [BiometricChangedNotice] without the icon — the colour carries the severity.
 */
@Composable
private fun DataWipedNotice() {
    Text(
        text = stringResource(Res.string.feature_applock_data_wiped),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(AppLockTestTags.DATA_WIPED),
    )
}

/** button-primary: w-full h-10 px-6 rounded-full primary, label-lg, an optional 18dp leading icon (gap-2). */
@Composable
private fun PillButton(text: String, icon: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 24.dp),
        modifier = modifier.fillMaxWidth().height(40.dp),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Box(Modifier.size(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** The text buttons: min-h-[48px] h-10 px-4 rounded-full, label-lg primary. */
@Composable
private fun LinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalPadding: Dp = 16.dp,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** ui.yaml#unlock_button.label_by_platform. */
@Composable
internal fun methodName(method: BiometricMethod): String = stringResource(METHOD_NAMES.getValue(method))

/** ui.yaml#unlock_button.leading_icon_by_platform. */
internal fun methodIcon(method: BiometricMethod): ImageVector = when (method) {
    BiometricMethod.FINGERPRINT, BiometricMethod.TOUCH_ID -> AppIcons.FingerprintOutlined
    BiometricMethod.FACE_ID, BiometricMethod.WINDOWS_HELLO -> AppIcons.FaceOutlined
    BiometricMethod.PASSKEY -> AppIcons.KeyOutlined
}

private val METHOD_NAMES: Map<BiometricMethod, StringResource> = mapOf(
    BiometricMethod.FINGERPRINT to Res.string.feature_applock_method_fingerprint,
    BiometricMethod.FACE_ID to Res.string.feature_applock_method_face_id,
    BiometricMethod.TOUCH_ID to Res.string.feature_applock_method_touch_id,
    BiometricMethod.WINDOWS_HELLO to Res.string.feature_applock_method_windows_hello,
    BiometricMethod.PASSKEY to Res.string.feature_applock_method_passkey,
)

private val CREATE_TITLE = Res.string.feature_applock_create_title
private val CREATE_BODY = Res.string.feature_applock_create_body
private val CONFIRM_TITLE = Res.string.feature_applock_confirm_title
private val CONFIRM_BODY = Res.string.feature_applock_confirm_body
