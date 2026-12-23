/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.registry

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cmp.navigation.generated.resources.Res
import cmp.navigation.generated.resources.cd_notifications
import cmp.navigation.generated.resources.cd_search
import cmp.navigation.generated.resources.profile
import cmp.navigation.generated.resources.settings
import cmp.navigation.generated.resources.shell_status_offline
import cmp.navigation.generated.resources.shell_status_online
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.AppInfo
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.session.SessionRepository
import kpt.core.designsystem.generated.resources.topbarlogo
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.DesignToken
import kpt.core.designsystem.theme.finance
import kpt.core.model.objects.users.User
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kpt.core.designsystem.generated.resources.Res as DesignRes

/**
 * The dashboard top bar — ported from `6b66e8a43:cmp-navigation/components/MifosTopAppBar.kt`.
 *
 * ## Ported, not redesigned
 *
 * An earlier pass rebuilt this bar from the template's idiom instead of porting the original:
 * `containerColor = colorScheme.primary` with `onPrimary` content, and the app name stacked under
 * the logo as `labelMedium`. That produced a dark-blue bar — legible, themed, and not the app. The
 * original's bar is LIGHT (`surfaceContainerLowest`) with `onSurface` icons and the wordmark beside
 * the logo in its own brand blue, sitting in a card with rounded bottom corners. Every value below
 * comes from that file; none of them are a judgement call made here.
 *
 * The one deliberate difference is the SEARCH action, which the original also had — it just led to
 * the first TAB rather than to a destination, because Search was tab one. See
 * `AuthenticatedNavBarTabItem.HomeTab` for why that moved.
 *
 * ## Brand-neutral on purpose
 *
 * The original hardcodes a "Mifos" string resource and a literal `AppColors.titleColorTopAbbBar`
 * (0xFF0773BB). This shell is white-label, so neither is copied: the name comes from
 * `AppInfo.appDisplayName` (app-profile → BuildKonfig) and the colour from `colorScheme.primary`.
 * The brand hex still exists — it lives in this fork's palette, which is where a brand value goes.
 * The LOGO is a fork-supplied drawable, carried across from `6b66e8a43`;
 * another fork replaces the file, not this code.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardTopBar(
    onSearchIconClick: () -> Unit,
    onNotificationIconClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Live connectivity, from the app's NetworkMonitor at the call site (kept a value so previews need no DI). */
    online: Boolean = true,
    /** Signed-in user's initials; null while the session loads, which hides the avatar. */
    avatarInitials: String? = null,
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
) {
    // 2026-11-28 redesign (mockups/home/stitch, screens/home/ui.yaml#top_bar): ONE flat row with a
    // hairline divider — not the raised card with rounded bottom corners — and the profile avatar
    // moved here from Home's greeting, owning a Profile / Settings menu so the bar needs no gear.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(KptTheme.colorScheme.surface)
            .testTag(DASHBOARD_TOP_BAR_TAG),
    ) {
        // A 360dp phone cannot hold logo + wordmark + "● Online" + three 48dp targets: the wordmark
        // ellipsized to "MifosX…" on device (2026-11-28). Below 400dp the pill keeps only its dot.
        val compact = maxWidth < COMPACT_BAR_WIDTH
        Column {
            // Stitch shell (mockups/home/stitch/*): the brand sits LEFT, beside it the live connection pill
            // (Online / Offline) — the one shell element the officer reads before trusting a figure.
            TopAppBar(
                modifier = modifier,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(DesignRes.drawable.topbarlogo),
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(DesignToken.spacing.mediumSmall))
                        Text(
                            // The FORK's display name, from app-profile via BuildKonfig — not a
                            // hardcoded wordmark. The original read a literal "Mifos" string resource,
                            // which is the one thing in that file a white-label shell must not copy.
                            text = AppInfo.appDisplayName,
                            style = KptTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            // `primary`, not the original's literal 0xFF0773BB. The hex is a brand
                            // value and belongs in the palette, where `Color.kt` already carries it for
                            // this fork; reading it from the theme is what lets another fork's name
                            // come out in that fork's colour.
                            color = KptTheme.colorScheme.primary,
                        )
                    }
                },
                actions = {
                    // In the actions slot, not the title: the title is what shrinks on a narrow / large-font
                    // phone, and a squeezed pill wrapped to one letter per line on device (2026-10-27).
                    ConnectionPill(online, compact)
                    IconButton(
                        onClick = onSearchIconClick,
                        modifier = Modifier.testTag(DASHBOARD_SEARCH_ACTION_TAG),
                    ) {
                        Icon(
                            AppIcons.Search,
                            contentDescription = stringResource(Res.string.cd_search),
                        )
                    }
                    IconButton(
                        onClick = onNotificationIconClick,
                        modifier = Modifier.testTag(DASHBOARD_NOTIFICATION_ACTION_TAG),
                    ) {
                        Icon(
                            AppIcons.Notifications,
                            contentDescription = stringResource(Res.string.cd_notifications),
                        )
                    }
                    // ponytail: no unread-count source yet, so the bell carries no badge (ui.yaml: hidden at 0).
                    if (avatarInitials != null) {
                        AvatarMenu(avatarInitials, onProfileClick, onSettingsClick)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = KptTheme.colorScheme.surface,
                    actionIconContentColor = KptTheme.colorScheme.onSurfaceVariant,
                ),
                expandedHeight = DesignToken.sizes.topAppBarHeight,
            )
            HorizontalDivider(color = KptTheme.colorScheme.outlineVariant)
        }
    }
}

