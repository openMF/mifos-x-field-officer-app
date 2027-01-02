/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.signin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.designsystem.layout.currentWindowWidth
import kpt.core.base.platform.LocalUrlLauncher
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.AppInfo
import kpt.core.designsystem.icon.AppIcons
import kpt.core.domain.validation.CredentialRules
import kpt.core.model.config.AppOrg
import kpt.core.model.config.AppOrgLinks
import kpt.core.model.config.AppPrivacyConfig
import kpt.core.ui.components.AppProgressIndicatorOverlay
import kpt.core.ui.components.BrandBand
import kpt.core.ui.components.BrandPane
import kpt.core.ui.components.PoweredByMifos
import kpt.feature.signin.generated.resources.Res
import kpt.feature.signin.generated.resources.feature_signin_attempts_left
import kpt.feature.signin.generated.resources.feature_signin_cd_hide_password
import kpt.feature.signin.generated.resources.feature_signin_cd_password_error
import kpt.feature.signin.generated.resources.feature_signin_cd_show_password
import kpt.feature.signin.generated.resources.feature_signin_cd_username_error
import kpt.feature.signin.generated.resources.feature_signin_consent
import kpt.feature.signin.generated.resources.feature_signin_error_offline
import kpt.feature.signin.generated.resources.feature_signin_error_password_length
import kpt.feature.signin.generated.resources.feature_signin_error_rejected
import kpt.feature.signin.generated.resources.feature_signin_error_unreachable
import kpt.feature.signin.generated.resources.feature_signin_error_username_length
import kpt.feature.signin.generated.resources.feature_signin_locked_out
import kpt.feature.signin.generated.resources.feature_signin_login
import kpt.feature.signin.generated.resources.feature_signin_offline_first
import kpt.feature.signin.generated.resources.feature_signin_password
import kpt.feature.signin.generated.resources.feature_signin_privacy_policy
import kpt.feature.signin.generated.resources.feature_signin_server_link
import kpt.feature.signin.generated.resources.feature_signin_server_section
import kpt.feature.signin.generated.resources.feature_signin_set_instance
import kpt.feature.signin.generated.resources.feature_signin_signed_out_attempts
import kpt.feature.signin.generated.resources.feature_signin_terms
import kpt.feature.signin.generated.resources.feature_signin_title
import kpt.feature.signin.generated.resources.feature_signin_username
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Sign-in screen — the approved D2 design (MIFOSAC-858, variant C).
 *
 * **UI source: the Stitch frames under `idea-layer/mockups/signin/stitch/`** (phone, tablet, wide and the five
 * states), the highest design tier on disk (RULE-UI-SOURCE-001 US9). Every size, gap, radius, colour role and type
 * token below is the frame's own value — the tailwind class it came from is named beside it — on the D1 theme the
 * frames are drawn in (core/designsystem Color.kt + Type.kt#appTypography).
 *
 * One screen for every window (ui.yaml#layout.responsive), branching on the M3 window size class:
 *  - compact  (<600dp): a 240dp indigo band (brand at the start, the field officer at the end) over the form;
 *  - medium   (600–839dp): the same band at 280dp, the form a centred 480dp column 48dp below it;
 *  - expanded (≥840dp): a 40% (max 560dp) indigo start pane with the brand, the field officer and three fact rows;
 *    the form a 400dp column centred in the end pane.
 *
 * Errors are inline, never a snackbar (frames 04–06): a rejected or unreachable sign-in is an error-container
 * message inside the form, the lockout and the app-lock sign-out are error-container banners under the title, and
 * no connection is a surface-container banner above it. Submitting shows the Mifos progress overlay (NFR-PROG-01).
 */
@Composable
fun SignInScreen(
    onLoggedIn: () -> Unit,
    onUpdateServerConfig: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignInViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    // The Server row reflects the instance saved on the server-config screen — re-collected here so
    // returning from that screen shows the value just saved (vm-stream-idiom: exposed, not copied into state).
    val serverState by viewModel.server.state.collectAsStateWithLifecycle(ScreenState.Loading)
    val serverConfig = (serverState as? ScreenState.Content)?.data

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                SignInEvent.LoggedIn -> onLoggedIn()
            }
        }
    }

    val urlLauncher = LocalUrlLauncher.current
    SignInContent(
        state = state,
        onAction = { viewModel.actionChannel.trySend(it) },
        onUpdateServerConfig = onUpdateServerConfig,
        host = serverConfig?.endPoint.orEmpty(),
        tenant = serverConfig?.tenant.orEmpty(),
        // In-app (Custom Tabs / SFSafariViewController), from generated config — never a literal URL.
        onOpenTerms = { AppOrgLinks["terms"]?.let(urlLauncher::launchInApp) },
        onOpenPrivacyPolicy = { urlLauncher.launchInApp(AppPrivacyConfig.PRIVACY_POLICY_URL) },
        modifier = modifier,
    )
}

