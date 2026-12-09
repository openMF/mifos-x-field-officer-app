/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.ui.AppInfo
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.config.AppOrg
import kpt.core.ui.generated.resources.Res
import kpt.core.ui.generated.resources.core_ui_brand_cd_hero
import kpt.core.ui.generated.resources.core_ui_brand_fact_offline
import kpt.core.ui.generated.resources.core_ui_brand_fact_secure
import kpt.core.ui.generated.resources.core_ui_brand_fact_sync
import kpt.core.ui.generated.resources.core_ui_brand_hero
import kpt.core.ui.generated.resources.core_ui_brand_mark
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Test tag of the partner's logo inside its tile, on every brand surface. */
const val BRAND_LOGO_TAG = "brand:logo"

/**
 * The indigo brand band at the top of sign-in and the app lock below the expanded size class (D2 + D3 frames, the
 * same `aside`): bg primary-container, h-[240px] md:h-[280px], px-4 md:px-6, the partner's brand at the start and the
 * D1 field officer at the end. Runs to the top edge; its height sits below the status bar.
 *
 * @param width the window size class — [WindowWidth.Medium] draws the tablet banner
 * @param download the first-run "Get ready for offline" variant (D2 frames 07–09): a download cloud beside the
 *   officer's raised phone, and the phone art 132×224dp instead of 126×220dp
 */
@Composable
fun BrandBand(width: WindowWidth, modifier: Modifier = Modifier, download: Boolean = false) {
    val medium = width == WindowWidth.Medium
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(if (medium) 280.dp else 240.dp)
            .padding(horizontal = if (medium) 24.dp else 16.dp),
    ) {
        // min-[400px]: the band spans the window, so its width plus the 16dp margins is the window's.
        val wideEnoughForTitleMedium = maxWidth + 32.dp >= 400.dp
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (medium) {
                // Tablet frame: 48dp tile, the app name in title-lg, no organisation line (md:max-w-[380px]).
                BrandRow(
                    tile = 48.dp,
                    mark = 36.dp,
                    nameStyle = MaterialTheme.typography.titleLarge,
                    showOrg = false,
                    modifier = Modifier.weight(1f, fill = false).widthIn(max = 380.dp),
                )
                // md:w-[170px] md:h-[256px] md:self-end, object-contain object-bottom.
                HeroArt(download, cloud = DpSize(48.dp, 40.dp), cloudTop = 16.dp, cloudEnd = 0.dp) {
                    Hero(Modifier.align(Alignment.BottomEnd).width(170.dp).height(256.dp))
                }
            } else {
                // Phone frame: 40dp tile; title-sm, title-md from 400dp; the organisation in body-sm at 80%.
                BrandRow(
                    tile = 40.dp,
                    mark = 28.dp,
                    nameStyle = if (wideEnoughForTitleMedium) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    showOrg = true,
                    modifier = Modifier.weight(1f, fill = false),
                )
                // w-[126px] h-[220px] self-end (Get ready: w-[132px] h-[224px]), object-contain object-bottom.
                HeroArt(download, cloud = DpSize(40.dp, 32.dp), cloudTop = 12.dp, cloudEnd = 0.dp) {
                    Hero(
                        Modifier.align(Alignment.BottomEnd)
                            .width(if (download) 132.dp else 126.dp)
                            .height(if (download) 224.dp else 220.dp),
                    )
                }
            }
        }
    }
}

/**
 * The same brand at the expanded size class: a 40% (max 560dp, sized by the caller) indigo start pane, px-8 py-7 —
 * brand, the field officer at 70%, three fact rows.
 *
 * @param download the first-run variant: the download cloud at the art's top end (lg:top-10 lg:right-8, 80×64dp)
 */