private val COMPACT_BAR_WIDTH = 400.dp

/** 36dp initials avatar in a 48dp target; opens Profile / Settings. */
@Composable
private fun AvatarMenu(initials: String, onProfileClick: () -> Unit, onSettingsClick: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.testTag(DASHBOARD_AVATAR_TAG),
        ) {
            Box(
                modifier = Modifier
                    .size(KptTheme.spacing.xl + KptTheme.spacing.md)
                    .background(KptTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials,
                    style = KptTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = KptTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.profile)) },
                onClick = {
                    open = false
                    onProfileClick()
                },
                modifier = Modifier.testTag(DASHBOARD_MENU_PROFILE_TAG),
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.settings)) },
                onClick = {
                    open = false
                    onSettingsClick()
                },
                modifier = Modifier.testTag(DASHBOARD_MENU_SETTINGS_TAG),
            )
        }
    }
}

/**
 * Initials for the shell avatar: first + last name from the user record, else the username's first
 * letter (the same rule Home's greeting used). Null until the session loads, which hides the avatar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
internal fun rememberSignedInInitials(): String? {
    val session = koinInject<SessionRepository>()
    val dashboard = koinInject<DashboardRepository>()
    val scope = rememberCoroutineScope()
    val initials = remember(session, dashboard, scope) {
        session.sessionStream(scope).state
            .filterIsInstance<ScreenState.Content<User>>()
            .flatMapLatest { content ->
                val user = content.data
                val fallback = user.username.orEmpty().take(1).uppercase()
                dashboard.userStream(user.userId, scope).state.map { state ->
                    (state as? ScreenState.Content)?.data
                        ?.let { listOfNotNull(it.firstname, it.lastname) }
                        ?.filter { it.isNotBlank() }
                        ?.joinToString("") { it.first().uppercase() }
                        ?.ifEmpty { null }
                        ?: fallback
                }
            }
    }
    return initials.collectAsState(initial = null).value?.ifEmpty { null }
}

/** "● Online" / "● Offline" — offline is a caution (amber), not an error. */
@Composable
private fun ConnectionPill(online: Boolean, compact: Boolean = false) {
    val f = MaterialTheme.finance
    val (container, content) = if (online) {
        f.moneyPositiveContainer to f.moneyPositive
    } else {
        KptTheme.colorScheme.tertiaryContainer to KptTheme.colorScheme.onTertiaryContainer
    }
    val label = stringResource(if (online) Res.string.shell_status_online else Res.string.shell_status_offline)
    Row(
        modifier = Modifier
            .background(container, CircleShape)
            .padding(
                horizontal = if (compact) KptTheme.spacing.xs + KptTheme.spacing.xs / 2 else KptTheme.spacing.sm,
                vertical = KptTheme.spacing.xs,
            )
            .semantics(mergeDescendants = true) { contentDescription = label }
            .testTag(DASHBOARD_CONNECTION_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
    ) {
        Box(Modifier.size(KptTheme.spacing.sm - KptTheme.spacing.xs / 2).background(content, CircleShape))
        if (!compact) {
            Text(
                label,
                maxLines = 1,
                softWrap = false,
                style = KptTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = content,
            )
        }
    }
}

internal const val DASHBOARD_CONNECTION_TAG: String = "shell:top-bar:connection"
internal const val DASHBOARD_TOP_BAR_TAG: String = "shell:top-bar"
internal const val DASHBOARD_SEARCH_ACTION_TAG: String = "shell:top-bar:search"
internal const val DASHBOARD_NOTIFICATION_ACTION_TAG: String = "dashboard_notification_action"
internal const val DASHBOARD_AVATAR_TAG: String = "home_profile"
internal const val DASHBOARD_MENU_PROFILE_TAG: String = "shell:top-bar:menu:profile"
internal const val DASHBOARD_MENU_SETTINGS_TAG: String = "home_settings"
