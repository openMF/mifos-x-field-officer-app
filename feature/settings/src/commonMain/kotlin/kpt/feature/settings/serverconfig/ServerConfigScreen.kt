/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.settings.serverconfig

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kpt.core.base.designsystem.component.KptShimmerLoadingBox
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.designsystem.layout.currentWindowWidth
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.LocalFinanceColors
import kpt.core.designsystem.theme.shimmerColors
import kpt.feature.settings.generated.resources.Res
import kpt.feature.settings.generated.resources.feature_settings_server_blocked_body
import kpt.feature.settings.generated.resources.feature_settings_server_blocked_title
import kpt.feature.settings.generated.resources.feature_settings_server_cd_back
import kpt.feature.settings.generated.resources.feature_settings_server_delete
import kpt.feature.settings.generated.resources.feature_settings_server_delete_body
import kpt.feature.settings.generated.resources.feature_settings_server_delete_title
import kpt.feature.settings.generated.resources.feature_settings_server_detail_address
import kpt.feature.settings.generated.resources.feature_settings_server_detail_session
import kpt.feature.settings.generated.resources.feature_settings_server_detail_tenant
import kpt.feature.settings.generated.resources.feature_settings_server_host_tenant
import kpt.feature.settings.generated.resources.feature_settings_server_now_using
import kpt.feature.settings.generated.resources.feature_settings_server_offline
import kpt.feature.settings.generated.resources.feature_settings_server_open_sync
import kpt.feature.settings.generated.resources.feature_settings_server_save_failed
import kpt.feature.settings.generated.resources.feature_settings_server_signed_in_as
import kpt.feature.settings.generated.resources.feature_settings_server_switch_body
import kpt.feature.settings.generated.resources.feature_settings_server_switch_confirm
import kpt.feature.settings.generated.resources.feature_settings_server_switch_title
import kpt.feature.settings.generated.resources.feature_settings_server_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Server configuration — the approved D2a design (MIFOSAC-877).
 *
 * **UI source: the Stitch frames under `idea-layer/mockups/serverConfig/stitch/`** (RULE-UI-SOURCE-001 US9): the
 * values below are the frames' own (tailwind classes named beside them), on the D1 theme, all commonMain. One screen
 * for every window:
 *  - compact: the list in a 16dp column; the form a full-screen sheet with Save in its header;
 *  - medium: the same list centred at 600dp; the form a 360dp side sheet over a scrim;
 *  - expanded: a 400dp list pane beside a detail pane — the server in use, or the form inline.
 *
 * Dialogs and sheets are drawn in the screen (scrim + card), as the frames draw them.
 */
@Composable
fun ServerConfigScreen(
    onBackClick: () -> Unit,
    onReturnToSignIn: () -> Unit,
    onOpenSyncAndDrafts: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ServerConfigViewModel = koinViewModel(),
) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val nowUsing = stringResource(Res.string.feature_settings_server_now_using, "%s")
    val saveFailed = stringResource(Res.string.feature_settings_server_save_failed)

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                ServerConfigEvent.ReturnToSignIn -> onReturnToSignIn()
                ServerConfigEvent.OpenSyncAndDrafts -> onOpenSyncAndDrafts()
                is ServerConfigEvent.NowUsing -> scope.launch {
                    snackbar.showSnackbar(nowUsing.replace("%s", event.name))
                }
                ServerConfigEvent.SaveFailed -> scope.launch { snackbar.showSnackbar(saveFailed) }
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        ServerConfigContent(
            state = state,
            onAction = { viewModel.actionChannel.trySend(it) },
            onBackClick = onBackClick,
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
internal fun ServerConfigContent(
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Clock.System.now(),
    zone: TimeZone = TimeZone.currentSystemDefault(),
) {
    CompositionLocalProvider(LocalTestedZone provides zone, LocalTestedNow provides now) {
        Content(state, onAction, onBackClick, now, modifier)
    }
}

@Composable
private fun Content(
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    onBackClick: () -> Unit,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    val width = currentWindowWidth()
    // Back closes what is open first: a dialog, then the form; only then does it leave the screen.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.dialog != null || state.form != null,
        onBackCompleted = {
            onAction(if (state.dialog != null) ServerConfigAction.DismissDialog else ServerConfigAction.CloseForm)
        },
    )

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(onBackClick = onBackClick, width = width)
            when (width) {
                WindowWidth.Expanded -> Row(Modifier.fillMaxSize()) {
                    ListPane(state, onAction, width, now, Modifier.width(400.dp).fillMaxHeight())
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DetailPane(state, onAction, Modifier.weight(1f).fillMaxHeight())
                }
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    ListPane(
                        state,
                        onAction,
                        width,
                        now,
                        Modifier.widthIn(max = if (width == WindowWidth.Medium) 600.dp else Dp.Infinity),
                    )
                }
            }
        }

        state.form?.takeIf { width != WindowWidth.Expanded }?.let { form ->
            ServerFormSheet(form = form, state = state, compact = width == WindowWidth.Compact, onAction = onAction)
        }
        state.dialog?.let { ServerDialogs(it, onAction) }
    }
}