@Composable
internal fun SignInContent(
    state: SignInState,
    onAction: (SignInAction) -> Unit,
    onUpdateServerConfig: () -> Unit,
    modifier: Modifier = Modifier,
    host: String = "",
    tenant: String = "",
    onOpenTerms: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
) {
    val width = currentWindowWidth()
    // ui.yaml#components.password_field: whether the characters are on screen is a property of this rendering,
    // not of the sign-in attempt, and it must not survive into the session.
    var passwordVisible by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag(SignInTestTags.SCREEN),
    ) {
        val windowWidth = maxWidth
        val windowHeight = maxHeight
        val form: @Composable (Modifier) -> Unit = { contentModifier ->
            FormPane(
                state = state,
                width = width,
                passwordVisible = passwordVisible,
                onPasswordVisibleChange = { passwordVisible = it },
                onAction = onAction,
                onUpdateServerConfig = onUpdateServerConfig,
                onOpenTerms = onOpenTerms,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                modifier = contentModifier,
                host = host,
                tenant = tenant,
            )
        }
        if (width == WindowWidth.Expanded) {
            // lg:flex-row — aside lg:w-[40%] lg:max-w-[560px], main flex-1.
            Row(Modifier.fillMaxSize()) {
                BrandPane(
                    Modifier.fillMaxHeight().width(min(windowWidth * 0.4f, 560.dp)).testTag(SignInTestTags.BRAND_PANE),
                )
                form(Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(WindowInsets.statusBars))
            }
        } else {
            val bandHeight = if (width == WindowWidth.Medium) 280.dp else 240.dp
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BrandBand(width = width, modifier = Modifier.testTag(SignInTestTags.BAND))
                // main flex-1: the consent block sits at the bottom of the window, below the fold only when the form
                // itself is taller than the window.
                val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                form(Modifier.fillMaxWidth().heightIn(min = windowHeight - bandHeight - statusBar))
            }
        }

        // NFR-PROG-01: the app's one progress indicator, over the whole screen while the credential check runs.
        // Every terminal state (success, error, offline) clears `isSubmitting`, so it is never user-dismissed.
        if (state.isSubmitting) {
            AppProgressIndicatorOverlay(modifier = Modifier.fillMaxSize().testTag(SignInTestTags.PROGRESS_OVERLAY))
        }
    }
}

/** "{app} · {organisation}"; the app name alone when the profile names no organisation. */
internal fun brandLine(appName: String, orgName: String): String =
    if (orgName.isBlank()) appName else "$appName · $orgName"

// ───────────────────────────────────────────────────── form pane ─────────────────────────────────────────────────────

/**
 * `main`: px-4 md:px-6, pt-6 md:pt-12 lg:pt-8, pb-4; the content column (max 480dp md, 400dp lg) with gap-8, then
 * the footer (pt-8). On expanded the content is centred vertically (lg:my-auto) with the footer at the bottom.
 */
