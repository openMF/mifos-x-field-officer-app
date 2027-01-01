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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.layout.AdaptivePreview
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.applock.AutoLockTimer
import kpt.core.model.applock.BiometricMethod

/*
 * @Preview siblings for the device-free render tier — one per approved D3 Stitch frame
 * (idea-layer/mockups/appLock/stitch/), each at its frame's size. The Stitch tablet frames are 840dp wide, which is
 * M3 expanded; they draw the md: (medium) layout, so their previews render medium at 720dp.
 */

private val irving = Officer(firstName = "Irving", initials = "IZ", username = "fieldofficer", tenant = "mifos-bank-1")

private val setup = AppLockState(mode = LockMode.Setup, step = LockStep.Create, officer = irving)
private val unlock = AppLockState(
    mode = LockMode.Unlock,
    step = LockStep.Locked,
    officer = irving,
    biometricAvailable = true,
    biometricEnabled = true,
)
private val security = AppLockState(
    mode = LockMode.Security,
    step = LockStep.Security,
    officer = irving,
    biometricAvailable = true,
    biometricEnabled = true,
    autoLock = AutoLockTimer.M1,
    maxAutoLock = AutoLockTimer.M1,
)

@Composable
private fun Frame(state: AppLockState, width: Dp = 412.dp, height: Dp = 884.dp) {
    AdaptivePreview(width = width, height = height) {
        KptTheme(darkTheme = false) {
            AppLockContent(state = state, onAction = {})
        }
    }
}

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockSetPasscodePreview() = Frame(setup.copy(entered = 2))

@Preview(widthDp = 720, heightDp = 1024)
@Composable
internal fun AppLockSetPasscodeMediumPreview() = Frame(setup.copy(entered = 2), 720.dp, 1024.dp)

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockConfirmPasscodePreview() = Frame(setup.copy(step = LockStep.Confirm, entered = 3))

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockConfirmMismatchPreview() = Frame(setup.copy(message = PadMessage.Mismatch))

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockBiometricOfferPreview() = Frame(setup.copy(step = LockStep.BiometricOffer))

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockLockedPreview() = Frame(unlock)

@Preview(widthDp = 720, heightDp = 1024)
@Composable
internal fun AppLockLockedMediumPreview() = Frame(unlock.copy(method = BiometricMethod.TOUCH_ID), 720.dp, 1024.dp)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun AppLockLockedExpandedPreview() = Frame(unlock.copy(method = BiometricMethod.TOUCH_ID), 1280.dp, 1024.dp)

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockPasscodeEntryPreview() = Frame(unlock.copy(step = LockStep.Passcode))

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun AppLockPasscodeEntryExpandedPreview() = Frame(unlock.copy(step = LockStep.Passcode), 1280.dp, 1024.dp)

@Preview(widthDp = 412, heightDp = 944)
@Composable
internal fun AppLockPasscodeWrongPreview() =
    Frame(unlock.copy(step = LockStep.Passcode, message = PadMessage.Wrong(attemptsLeft = 3)), height = 944.dp)

@Preview(widthDp = 412, heightDp = 1004)
@Composable
internal fun AppLockBiometricChangedPreview() =
    Frame(unlock.copy(step = LockStep.Passcode, biometricChanged = true), height = 1004.dp)

@Preview(widthDp = 412, heightDp = 944)
@Composable
internal fun AppLockSigningOutPreview() =
    Frame(unlock.copy(step = LockStep.Passcode, signingOut = true), height = 944.dp)

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockSecurityPreview() = Frame(security)

@Preview(widthDp = 720, heightDp = 1024)
@Composable
internal fun AppLockSecurityMediumPreview() = Frame(security, 720.dp, 1024.dp)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun AppLockSecurityExpandedPreview() = Frame(security, 1280.dp, 1024.dp)

@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun AppLockChangePasscodePreview() = Frame(security.copy(step = LockStep.Current, entered = 1))
