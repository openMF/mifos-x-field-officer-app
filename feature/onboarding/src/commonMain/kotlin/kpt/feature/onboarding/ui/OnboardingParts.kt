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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import kpt.core.base.designsystem.theme.motion
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.spacing
import kpt.core.model.config.AppOrgLinks
import kpt.core.ui.components.AppLottieHero
import kpt.feature.onboarding.generated.resources.Res
import kpt.feature.onboarding.generated.resources.feature_onboarding_allow
import kpt.feature.onboarding.generated.resources.feature_onboarding_allowed
import kpt.feature.onboarding.generated.resources.feature_onboarding_capture_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_capture_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_desk_approve_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_desk_approve_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_desk_glance_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_desk_glance_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_desk_notifications_denied
import kpt.feature.onboarding.generated.resources.feature_onboarding_desk_notifications_reason
import kpt.feature.onboarding.generated.resources.feature_onboarding_desk_offline_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_desk_offline_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_download_on_app_store
import kpt.feature.onboarding.generated.resources.feature_onboarding_get_it_on_google_play
import kpt.feature.onboarding.generated.resources.feature_onboarding_offline_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_offline_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_open_settings
import kpt.feature.onboarding.generated.resources.feature_onboarding_page_of
import kpt.feature.onboarding.generated.resources.feature_onboarding_perm_camera
import kpt.feature.onboarding.generated.resources.feature_onboarding_perm_camera_reason
import kpt.feature.onboarding.generated.resources.feature_onboarding_perm_denied
import kpt.feature.onboarding.generated.resources.feature_onboarding_perm_location
import kpt.feature.onboarding.generated.resources.feature_onboarding_perm_location_reason
import kpt.feature.onboarding.generated.resources.feature_onboarding_perm_notifications
import kpt.feature.onboarding.generated.resources.feature_onboarding_perm_notifications_reason
import kpt.feature.onboarding.generated.resources.feature_onboarding_permissions_later
import kpt.feature.onboarding.generated.resources.feature_onboarding_permissions_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_planned_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_planned_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_privacy_lead
import kpt.feature.onboarding.generated.resources.feature_onboarding_privacy_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_role_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_role_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_scan_to_install
import kpt.feature.onboarding.generated.resources.feature_onboarding_scan_to_install_a11y
import kpt.feature.onboarding.generated.resources.feature_onboarding_skip
import kpt.feature.onboarding.generated.resources.feature_onboarding_skip_a11y
import kpt.feature.onboarding.generated.resources.feature_onboarding_step_of
import kpt.feature.onboarding.generated.resources.feature_onboarding_web_app_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_web_app_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_web_browser_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_web_browser_title
import kpt.feature.onboarding.generated.resources.feature_onboarding_web_role_body
import kpt.feature.onboarding.generated.resources.feature_onboarding_web_role_title
import kpt.feature.onboarding.generated.resources.onboarding_capture_hero
import kpt.feature.onboarding.generated.resources.onboarding_desk_approve_hero
import kpt.feature.onboarding.generated.resources.onboarding_desk_glance_hero
import kpt.feature.onboarding.generated.resources.onboarding_desk_offline_hero
import kpt.feature.onboarding.generated.resources.onboarding_google_play_badge
import kpt.feature.onboarding.generated.resources.onboarding_offline_hero
import kpt.feature.onboarding.generated.resources.onboarding_permissions_hero
import kpt.feature.onboarding.generated.resources.onboarding_planned_hero
import kpt.feature.onboarding.generated.resources.onboarding_privacy_hero
import kpt.feature.onboarding.generated.resources.onboarding_role_hero
import kpt.feature.onboarding.generated.resources.onboarding_web_app_hero
import kpt.feature.onboarding.generated.resources.onboarding_web_browser_hero
import kpt.feature.onboarding.generated.resources.onboarding_web_role_hero
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The institution logo beside its name. */

/** The install QR code on the web step 3. */
private val QrSize: Dp = 112.dp // design-token:skip — Stitch QR size

/** The official Google Play badge keeps its own proportions (646x250). */
private val StoreBadgeHeight: Dp = 48.dp // design-token:skip — store badge height