/** M3 top app bar: 64dp, back 48dp at -12dp, "Server" in title-lg, a hairline under it (outline-variant 60%). */
@Composable
private fun TopBar(onBackClick: () -> Unit, width: WindowWidth) {
    Column(Modifier.testTag(ServerConfigTestTags.TOP_BAR)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = if (width == WindowWidth.Compact) 16.dp else 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBackClick, modifier = Modifier.offset(x = (-12).dp)) {
                Icon(
                    AppIcons.Back,
                    contentDescription = stringResource(Res.string.feature_settings_server_cd_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stringResource(Res.string.feature_settings_server_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.offset(x = (-12).dp),
            )
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(
                alpha = if (width == WindowWidth.Expanded) 1f else 0.6f,
            ),
        )
    }
}

/** aside: px-4 md:px-6, py-6 md:py-8 lg:p-6, gap-8 (lg:gap-6). */
@Composable
private fun ListPane(
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    width: WindowWidth,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    val (horizontal, vertical) = when (width) {
        WindowWidth.Compact -> 16.dp to 24.dp
        WindowWidth.Medium -> 24.dp to 32.dp
        WindowWidth.Expanded -> 24.dp to 24.dp
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontal, vertical = vertical),
        // gap-8; lg:gap-6; the offline frame (04) is gap-6 throughout.
        verticalArrangement = Arrangement.spacedBy(
            if (width == WindowWidth.Expanded || state.isOffline) 24.dp else 32.dp,
        ),
    ) {
        if (state.isLoading) {
            LoadingSkeleton()
            return@Column
        }
        if (state.isOffline) OfflineBanner()
        InUseCard(state)
        YourServers(state, onAction, wide = width == WindowWidth.Expanded)
        DemoSection(state, onAction, now)
    }
}

private val ServerConfigUiState.isLoading: Boolean
    get() = inUse == null || (demo is ScreenState.Loading && own.isEmpty())

/** The frame's loading state: the In-use card, a section label and three rows, as shimmer. Never a spinner. */
@Composable
private fun LoadingSkeleton() {
    Column(Modifier.testTag(ServerConfigTestTags.LOADING), verticalArrangement = Arrangement.spacedBy(32.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Shimmer(Modifier.size(40.dp), shape = CircleShape)
            Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Shimmer(Modifier.fillMaxWidth(0.65f).height(16.dp), shape = CircleShape)
                Shimmer(Modifier.fillMaxWidth(0.45f).height(14.dp), shape = CircleShape)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Shimmer(Modifier.width(112.dp).height(16.dp), shape = CircleShape)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(0.6f to 0.4f, 0.55f to 0.38f, 0.62f to 0.42f).forEach { (title, body) ->
                    Row(
                        Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Shimmer(Modifier.size(40.dp), shape = CircleShape)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Shimmer(Modifier.fillMaxWidth(title).height(16.dp), shape = CircleShape)
                            Shimmer(Modifier.fillMaxWidth(body).height(14.dp), shape = CircleShape)
                        }
                    }
                }
            }
        }
    }
}

/** One `skeleton-shimmer` block in the D1 shimmer colours (design-tokens.yaml#shimmer). */
@Composable
private fun Shimmer(modifier: Modifier = Modifier, shape: Shape = CircleShape) {
    val colors = shimmerColors()
    KptShimmerLoadingBox(modifier, shape = shape, shimmerColor = colors.base, highlightColor = colors.highlight)
}