@Composable
fun BrandPane(modifier: Modifier = Modifier, download: Boolean = false) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.primaryContainer)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 32.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        BrandRow(tile = 44.dp, mark = 32.dp, nameStyle = MaterialTheme.typography.titleMedium, showOrg = true)
        // lg:flex-1 lg:items-center lg:py-6; img lg:w-[70%] lg:max-h-[540px] object-center.
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            // The art block is the officer's height; on Get ready the cloud sits 16dp below its top (top-10 of the
            // py-6 block) and 32dp in from the pane's edge (right-8).
            Box(Modifier.fillMaxWidth()) {
                Hero(Modifier.align(Alignment.Center).fillMaxWidth(0.7f).heightIn(max = 540.dp))
                if (download) {
                    DownloadCloud(
                        Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 32.dp).size(80.dp, 64.dp),
                    )
                }
            }
        }
        // gap-2 rows of a 20dp icon + body-md, gap-2.5, on-primary-container.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FactRow(AppIcons.CloudOffOutlined, Res.string.core_ui_brand_fact_offline)
            FactRow(AppIcons.SyncOutlined, Res.string.core_ui_brand_fact_sync)
            FactRow(AppIcons.VerifiedUserOutlined, Res.string.core_ui_brand_fact_secure)
        }
    }
}

/**
 * The partner's product branding (FR-BRAND-01): the launcher-derived mark on a white rounded tile, the app name and
 * — where the frame shows it — the organisation, all from app-profile. Never the Mifos credit; that is fixed.
 */
@Composable
private fun BrandRow(
    tile: Dp,
    mark: Dp,
    nameStyle: TextStyle,
    showOrg: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMarkTile(tile = tile, mark = mark)
        Column {
            Text(
                text = AppInfo.appDisplayName,
                style = nameStyle,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showOrg && AppOrg.NAME.isNotBlank()) {
                Text(
                    text = AppOrg.NAME,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * The partner's launcher-derived mark on its white rounded tile (FR-BRAND-01) — shared by the brand band and the wide
 * navigation drawer's header. `p-1.5 rounded-md bg-light-surface-container-lowest`, the mark `rounded-sm`. Decorative:
 * the app name always follows it.
 */
@Composable
fun BrandMarkTile(tile: Dp, mark: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(tile)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(Res.drawable.core_ui_brand_mark),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(mark).clip(RoundedCornerShape(8.dp)).testTag(BRAND_LOGO_TAG),
        )
    }
}

/** The band's art column (`relative h-full`): the officer at the bottom and, on Get ready, the cloud at the top end. */
@Composable
private fun HeroArt(
    download: Boolean,
    cloud: DpSize,
    cloudTop: Dp,
    cloudEnd: Dp,
    hero: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxHeight()) {
        hero()
        if (download) {
            DownloadCloud(Modifier.align(Alignment.TopEnd).padding(top = cloudTop, end = cloudEnd).size(cloud))
        }
    }
}

/**
 * The frames' inline download cloud (viewBox 56×44): the cloud in primary at 35% × 35%, and a 2.5-stroke arrow in
 * primary. Decorative.
 */
@Composable
private fun DownloadCloud(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val cloud = remember { PathParser().parsePathString(CLOUD_PATH).toPath() }
    val arrow = remember { PathParser().parsePathString(ARROW_PATH).toPath() }
    Canvas(modifier) {
        scale(size.width / CLOUD_VIEW_WIDTH, size.height / CLOUD_VIEW_HEIGHT, pivot = Offset.Zero) {
            drawPath(cloud, primary.copy(alpha = CLOUD_ALPHA * CLOUD_ALPHA))
            drawPath(arrow, primary, style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private const val CLOUD_PATH = "M16 32h25a9 9 0 0 0 1.4-17.9A12 12 0 0 0 19.6 10 10 10 0 0 0 16 32Z"
private const val ARROW_PATH = "M28 15v13m0 0-4.5-4.5M28 28l4.5-4.5"
private const val CLOUD_VIEW_WIDTH = 56f
private const val CLOUD_VIEW_HEIGHT = 44f
private const val CLOUD_ALPHA = 0.35f

/** The D1 field officer (visual_assets#signin_band_hero / applock_band_hero) — the transparent cut-out. */
@Composable
private fun Hero(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(Res.drawable.core_ui_brand_hero),
        contentDescription = stringResource(Res.string.core_ui_brand_cd_hero),
        contentScale = ContentScale.Fit,
        alignment = Alignment.BottomCenter,
        modifier = modifier,
    )
}

@Composable
private fun FactRow(icon: ImageVector, text: StringResource) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