/** A permission row's tonal icon circle. */
private val PermissionIconSize: Dp = 40.dp // design-token:skip — M3 list-item leading avatar

/** Animation debug label (Compose tooling only), not shown to anyone. */
private const val PERMISSION_ANIMATION_LABEL = "onboarding-permission" // i18n:skip — tooling label

/** Stepper connector and circle outline. */
private val HairlineWidth: Dp = 1.dp // design-token:skip — hairline

// ─────────────────────────────── hero ───────────────────────────────

/**
 * The page's hero: the Stitch key frame with its Lottie overlay ([AppLottieHero], core/ui), decorative. Compact
 * crops the intro heroes from the bottom (the character's feet stay on the ground) and the small heroes from the
 * top (her face and phone stay in view); the expanded panel crops from the centre.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun OnboardingHero(
    page: OnboardingPage,
    reduceMotion: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val overlay = page.overlayFile()
    AppLottieHero(
        keyframe = painterResource(page.keyframe()),
        overlay = overlay?.let { file ->
            { LottieCompositionSpec.JsonString(Res.readBytes("files/onboarding/$file.json").decodeToString()) }
        },
        animate = !reduceMotion,
        alignment = when {
            !compact -> Alignment.Center
            page.hasSmallHero() -> Alignment.TopCenter
            else -> Alignment.BottomCenter
        },
        modifier = modifier
            .background(MaterialTheme.colorScheme.primaryContainer)
            .testTag(if (page.hasSmallHero()) OnboardingTestTags.HERO_SMALL else OnboardingTestTags.HERO),
    )
}

// ─────────────────────────────── top row ───────────────────────────────

/** Compact: Skip at the top end, drawn over the hero. No logo — the hero carries the page (operator 2026-12-07). */
@Composable
internal fun OnboardingTopRow(page: OnboardingPage, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = MaterialTheme.spacing.xxxl),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (page.showsSkip()) OnboardingSkip(onSkip = onSkip)
    }
}

@Composable
internal fun OnboardingSkip(onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val skipA11y = stringResource(Res.string.feature_onboarding_skip_a11y)
    // Same pill as the institution row: Skip is drawn over the light hero art in both themes.
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = OVER_HERO_ALPHA),
        shape = CircleShape,
        modifier = modifier,
    ) {
        TextButton(
            onClick = onSkip,
            modifier = Modifier.testTag(OnboardingTestTags.SKIP).semantics { contentDescription = skipA11y },
        ) {
            Text(stringResource(Res.string.feature_onboarding_skip))
        }
    }
}

/** Opacity of the pills drawn over the hero art — enough for text contrast, light enough to keep the art. */
private const val OVER_HERO_ALPHA = 0.85f

// ─────────────────────────────── progress ───────────────────────────────

/** Compact: dots, the current page drawn as a wide pill. Not focusable — announced as "Page n of N". */
@Composable
internal fun PageIndicator(current: Int, total: Int, modifier: Modifier = Modifier) {
    val sp = MaterialTheme.spacing
    val description = stringResource(Res.string.feature_onboarding_page_of, current + 1, total)
    Row(
        modifier = modifier
            .testTag(OnboardingTestTags.PAGE_INDICATOR)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(sp.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .height(sp.sm)
                    .width(if (index == current) sp.xl else sp.sm)
                    .clip(CircleShape)
                    .background(
                        if (index == current) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
            )
        }
    }
}

