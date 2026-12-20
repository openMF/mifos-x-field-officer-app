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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.AppTypography
import kpt.core.designsystem.theme.DesignToken

/** One chip in an [AppStepChips] row. */
data class StepChip(
    /** The short step label shown in the chip, e.g. "Terms". */
    val label: String,
    /** The chip's visual state. */
    val status: StepChipStatus,
)

/** The visual state of a wizard step chip. */
enum class StepChipStatus {
    /** Completed and still valid: a leading check plus the primary color. */
    DONE,

    /** The step currently shown: a filled primary pill. */
    CURRENT,

    /** Not reached yet: a plain muted outline, not tappable. */
    UPCOMING,

    /** Visited but now ahead of a jumped-back current step, so it may need revisiting (tertiary). */
    ATTENTION,
}

/**
 * A horizontally scrollable wizard step chip row (Material-themed) that AUTO-CENTERS the current step.
 * Tapping a [StepChipStatus.DONE] or [StepChipStatus.ATTENTION] chip calls [onStepClick] with its
 * index; CURRENT and UPCOMING chips are not tappable. [trailing] is pinned to the end for an action
 * such as a "Change product" text button.
 */
@Composable
fun AppStepChips(
    steps: List<StepChip>,
    currentIndex: Int,
    onStepClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(currentIndex, steps.size) {
        if (currentIndex !in steps.indices) return@LaunchedEffect
        val info = listState.layoutInfo
        val viewport = info.viewportEndOffset - info.viewportStartOffset
        val visible = info.visibleItemsInfo.firstOrNull { it.index == currentIndex }
        if (visible != null) {
            // The usual case (a one-step advance keeps the chip on screen): ONE smooth slide that
            // centers it — not the old scroll-to-start-then-recentre, which read as a double jump.
            listState.animateScrollBy((visible.offset - (viewport - visible.size) / 2).toFloat())
        } else {
            // A far jump brings the chip on from off screen; centre it in a single animation using
            // the average visible chip width as the size estimate.
            val estimate = info.visibleItemsInfo.firstOrNull()?.size ?: 0
            listState.animateScrollToItem(currentIndex, -(viewport - estimate) / 2)
        }
    }
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DesignToken.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(steps) { index, step ->
            val tappable = step.status == StepChipStatus.DONE || step.status == StepChipStatus.ATTENTION
            StepChipItem(step = step, onClick = { onStepClick(index) }.takeIf { tappable })
        }
        if (trailing != null) {
            item { trailing() }
        }
    }
}

@Composable
private fun StepChipItem(step: StepChip, onClick: (() -> Unit)?) {
    val scheme = KptTheme.colorScheme
    val container = if (step.status == StepChipStatus.CURRENT) scheme.primary else scheme.surface
    val content = when (step.status) {
        StepChipStatus.CURRENT -> scheme.onPrimary
        StepChipStatus.DONE -> scheme.primary
        StepChipStatus.ATTENTION -> scheme.tertiary
        StepChipStatus.UPCOMING -> scheme.onSurfaceVariant
    }
    val borderColor = when (step.status) {
        StepChipStatus.CURRENT -> Color.Transparent
        StepChipStatus.ATTENTION -> scheme.tertiary
        else -> scheme.outlineVariant
    }
    Row(
        modifier = Modifier
            .clip(DesignToken.shapes.full)
            .background(container)
            .border(DesignToken.padding.dp1, borderColor, DesignToken.shapes.full)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 36.dp)
            .padding(horizontal = DesignToken.padding.large),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignToken.padding.small),
    ) {
        if (step.status == StepChipStatus.DONE) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(DesignToken.sizes.iconSmall),
            )
        }
        Text(text = step.label, style = AppTypography.labelMedium, color = content, maxLines = 1)
    }
}