@Composable
private fun FormPane(
    state: SignInState,
    width: WindowWidth,
    passwordVisible: Boolean,
    onPasswordVisibleChange: (Boolean) -> Unit,
    onAction: (SignInAction) -> Unit,
    onUpdateServerConfig: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier,
    host: String = "",
    tenant: String = "",
) {
    val columnMax = when (width) {
        WindowWidth.Compact -> Dp.Unspecified
        WindowWidth.Medium -> 480.dp
        WindowWidth.Expanded -> 400.dp
    }
    // The cap first, then fill: fillMaxWidth() before widthIn(max) would pin the width to the whole pane.
    val column = (if (columnMax == Dp.Unspecified) Modifier else Modifier.widthIn(max = columnMax)).fillMaxWidth()
    val side = if (width == WindowWidth.Compact) 16.dp else 24.dp
    val top = when (width) {
        WindowWidth.Compact -> 24.dp
        WindowWidth.Medium -> 48.dp
        WindowWidth.Expanded -> 32.dp
    }
    val expanded = width == WindowWidth.Expanded

    BoxWithConstraints(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (expanded) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .heightIn(min = minHeight)
                .padding(horizontal = side)
                .padding(top = top, bottom = 16.dp)
                // Edge to edge: keep the credit above the gesture bar and the form above the keyboard (device-found
                // 2026-12-09 — "Powered by Mifos Initiative" sat under the navigation bar).
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (expanded) Spacer(Modifier.height(0.dp))
            FormColumn(
                state = state,
                passwordVisible = passwordVisible,
                onPasswordVisibleChange = onPasswordVisibleChange,
                onAction = onAction,
                onUpdateServerConfig = onUpdateServerConfig,
                modifier = column,
                host = host,
                tenant = tenant,
            )
            Footer(
                onOpenTerms = onOpenTerms,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                modifier = column.padding(top = 32.dp),
            )
        }
    }
}

@Composable
private fun FormColumn(
    state: SignInState,
    passwordVisible: Boolean,
    onPasswordVisibleChange: (Boolean) -> Unit,
    onAction: (SignInAction) -> Unit,
    onUpdateServerConfig: () -> Unit,
    modifier: Modifier = Modifier,
    host: String = "",
    tenant: String = "",
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(32.dp)) {
        // Frame 05: a standing condition above the header — a first sign-in on this device needs the server.
        if (state.isOffline) {
            Notice(
                icon = AppIcons.CloudOffOutlined,
                text = stringResource(Res.string.feature_signin_offline_first),
                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                content = MaterialTheme.colorScheme.onSurface,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(SignInTestTags.OFFLINE_NOTICE),
            )
        }

        // header gap-1: "Sign in" headline-md on-surface, then "{app} · {organisation}" body-md on-surface-variant.
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.feature_signin_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(SignInTestTags.TITLE),
            )
            Text(
                text = brandLine(AppInfo.appDisplayName, AppOrg.NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(SignInTestTags.BRAND_LINE),
            )
        }

        // Frame 06 (and the app lock's sign-out): error-container banners between the header and the form.
        if (state.showSignedOutNotice) {
            Notice(
                icon = AppIcons.LockOutlined,
                text = stringResource(Res.string.feature_signin_signed_out_attempts),
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.testTag(SignInTestTags.SIGNED_OUT_NOTICE),
            )
        }
        if (state.isLockedOut) {
            Notice(
                icon = AppIcons.LockOutlined,
                text = stringResource(Res.string.feature_signin_locked_out),
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.testTag(SignInTestTags.LOCKOUT_NOTICE),
            )
        }

        // form gap-4.
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val usernameInvalid = state.error == SignInError.UsernameTooShort
            SignInTextField(
                value = state.username,
                onValueChange = { onAction(SignInAction.UsernameChanged(it)) },
                label = stringResource(Res.string.feature_signin_username),
                leadingIcon = AppIcons.PersonOutlined,
                readOnly = state.isSubmitting,
                // Fineract usernames are case-sensitive; an IME's word capitalisation turned `fieldofficer` into
                // `Fieldofficer` and the server rejected it.
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                error = if (usernameInvalid) {
                    stringResource(Res.string.feature_signin_error_username_length, CredentialRules.MIN_USERNAME_LENGTH)
                } else {
                    null
                },
                errorIconDescription = stringResource(Res.string.feature_signin_cd_username_error),
                errorIconTag = SignInTestTags.USERNAME_ERROR_ICON,
                modifier = Modifier.fillMaxWidth().testTag(SignInTestTags.USERNAME),
            )

            val passwordInvalid = state.error == SignInError.PasswordTooShort
            SignInTextField(
                value = state.password,
                onValueChange = { onAction(SignInAction.PasswordChanged(it)) },
                label = stringResource(Res.string.feature_signin_password),
                leadingIcon = AppIcons.LockOutlined,
                readOnly = state.isSubmitting,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    keyboardType = KeyboardType.Password,
                ),
                // Masking never depends on the trailing slot: an error that replaces the toggle must not reveal the
                // password at the moment the officer is told it is wrong.
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                error = if (passwordInvalid) {
                    stringResource(Res.string.feature_signin_error_password_length, CredentialRules.MIN_PASSWORD_LENGTH)
                } else {
                    null
                },
                errorIconDescription = stringResource(Res.string.feature_signin_cd_password_error),
                errorIconTag = SignInTestTags.PASSWORD_ERROR_ICON,
                trailing = {
                    // w-12 h-12 rounded-full, a 24dp visibility icon in on-surface-variant.
                    IconButton(
                        onClick = { onPasswordVisibleChange(!passwordVisible) },
                        // pr-1 after the 48dp button in the frame: 1dp nearer the edge than M3's trailing slot.
                        modifier = Modifier.offset(x = (-1).dp).testTag(SignInTestTags.PASSWORD_TOGGLE),
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                AppIcons.VisibilityOffOutlined
                            } else {
                                AppIcons.VisibilityOutlined
                            },
                            contentDescription = stringResource(
                                if (passwordVisible) {
                                    Res.string.feature_signin_cd_hide_password
                                } else {
                                    Res.string.feature_signin_cd_show_password
                                },
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag(SignInTestTags.PASSWORD),
            )

            // Frame 04: a rejected or unreachable sign-in is a message IN the form, with the attempts left under it
            // as the lockout nears. Fields keep their values.
            state.error?.transportMessage?.let { message ->
                Notice(
                    icon = AppIcons.ErrorOutlined,
                    text = stringResource(message),
                    detail = if (state.isApproachingLockout) {
                        stringResource(Res.string.feature_signin_attempts_left, state.attemptsRemaining)
                    } else {
                        null
                    },
                    container = MaterialTheme.colorScheme.errorContainer,
                    content = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.testTag(SignInTestTags.TRANSPORT_ERROR),
                )
            }

            // pt-2; the M3 filled button, h-10 rounded-full, label-lg. Disabled, never hidden, while submitting or
            // locked out — removing it would shift the layout under the officer's thumb.
            Button(
                onClick = { onAction(SignInAction.Submit) },
                enabled = !state.isSubmitting && !state.isLockedOut,
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(40.dp).testTag(SignInTestTags.SUBMIT),
            ) {
                Text(
                    text = stringResource(Res.string.feature_signin_login),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        // The Server section: where this sign-in goes, reachable in every state — a wrong server is exactly when
        // sign-in keeps failing.
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.feature_signin_server_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ServerRow(host = host, tenant = tenant, onClick = onUpdateServerConfig)
        }
    }
}