/** surface-container-high banner, 12dp, cloud_off in on-surface-variant. */
@Composable
private fun OfflineBanner() {
    Notice(
        icon = AppIcons.CloudOffOutlined,
        text = stringResource(Res.string.feature_settings_server_offline),
        container = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = MaterialTheme.colorScheme.onSurface,
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag(ServerConfigTestTags.OFFLINE),
    )
}

/** main p-8, max 560: the server in use (headline-sm, details card), or the Add / Edit form inline. */
@Composable
private fun DetailPane(
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.verticalScroll(rememberScrollState()).padding(32.dp), contentAlignment = Alignment.TopCenter) {
        val form = state.form
        if (form != null) {
            // Add: centred, max 480 (frame 05 lg:). Edit: the selected server, left-aligned, max 520 (frame 02 wide).
            if (form.editingId == null) {
                ServerFormInline(form, state, onAction, Modifier.widthIn(max = 480.dp).fillMaxWidth())
            } else {
                ServerFormInline(
                    form,
                    state,
                    onAction,
                    Modifier.align(Alignment.TopStart).widthIn(max = 520.dp).fillMaxWidth(),
                )
            }
            return@Box
        }
        val inUse = state.inUse ?: return@Box
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconTile(
                        AppIcons.CloudQueue,
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.onPrimaryContainer,
                        size = 48.dp,
                    )
                    Column {
                        Text(
                            text = state.inUseName ?: inUse.endPoint,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                Res.string.feature_settings_server_host_tenant,
                                inUse.endPoint,
                                inUse.tenant,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                InUseChip()
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DetailLine(
                    stringResource(Res.string.feature_settings_server_detail_address),
                    "${inUse.protocol}${inUse.endPoint}",
                )
                DetailLine(stringResource(Res.string.feature_settings_server_detail_tenant), inUse.tenant)
                state.signedInAs?.let { user ->
                    DetailLine(
                        stringResource(Res.string.feature_settings_server_detail_session),
                        stringResource(Res.string.feature_settings_server_signed_in_as, user),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Scrim on-surface/40 + a 342dp rounded-sheet surface-container-high card: headline-sm, body-md, text buttons. */
@Composable
private fun ServerDialogs(dialog: ServerDialog, onAction: (ServerConfigAction) -> Unit) {
    when (dialog) {
        is ServerDialog.SwitchConfirm -> DialogCard(
            title = stringResource(Res.string.feature_settings_server_switch_title, dialog.target),
            body = stringResource(Res.string.feature_settings_server_switch_body, dialog.target),
            confirm = stringResource(Res.string.feature_settings_server_switch_confirm),
            onConfirm = { onAction(ServerConfigAction.ConfirmSwitch) },
            onDismiss = { onAction(ServerConfigAction.DismissDialog) },
            tag = ServerConfigTestTags.SWITCH_DIALOG,
            confirmTag = ServerConfigTestTags.SWITCH_CONFIRM,
        )
        is ServerDialog.SwitchBlocked -> DialogCard(
            title = stringResource(Res.string.feature_settings_server_blocked_title, dialog.waiting),
            body = stringResource(Res.string.feature_settings_server_blocked_body),
            confirm = stringResource(Res.string.feature_settings_server_open_sync),
            onConfirm = { onAction(ServerConfigAction.OpenSyncAndDrafts) },
            onDismiss = { onAction(ServerConfigAction.DismissDialog) },
            tag = ServerConfigTestTags.SWITCH_BLOCKED,
            confirmTag = ServerConfigTestTags.OPEN_SYNC,
            icon = AppIcons.WarningOutlined,
            iconTint = LocalFinanceColors.current.urgencyToday,
        )
        is ServerDialog.DeleteConfirm -> DialogCard(
            title = stringResource(Res.string.feature_settings_server_delete_title, dialog.name),
            body = stringResource(Res.string.feature_settings_server_delete_body),
            confirm = stringResource(Res.string.feature_settings_server_delete),
            onConfirm = { onAction(ServerConfigAction.ConfirmDelete) },
            onDismiss = { onAction(ServerConfigAction.DismissDialog) },
            tag = ServerConfigTestTags.DELETE_DIALOG,
            confirmTag = null,
            destructive = true,
        )
    }
}