/** Expanded: 1 · 2 · 3 · 4, the current step filled. Not focusable — announced as "Step n of N". */
@Composable
internal fun OnboardingStepper(current: Int, total: Int, modifier: Modifier = Modifier) {
    val sp = MaterialTheme.spacing
    val description = stringResource(Res.string.feature_onboarding_step_of, current + 1, total)
    Row(
        modifier = modifier
            .testTag(OnboardingTestTags.STEPPER)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(sp.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            if (index > 0) {
                Box(
                    Modifier
                        .width(sp.lg)
                        .height(HairlineWidth)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
            val active = index == current
            Box(
                modifier = Modifier
                    .size(sp.xl)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                    .border(HairlineWidth, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = (index + 1).toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

// ─────────────────────────────── page body ───────────────────────────────

/**
 * The page's text and rows: intro copy (plus the desktop notifications row or the web install block), Before you
 * start, or the privacy choices. The page's buttons live in the bottom bar / footer.
 */
@Composable
internal fun ColumnScope.PageBody(state: OnboardingState, callbacks: OnboardingCallbacks, expanded: Boolean) {
    when (val page = state.page) {
        OnboardingPage.Permissions -> PermissionsPage(state = state, callbacks = callbacks)
        OnboardingPage.Privacy -> PrivacyPage(state = state, callbacks = callbacks, expanded = expanded)
        else -> {
            IntroText(page = page, expanded = expanded)
            when (page) {
                OnboardingPage.DeskOffline -> PermissionRow(
                    permission = OnboardingPermission.Notifications,
                    status = state.statusOf(OnboardingPermission.Notifications),
                    icon = AppIcons.OutlinedNotifications,
                    label = stringResource(Res.string.feature_onboarding_perm_notifications),
                    reason = stringResource(Res.string.feature_onboarding_desk_notifications_reason),
                    deniedText = stringResource(Res.string.feature_onboarding_desk_notifications_denied),
                    callbacks = callbacks,
                    testTag = OnboardingTestTags.DESKTOP_NOTIFICATIONS,
                )
                OnboardingPage.WebApp -> InstallTheApp(onOpenUrl = callbacks.onOpenUrl)
                else -> Unit
            }
        }
    }
}

/** Title (a heading) and body, announced together when the page settles. */
@Composable
internal fun IntroText(page: OnboardingPage, expanded: Boolean, modifier: Modifier = Modifier) {
    val sp = MaterialTheme.spacing
    val (title, body) = page.copyText()
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(sp.md),
    ) {
        Text(
            text = stringResource(title),
            // 32sp on a phone, larger on the wide split layout (Stitch: 40sp).
            style = if (expanded) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag(OnboardingTestTags.TITLE).semantics { heading() },
        )
        Text(
            text = stringResource(body),
            style = if (expanded) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(OnboardingTestTags.BODY),
        )
    }
}

/** "Before you start": one row per permission, each asked on its own and never blocking. */
@Composable
internal fun PermissionsPage(state: OnboardingState, callbacks: OnboardingCallbacks, modifier: Modifier = Modifier) {
    val sp = MaterialTheme.spacing
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(sp.lg)) {
        PermissionsPageContent(state = state, callbacks = callbacks)
    }
}

@Composable
private fun ColumnScope.PermissionsPageContent(state: OnboardingState, callbacks: OnboardingCallbacks) {
    val sp = MaterialTheme.spacing
    val denied = stringResource(Res.string.feature_onboarding_perm_denied)
    Text(
        text = stringResource(Res.string.feature_onboarding_permissions_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.testTag(OnboardingTestTags.PERMISSIONS_TITLE).semantics { heading() },
    )
    Column(verticalArrangement = Arrangement.spacedBy(sp.sm)) {
        PermissionRow(
            permission = OnboardingPermission.Location,
            status = state.statusOf(OnboardingPermission.Location),
            icon = AppIcons.LocationOn,
            label = stringResource(Res.string.feature_onboarding_perm_location),
            reason = stringResource(Res.string.feature_onboarding_perm_location_reason),
            deniedText = denied,
            callbacks = callbacks,
            testTag = OnboardingTestTags.PERMISSION_LOCATION,
        )
        PermissionRow(
            permission = OnboardingPermission.Camera,
            status = state.statusOf(OnboardingPermission.Camera),
            icon = AppIcons.Camera,
            label = stringResource(Res.string.feature_onboarding_perm_camera),
            reason = stringResource(Res.string.feature_onboarding_perm_camera_reason),
            deniedText = denied,
            callbacks = callbacks,
            testTag = OnboardingTestTags.PERMISSION_CAMERA,
        )
        PermissionRow(
            permission = OnboardingPermission.Notifications,
            status = state.statusOf(OnboardingPermission.Notifications),
            icon = AppIcons.OutlinedNotifications,
            label = stringResource(Res.string.feature_onboarding_perm_notifications),
            reason = stringResource(Res.string.feature_onboarding_perm_notifications_reason),
            deniedText = denied,
            callbacks = callbacks,
            testTag = OnboardingTestTags.PERMISSION_NOTIFICATIONS,
        )
    }
    Text(
        text = stringResource(Res.string.feature_onboarding_permissions_later),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * One permission: tonal icon, name, reason, and Allow — which becomes a check once granted. A refusal says how to
 * turn it on later; a refusal only the system settings can undo also offers Settings. Nothing here blocks moving on.
 */
@Composable
internal fun PermissionRow(
    permission: OnboardingPermission,
    status: OnboardingPermissionStatus,
    icon: ImageVector,
    label: String,
    reason: String,
    deniedText: String,
    callbacks: OnboardingCallbacks,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val sp = MaterialTheme.spacing
    val motion = MaterialTheme.motion
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth().testTag(testTag),
    ) {
        Column(modifier = Modifier.padding(sp.md), verticalArrangement = Arrangement.spacedBy(sp.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sp.md)) {
                Box(
                    modifier = Modifier
                        .size(PermissionIconSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Allow morphs into the check when granted (durationMedium1).
                AnimatedContent(
                    targetState = status == OnboardingPermissionStatus.Granted,
                    transitionSpec = {
                        fadeIn(tween(motion.durationMedium1)) togetherWith fadeOut(tween(motion.durationMedium1))
                    },
                    label = PERMISSION_ANIMATION_LABEL,
                ) { granted ->
                    if (granted) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(sp.xs),
                        ) {
                            Icon(
                                imageVector = AppIcons.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = stringResource(Res.string.feature_onboarding_allowed),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    } else if (status != OnboardingPermissionStatus.DeniedPermanently) {
                        FilledTonalButton(onClick = { callbacks.onRequestPermission(permission) }) {
                            Text(stringResource(Res.string.feature_onboarding_allow))
                        }
                    }
                }
            }
            if (status == OnboardingPermissionStatus.Denied || status == OnboardingPermissionStatus.DeniedPermanently) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = deniedText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).testTag(OnboardingTestTags.PERMISSION_DENIED),
                    )
                    if (status == OnboardingPermissionStatus.DeniedPermanently) {
                        TextButton(
                            onClick = { callbacks.onOpenAppSettings(permission) },
                            modifier = Modifier.testTag(OnboardingTestTags.OPEN_SETTINGS),
                        ) {
                            Text(stringResource(Res.string.feature_onboarding_open_settings))
                        }
                    }
                }
            }
        }
    }
}

/** Web step 3: the store badges (a badge with no configured link is not drawn) and the install QR code. */
@Composable
internal fun InstallTheApp(onOpenUrl: (String) -> Unit, modifier: Modifier = Modifier) {
    val sp = MaterialTheme.spacing
    val play = AppOrgLinks["play_store"]
    val appStore = AppOrgLinks["app_store"]
    val product = AppOrgLinks["product"]
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(sp.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sp.lg),
        ) {
            Column(
                modifier = Modifier.weight(1f).testTag(OnboardingTestTags.STORE_BADGES),
                verticalArrangement = Arrangement.spacedBy(sp.sm),
            ) {
                if (play != null) {
                    val label = stringResource(Res.string.feature_onboarding_get_it_on_google_play)
                    Image(
                        painter = painterResource(Res.drawable.onboarding_google_play_badge),
                        contentDescription = label,
                        modifier = Modifier
                            .height(StoreBadgeHeight)
                            .clickable(role = Role.Button, onClickLabel = label) { onOpenUrl(play) },
                    )
                }
                if (appStore != null) {
                    OutlinedButton(onClick = { onOpenUrl(appStore) }) {
                        Text(stringResource(Res.string.feature_onboarding_download_on_app_store))
                    }
                }
            }
            if (product != null) {
                val qrA11y = stringResource(Res.string.feature_onboarding_scan_to_install_a11y)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(sp.xs),
                ) {
                    Image(
                        painter = rememberQrCodePainter(product),
                        contentDescription = qrA11y,
                        modifier = Modifier
                            .size(QrSize)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(sp.xs)
                            .testTag(OnboardingTestTags.INSTALL_QR),
                    )
                    Text(
                        text = stringResource(Res.string.feature_onboarding_scan_to_install),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun OnboardingPage.keyframe(): DrawableResource = when (this) {
    OnboardingPage.Offline -> Res.drawable.onboarding_offline_hero
    OnboardingPage.Planned -> Res.drawable.onboarding_planned_hero
    OnboardingPage.Capture -> Res.drawable.onboarding_capture_hero
    OnboardingPage.Role -> Res.drawable.onboarding_role_hero
    OnboardingPage.Permissions -> Res.drawable.onboarding_permissions_hero
    OnboardingPage.DeskGlance -> Res.drawable.onboarding_desk_glance_hero
    OnboardingPage.DeskApprove -> Res.drawable.onboarding_desk_approve_hero
    OnboardingPage.DeskOffline -> Res.drawable.onboarding_desk_offline_hero
    OnboardingPage.WebBrowser -> Res.drawable.onboarding_web_browser_hero
    OnboardingPage.WebRole -> Res.drawable.onboarding_web_role_hero
    OnboardingPage.WebApp -> Res.drawable.onboarding_web_app_hero
    OnboardingPage.Privacy -> Res.drawable.onboarding_privacy_hero
}

/** The overlay file under composeResources/files/onboarding/; the privacy hero is still by design. */
private fun OnboardingPage.overlayFile(): String? = when (this) {
    OnboardingPage.Offline -> "offline"
    OnboardingPage.Planned -> "planned"
    OnboardingPage.Capture -> "capture"
    OnboardingPage.Role -> "role"
    OnboardingPage.Permissions -> "permissions"
    OnboardingPage.DeskGlance -> "desk_glance"
    OnboardingPage.DeskApprove -> "desk_approve"
    OnboardingPage.DeskOffline -> "desk_offline"
    OnboardingPage.WebBrowser -> "browser"
    OnboardingPage.WebRole -> "role_web"
    OnboardingPage.WebApp -> "phone_web"
    OnboardingPage.Privacy -> null
}

private fun OnboardingPage.copyText(): Pair<StringResource, StringResource> = when (this) {
    OnboardingPage.Offline -> Res.string.feature_onboarding_offline_title to Res.string.feature_onboarding_offline_body
    OnboardingPage.Planned -> Res.string.feature_onboarding_planned_title to Res.string.feature_onboarding_planned_body
    OnboardingPage.Capture -> Res.string.feature_onboarding_capture_title to Res.string.feature_onboarding_capture_body
    OnboardingPage.Role -> Res.string.feature_onboarding_role_title to Res.string.feature_onboarding_role_body
    OnboardingPage.DeskGlance ->
        Res.string.feature_onboarding_desk_glance_title to Res.string.feature_onboarding_desk_glance_body
    OnboardingPage.DeskApprove ->
        Res.string.feature_onboarding_desk_approve_title to Res.string.feature_onboarding_desk_approve_body
    OnboardingPage.DeskOffline ->
        Res.string.feature_onboarding_desk_offline_title to Res.string.feature_onboarding_desk_offline_body
    OnboardingPage.WebBrowser ->
        Res.string.feature_onboarding_web_browser_title to Res.string.feature_onboarding_web_browser_body
    OnboardingPage.WebRole ->
        Res.string.feature_onboarding_web_role_title to Res.string.feature_onboarding_web_role_body
    OnboardingPage.WebApp -> Res.string.feature_onboarding_web_app_title to Res.string.feature_onboarding_web_app_body
    // Before you start and privacy render their own layouts; never reached.
    OnboardingPage.Permissions, OnboardingPage.Privacy ->
        Res.string.feature_onboarding_privacy_title to Res.string.feature_onboarding_privacy_lead
}
