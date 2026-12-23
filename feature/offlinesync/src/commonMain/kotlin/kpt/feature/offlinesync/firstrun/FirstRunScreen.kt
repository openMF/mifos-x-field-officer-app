/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.designsystem.component.KptShimmerLoadingBox
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.designsystem.layout.currentWindowWidth
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.LocalFinanceColors
import kpt.core.ui.components.BrandBand
import kpt.core.ui.components.BrandPane
import kpt.feature.offlinesync.generated.resources.Res
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_background
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_body
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_clients
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_continue
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_download
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_downloading
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_later
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_office
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_paused
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_paused_line
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_permissions
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_products
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_progress
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_size
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_first_run_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * "Get ready for offline" — offlineSync first_run mode, the approved D2 frames 07–09 (MIFOSAC-858).
 *
 * **UI source: `idea-layer/mockups/offlineSync/stitch/07…09`** on the D1 theme: the sign-in brand band with a
 * download cloud (240dp, 280dp on medium) or a 40% start pane at the expanded size class; the content column is
 * 480dp (medium) / 400dp (expanded). The app lock's host shows it right after a first sign-in, before Create a
 * passcode.
 *
 * @param onContinue Later or Continue — on to Create a passcode
 */
@Composable
fun FirstRunScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FirstRunViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                FirstRunEvent.Done -> onContinue()
            }
        }
    }
    FirstRunContent(state = state, onAction = viewModel::trySendAction, modifier = modifier)
}

