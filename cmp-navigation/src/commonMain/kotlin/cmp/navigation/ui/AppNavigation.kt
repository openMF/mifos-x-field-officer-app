/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.base.ui.AppInfo
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.config.AppOrg
import kpt.core.ui.components.BrandMarkTile
import kpt.core.ui.generated.resources.Res
import kpt.core.ui.generated.resources.core_ui_nav_create
import kpt.core.ui.generated.resources.core_ui_powered_by
import kpt.core.ui.navigation.NavigationItem
import org.jetbrains.compose.resources.stringResource

/*
 * The D4 app shell (MIFOSAC-860 — home ui.yaml#navigation, Stitch "Home", "Home — Tablet", "Home — Wide"): the
 * same sections as a bottom bar (compact), a rail with Create on top (medium) and a permanent drawer with the
 * app-profile brand, Create and the sections (wide). Values are the frame's Tailwind classes, measured.
 */

/** Test tag of the shell's Create button (rail and drawer); Home's own extended FAB is compact only. */
const val NAV_CREATE_TAG = "nav_create"

/** Test tag of the bar, rail or drawer container — the same tag the template bars carried. */
const val NAV_CONTAINER_TAG = "NavigationBarContainer"

private val RoundedMd = RoundedCornerShape(16.dp)

/** Compact: `fixed bottom-0 bg-light-surface-container-low px-2 pt-2 pb-3 flex justify-around`. */
@Composable
internal fun AppNavigationBar(data: ScaffoldNavigationData, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp)
            .selectableGroup()
            .testTag(NAV_CONTAINER_TAG),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        data.navigationItems.forEach { item ->
            StackedItem(
                item = item,
                selected = item == data.selectedNavigationItem,
                indicatorWidth = 64.dp,
                onClick = { data.onNavigationClick(item) },
                modifier = Modifier.widthIn(min = 64.dp).heightIn(min = 48.dp),
            )
        }
    }
}

/** Medium: `w-24 py-6 gap-4 bg-light-surface-container-low`, Create (`w-14 h-14 rounded-md`) above the sections. */
@Composable
internal fun AppNavigationRail(data: ScaffoldNavigationData, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(96.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
            .padding(vertical = 24.dp)
            .testTag(NAV_CONTAINER_TAG),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        data.onCreate?.let { onCreate ->
            Surface(
                onClick = onCreate,
                shape = RoundedMd,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                // mb-2 under the button, then the column's gap-4.
                modifier = Modifier.padding(bottom = 8.dp).size(56.dp).testTag(NAV_CREATE_TAG),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(AppIcons.Add, contentDescription = stringResource(CreateLabel), Modifier.size(24.dp))
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            data.navigationItems.forEach { item ->
                StackedItem(
                    item = item,
                    selected = item == data.selectedNavigationItem,
                    indicatorWidth = 56.dp,
                    onClick = { data.onNavigationClick(item) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                )
            }
        }
    }
}

/**
 * Wide: `w-[280px] p-4 gap-4 bg-light-surface-container-low` — the app-profile brand (FR-BRAND-01: logo, app name,
 * organisation; never a hard-coded name), an extended Create, the sections, and the fixed Mifos credit at the foot.
 */
@Composable
internal fun AppNavigationDrawer(data: ScaffoldNavigationData, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(280.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
            .padding(16.dp)
            .testTag(NAV_CONTAINER_TAG),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DrawerBrand()
        data.onCreate?.let { DrawerCreate(onCreate = it) }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            data.navigationItems.forEach { item ->
                DrawerItem(
                    item = item,
                    selected = item == data.selectedNavigationItem,
                    onClick = { data.onNavigationClick(item) },
                )
            }
        }
        DrawerFoot()
    }
}

/** `flex items-center gap-3 px-1 py-2`: the mark tile (w-10, the mark w-7), app name over organisation. */
@Composable
private fun DrawerBrand() {
    Row(
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMarkTile(tile = 40.dp, mark = 28.dp)
        Column {
            Text(
                text = AppInfo.appDisplayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (AppOrg.NAME.isNotBlank()) {
                Text(
                    text = AppOrg.NAME,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** `self-start min-h-[56px] px-5 rounded-md bg-light-primary-container gap-2`, label-lg. */
@Composable
private fun DrawerCreate(onCreate: () -> Unit) {
    Surface(
        onClick = onCreate,
        shape = RoundedMd,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.testTag(NAV_CREATE_TAG),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(stringResource(CreateLabel), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** `h-12 px-4 rounded-full gap-3`, label-lg; the current section on primary-container. */
@Composable
private fun DrawerItem(item: NavigationItem, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val content = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primaryContainer else colors.surfaceContainerLow)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .padding(horizontal = 16.dp)
            .testTag(item.testTag),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (selected) item.selectedIcon else item.icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(22.dp),
        )
        Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelLarge, color = content)
    }
}

/** `mt-auto px-3 pt-4 text-body-sm text-light-on-surface-variant` — fixed, never white-labelled. */
@Composable
private fun ColumnScope.DrawerFoot() {
    Spacer(Modifier.weight(1f))
    Text(
        text = stringResource(Res.string.core_ui_powered_by),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp).padding(top = 16.dp),
    )
}

/**
 * A bar or rail item: `flex-col items-center gap-1`, the icon (22) in a `h-8 rounded-full` indicator that fills
 * primary-container when selected, the label-md name under it — on-surface when selected, else on-surface-variant.
 */
@Composable
private fun StackedItem(
    item: NavigationItem,
    selected: Boolean,
    indicatorWidth: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedMd)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(width = indicatorWidth, height = 32.dp)
                .clip(CircleShape)
                .background(if (selected) colors.primaryContainer else colors.surfaceContainerLow),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.icon,
                contentDescription = null,
                tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = stringResource(item.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val CreateLabel = Res.string.core_ui_nav_create