/** M3 two-line list item: min-h-[72px] px-2 py-2 rounded-DEFAULT gap-4; 40dp primary-container tile, chevron. */
@Composable
private fun ServerRow(host: String, tenant: String, onClick: () -> Unit) {
    val label = stringResource(Res.string.feature_signin_server_link, tenant)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .padding(8.dp)
            .testTag(SignInTestTags.INSTANCE_CHIP),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.CloudQueue,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            // A blank host is the first-run case: the row says what it DOES rather than showing an empty line.
            Text(
                text = if (host.isBlank()) stringResource(Res.string.feature_signin_set_instance) else tenant,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (host.isNotBlank()) {
                Text(
                    text = host,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** flex items-start gap-3 p-4 rounded-DEFAULT, a 24dp icon, body-md text (+ a body-sm detail line, gap-1). */
@Composable
private fun Notice(
    icon: ImageVector,
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    iconTint: Color = content,
    detail: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(container)
            .padding(16.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = text, style = MaterialTheme.typography.bodyMedium, color = content)
            if (detail != null) {
                Text(text = detail, style = MaterialTheme.typography.bodySmall, color = content)
            }
        }
    }
}

/**
 * The frames' outlined field: h-14 (56dp), rounded-xs (4dp), a 1dp outline that is 2dp in primary when focused and
 * 2dp in error when invalid; the 24dp leading icon in on-surface-variant; a filled error icon replaces the trailing
 * slot when invalid; the message below in body-sm error (px-4, gap-1). M3's decoration box with the frames' border
 * thicknesses — the stock OutlinedTextField draws an invalid field at 1dp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignInTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    readOnly: Boolean,
    keyboardOptions: KeyboardOptions,
    error: String?,
    errorIconDescription: String,
    errorIconTag: String,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors()
    val isError = error != null
    // The frames' input is a plain 16/24 body-lg line inside a 56dp box; Material's line-height alignment would
    // stretch Outfit's line by 2dp and the field to 58.
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        color = MaterialTheme.colorScheme.onSurface,
        lineHeightStyle = null,
        platformStyle = null,
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        readOnly = readOnly,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
        modifier = modifier.heightIn(min = 56.dp),
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                // The frame's input sits at pl-0 while its label is inset px-1, so typed text starts 2dp before the
                // label; M3 aligns the two. Measured against frame 04 (2026-12-09).
                innerTextField = { Box(Modifier.offset(x = (-2).dp)) { innerTextField() } },
                enabled = true,
                singleLine = true,
                visualTransformation = visualTransformation,
                interactionSource = interactionSource,
                isError = isError,
                label = { Text(label) },
                // The frame's slot, not M3's centred 48dp one: pl-3.5 icon pr-3, so the icon sits 3dp further in and
                // the text starts 1dp later (measured against the frame, 2026-12-09).
                leadingIcon = {
                    Box(modifier = Modifier.width(49.dp).height(48.dp), contentAlignment = Alignment.CenterStart) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            modifier = Modifier.padding(start = 15.dp).size(24.dp),
                        )
                    }
                },
                trailingIcon = when {
                    isError -> {
                        {
                            Icon(
                                imageVector = AppIcons.ErrorFilled,
                                contentDescription = errorIconDescription,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(24.dp).testTag(errorIconTag),
                            )
                        }
                    }
                    else -> trailing
                },
                supportingText = error?.let { message ->
                    { Text(text = message, style = MaterialTheme.typography.bodySmall) }
                },
                colors = colors,
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = true,
                        isError = isError,
                        interactionSource = interactionSource,
                        colors = colors,
                        shape = RoundedCornerShape(4.dp),
                        focusedBorderThickness = 2.dp,
                        unfocusedBorderThickness = if (isError) 2.dp else 1.dp,
                    )
                },
            )
        },
    )
}

// ───────────────────────────────────────────────────── footer ─────────────────────────────────────────────────────

/** footer pt-8 flex-col items-center gap-2: the consent line, then the fixed Mifos credit. */
@Composable
private fun Footer(onOpenTerms: () -> Unit, onOpenPrivacyPolicy: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ConsentText(onOpenTerms = onOpenTerms, onOpenPrivacyPolicy = onOpenPrivacyPolicy)
        PoweredByMifos(modifier = Modifier.testTag(SignInTestTags.POWERED_BY))
    }
}

/** "By signing in you accept our Terms & Conditions and Privacy Policy." — both names are in-app links. */
@Composable
internal fun ConsentText(onOpenTerms: () -> Unit, onOpenPrivacyPolicy: () -> Unit, modifier: Modifier = Modifier) {
    val terms = stringResource(Res.string.feature_signin_terms)
    val policy = stringResource(Res.string.feature_signin_privacy_policy)
    val sentence = stringResource(Res.string.feature_signin_consent, terms, policy)
    // text-light-primary underline underline-offset-2.
    val linkStyle = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    val text = buildAnnotatedString {
        // Find each link inside the LOCALIZED sentence, so a locale that orders them differently still links the
        // right words.
        var cursor = 0
        listOf(terms to onOpenTerms, policy to onOpenPrivacyPolicy)
            .map { (label, open) -> Triple(sentence.indexOf(label), label, open) }
            .filter { it.first >= 0 }
            .sortedBy { it.first }
            .forEach { (start, label, open) ->
                append(sentence.substring(cursor, start))
                withLink(LinkAnnotation.Clickable(tag = label, styles = linkStyle) { open() }) { append(label) }
                cursor = start + label.length
            }
        append(sentence.substring(cursor))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.testTag(SignInTestTags.CONSENT),
    )
}

/** The in-form message for a failure that is about reaching or convincing the server, not about a field. */
private val SignInError.transportMessage: StringResource?
    get() = when (this) {
        SignInError.Rejected -> Res.string.feature_signin_error_rejected
        SignInError.Unreachable -> Res.string.feature_signin_error_unreachable
        SignInError.Offline -> Res.string.feature_signin_error_offline
        // The lock has its own banner; field errors render on their field.
        SignInError.LockedOut, SignInError.UsernameTooShort, SignInError.PasswordTooShort -> null
    }