@Composable
internal fun FirstRunContent(state: FirstRunState, onAction: (FirstRunAction) -> Unit, modifier: Modifier = Modifier) {
    val width = currentWindowWidth()
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val windowWidth = maxWidth
        val windowHeight = maxHeight
        if (width == WindowWidth.Expanded) {
            Row(Modifier.fillMaxSize()) {
                BrandPane(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(min(windowWidth * 0.4f, 560.dp))
                        .testTag(FirstRunTestTags.HERO),
                    download = true,
                )
                Main(
                    state = state,
                    width = width,
                    minHeight = windowHeight,
                    onAction = onAction,
                    modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.statusBars),
                )
            }
        } else {
            val bandHeight = if (width == WindowWidth.Medium) 280.dp else 240.dp
            val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BrandBand(width = width, download = true, modifier = Modifier.testTag(FirstRunTestTags.HERO))
                Main(
                    state = state,
                    width = width,
                    minHeight = windowHeight - bandHeight - statusBar,
                    onAction = onAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * `main`: px-4 md:px-6, py-6 md:pt-12 md:pb-6 lg:py-8, justify-between (lg:justify-center) — the content column, then
 * the buttons (`pt-6`) at the bottom of a phone and right under the content at the expanded size class.
 */
@Composable
private fun Main(
    state: FirstRunState,
    width: WindowWidth,
    minHeight: Dp,
    onAction: (FirstRunAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val max = when (width) {
        WindowWidth.Compact -> Dp.Unspecified
        WindowWidth.Medium -> 480.dp
        WindowWidth.Expanded -> 400.dp
    }
    val column = (if (max == Dp.Unspecified) Modifier else Modifier.widthIn(max = max)).fillMaxWidth()
    val expanded = width == WindowWidth.Expanded
    val top = when (width) {
        WindowWidth.Compact -> 24.dp
        WindowWidth.Medium -> 48.dp
        WindowWidth.Expanded -> 32.dp
    }
    Column(
        modifier = modifier
            .heightIn(min = minHeight)
            .padding(horizontal = if (width == WindowWidth.Compact) 16.dp else 24.dp)
            .padding(top = top, bottom = if (expanded) 32.dp else 24.dp)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (expanded) Arrangement.Center else Arrangement.SpaceBetween,
    ) {
        Column(modifier = column, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            when {
                state.step == FirstRunStep.Offer -> Offer(state)
                state.paused -> Paused(state)
                else -> Downloading(state)
            }
        }
        Actions(state = state, onAction = onAction, modifier = column.padding(top = 24.dp))
    }
}

/** Download now (h-14 primary pill) over Later (text, h-12), or Continue while the download runs. `gap-2`. */
@Composable
private fun Actions(state: FirstRunState, onAction: (FirstRunAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.step == FirstRunStep.Offer) {
            Pill(
                text = stringResource(Res.string.feature_offlinesync_first_run_download),
                enabled = state.canDownload,
                onClick = { onAction(FirstRunAction.Download) },
                modifier = Modifier.testTag(FirstRunTestTags.DOWNLOAD),
            )
            TextButton(
                onClick = { onAction(FirstRunAction.Later) },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag(FirstRunTestTags.LATER),
            ) {
                Text(
                    text = stringResource(Res.string.feature_offlinesync_first_run_later),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        } else {
            Pill(
                text = stringResource(Res.string.feature_offlinesync_first_run_continue),
                enabled = true,
                onClick = { onAction(FirstRunAction.Continue) },
                modifier = Modifier.testTag(FirstRunTestTags.CONTINUE),
            )
        }
    }
}

/** Frame 07: the title over body-lg (`gap-2`), the check rows (`gap-3`, body-lg, money-in checks), the size. */
@Composable
private fun ColumnScope.Offer(state: FirstRunState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Title(stringResource(Res.string.feature_offlinesync_first_run_title))
        Text(
            text = stringResource(Res.string.feature_offlinesync_first_run_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val count = state.clientCount
    Column(
        Modifier.testTag(if (count == null) FirstRunTestTags.LOADING else FirstRunTestTags.CONTENTS),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (count == null) {
            // Scope still computing: the whole list shimmers (screen-shaped — the offlineSync loading frame's
            // convention, never a blocking spinner), so it reads as loading rather than a half-filled screen. The
            // Title, body and Later button above/below stay rendered and interactive throughout.
            ContentShimmerRow(barWidth = 180.dp)
            ContentShimmerRow(barWidth = 120.dp)
            ContentShimmerRow(barWidth = 200.dp)
            ContentShimmerRow(barWidth = 150.dp)
        } else {
            if (state.office.isNotBlank()) {
                CheckRow(stringResource(Res.string.feature_offlinesync_first_run_office, state.office))
            }
            CheckRow(pluralStringResource(Res.plurals.feature_offlinesync_first_run_clients, count, count))
            CheckRow(stringResource(Res.string.feature_offlinesync_first_run_products))
            CheckRow(stringResource(Res.string.feature_offlinesync_first_run_permissions))
        }
    }
    if (count == null) {
        KptShimmerLoadingBox(
            modifier = Modifier.width(140.dp).height(14.dp).testTag(FirstRunTestTags.SIZE),
            shape = RoundedCornerShape(4.dp),
        )
    } else {
        Text(
            text = stringResource(
                Res.string.feature_offlinesync_first_run_size,
                formatMegabytes(estimatedBytes(count)),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(FirstRunTestTags.SIZE),
        )
    }
}

/** One shimmer line shaped like a check row (icon dot + label bar) — the offlineSync loading convention. */
@Composable
private fun ContentShimmerRow(barWidth: Dp) {
    Row(
        modifier = Modifier.heightIn(min = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KptShimmerLoadingBox(modifier = Modifier.size(24.dp), shape = CircleShape)
        KptShimmerLoadingBox(modifier = Modifier.width(barWidth).height(16.dp), shape = RoundedCornerShape(4.dp))
    }
}

/** Frame 08: "Getting ready…", the bar with its line (`gap-2`), and that it finishes in the background. */
@Composable
private fun ColumnScope.Downloading(state: FirstRunState) {
    Title(stringResource(Res.string.feature_offlinesync_first_run_downloading))
    Progress(state, MaterialTheme.colorScheme.primary)
    Text(
        text = stringResource(Res.string.feature_offlinesync_first_run_background),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag(FirstRunTestTags.BACKGROUND),
    )
}

/** Frame 09: "Download paused", the no-connection notice, and the bar greyed to on-surface at 38%. */
@Composable
private fun ColumnScope.Paused(state: FirstRunState) {
    Title(stringResource(Res.string.feature_offlinesync_first_run_paused))
    // p-4 gap-3 surface-container-high; square — the frame's `rounded-DEFAULT` is not a Tailwind class.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(FirstRunTestTags.PAUSED),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = AppIcons.CloudOffOutlined,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(Res.string.feature_offlinesync_first_run_paused_line),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    Progress(state, MaterialTheme.colorScheme.onSurface.copy(alpha = PAUSED_ALPHA))
}

/** The 4dp rounded bar on surface-container-highest, and "131 of 312 clients · 10 MB of 24 MB" (`gap-2`). */
@Composable
private fun Progress(state: FirstRunState, color: Color) {
    val fraction = if (state.total > 0) state.done.toFloat() / state.total else 0f
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LinearProgressIndicator(
            progress = { fraction },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(4.dp).testTag(FirstRunTestTags.PROGRESS),
        )
        Text(
            text = stringResource(
                Res.string.feature_offlinesync_first_run_progress,
                state.done,
                state.total,
                formatMegabytes(estimatedBytes(state.done)),
                formatMegabytes(estimatedBytes(state.total)),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag(FirstRunTestTags.PROGRESS_LINE),
        )
    }
}

@Composable
private fun Title(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag(FirstRunTestTags.TITLE),
    )
}

/** `li`: a 24dp money-in check, gap-3, body-lg on-surface; min-h 28. */
@Composable
private fun CheckRow(text: String) {
    Row(
        modifier = Modifier.heightIn(min = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.Check,
            contentDescription = null,
            tint = LocalFinanceColors.current.moneyPositive,
            modifier = Modifier.size(24.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** button-primary: w-full h-14 rounded-full primary, label-lg. */
@Composable
private fun Pill(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 24.dp),
        modifier = modifier.fillMaxWidth().height(56.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

private const val PAUSED_ALPHA = 0.38f
