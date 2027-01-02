/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.signin.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.layout.AdaptivePreview
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.designsystem.theme.KptTheme

/*
 * @Preview siblings for the device-free CMP render tier: `AndroidComposablePreviewScanner` discovers these from
 * commonMain and renders them off `desktopTest`. One per approved D2 Stitch frame (mockups/signin/stitch): the empty
 * form at phone, tablet and wide widths, and each state at phone and wide. `SignInScreen` resolves its ViewModel
 * through Koin, so the stateless `SignInContent` is previewed. Host, tenant and usernames are the frames' fixture
 * values, not app copy — `// i18n:skip`.
 */

// i18n:skip — preview fixtures (the frames' demo server)
private val previewState = SignInState()

/**
 * One frame at the Stitch frame's own size, in the light theme the frames are drawn in — pinned, so a golden never
 * depends on the recording machine's dark-mode setting. Phone 412x884 and wide 1280x1024 are the frames' sizes; the
 * tablet frame is 840 wide, which M3 already counts as expanded (ui.yaml uses M3 breakpoints), so medium renders at
 * 720.
 */
@Composable
private fun Frame(state: SignInState, width: WindowWidth = WindowWidth.Compact) {
    val (w, h) = when (width) {
        WindowWidth.Compact -> 412.dp to 884.dp
        WindowWidth.Medium -> 720.dp to 1024.dp
        WindowWidth.Expanded -> 1280.dp to 1024.dp
    }
    AdaptivePreview(width = w, height = h) {
        KptTheme(darkTheme = false) {
            SignInContent(
                state = state,
                onAction = {},
                onUpdateServerConfig = {},
                host = "apis.mifos.community",
                tenant = "mifos-bank-1",
            )
        }
    }
}

/** 01 — the empty form, phone. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SignInContentPreview() = Frame(previewState)

/** 01 — tablet: the 280dp banner, a centred 480dp column. */
@Preview(widthDp = 720, heightDp = 1024)
@Composable
internal fun SignInContentMediumPreview() = Frame(previewState, WindowWidth.Medium)

/** 01 — wide: the 40% brand pane, a 400dp column. */
@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun SignInContentExpandedPreview() = Frame(previewState, WindowWidth.Expanded)

/** The app lock signed the officer out after 5 wrong passcodes. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SignInContentSignedOutPreview() = Frame(previewState.copy(showSignedOutNotice = true))

private val submittingState =
    previewState.copy(username = "fieldofficer", password = "password12345", isSubmitting = true)

/** 02 — the Mifos overlay over the form. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SignInContentSubmittingPreview() = Frame(submittingState)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun SignInContentSubmittingExpandedPreview() = Frame(submittingState, WindowWidth.Expanded)

private val validationErrorState = previewState.copy(username = "abc", error = SignInError.UsernameTooShort)

/** 03 — a field rule failed: 2dp error border, filled error icon, the rule under the field. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SignInContentValidationErrorPreview() = Frame(validationErrorState)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun SignInContentValidationErrorExpandedPreview() = Frame(validationErrorState, WindowWidth.Expanded)

private val transportErrorState = previewState.copy(
    username = "fieldofficer",
    password = "password12345",
    error = SignInError.Rejected,
    failedAttempts = 3,
)

/** 04 — the server said no: an in-form message and the attempts left. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SignInContentTransportErrorPreview() = Frame(transportErrorState)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun SignInContentTransportErrorExpandedPreview() = Frame(transportErrorState, WindowWidth.Expanded)

private val offlineState = previewState.copy(isOffline = true)

/** 05 — no connection: a first sign-in needs the server. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SignInContentOfflinePreview() = Frame(offlineState)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun SignInContentOfflineExpandedPreview() = Frame(offlineState, WindowWidth.Expanded)

private val lockedOutState = previewState.copy(
    username = "fieldofficer",
    password = "password12345",
    isLockedOut = true,
    failedAttempts = 5,
    error = SignInError.LockedOut,
)

/** 06 — paused after 5 failures; Sign in disabled, the server still reachable. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SignInContentLockedOutPreview() = Frame(lockedOutState)

@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun SignInContentLockedOutExpandedPreview() = Frame(lockedOutState, WindowWidth.Expanded)
