/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.finance

/**
 * The Collect frames' type (D12/D13 Stitch, measured from the frames 2026-12-10): Outfit at the frames' sizes, which
 * the app's scale does not all carry (24/600 title, 22/500 day, labels at 600).
 */
internal object CollectType {
    /** "Collect": 24 / 600 / 32. */
    val title: TextStyle @Composable get() = style(24, 32, FontWeight.SemiBold)

    /** "Thu 10 Dec", a run's title: 22 / 500 / 28. */
    val day: TextStyle @Composable get() = style(22, 28, FontWeight.Medium)

    /** Names and amounts: 16 / 600 / 24, +0.15. */
    val emphasis: TextStyle @Composable get() = style(16, 24, FontWeight.SemiBold, 0.15)

    /** Chips, section titles, buttons: 14 / 600 / 20, +0.1. */
    val label: TextStyle @Composable get() = style(14, 20, FontWeight.SemiBold, 0.1)

    /** Body lines: 14 / 400 / 20, +0.25. */
    val body: TextStyle @Composable get() = MaterialTheme.typography.bodyMedium

    /** Mark and attendance chips: 12 / 600 / 16, +0.5. */
    val small: TextStyle @Composable get() = style(12, 16, FontWeight.SemiBold, 0.5)

    /** Status pills: 11 / 600 / 16, +0.5. */
    val pill: TextStyle @Composable get() = style(11, 16, FontWeight.SemiBold, 0.5)

    /** "4 of 30 visited": 12 / 400 / 16, +0.4. */
    val caption: TextStyle @Composable get() = MaterialTheme.typography.bodySmall

    /** The app's Outfit body style at [size] / [line] sp. */
    @Composable
    private fun style(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) =
        MaterialTheme.typography.bodyMedium.copy(
            fontSize = size.sp,
            lineHeight = line.sp,
            fontWeight = weight,
            letterSpacing = tracking.sp,
        )
}

/** How a person or a meeting stands, and the frames' colours for it. */
internal enum class Tone {
    /** Collected: green. */
    GOOD,

    /** Partly collected, or due: amber. */
    PART,

    /** Late or Not paid: red. */
    LATE,

    /** Not yet: warm grey. */
    NEUTRAL,

    /** Unmarked in a run: the brand's light indigo. */
    BRAND,
}

/** Background of a pill or avatar in this tone. */
internal val Tone.container: Color
    @Composable get() = when (this) {
        Tone.GOOD -> MaterialTheme.finance.moneyPositiveContainer
        Tone.PART -> MaterialTheme.finance.dueContainer
        Tone.LATE -> MaterialTheme.colorScheme.errorContainer
        Tone.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHigh
        Tone.BRAND -> MaterialTheme.colorScheme.primaryContainer
    }

/** Text on [container]. */
internal val Tone.onContainer: Color
    @Composable get() = when (this) {
        Tone.GOOD -> MaterialTheme.finance.onMoneyPositive
        Tone.PART -> MaterialTheme.finance.onDueContainer
        Tone.LATE -> MaterialTheme.colorScheme.onErrorContainer
        Tone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
        Tone.BRAND -> MaterialTheme.colorScheme.onPrimaryContainer
    }

/** An amount in this tone: green collected, amber due, red late. */
internal val Tone.ink: Color
    @Composable get() = when (this) {
        Tone.GOOD -> MaterialTheme.finance.moneyPositive
        Tone.LATE -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }

/** Initials in a 40dp circle tinted by [tone]; a not-yet person sits on the warm grey `surface-container`. */
@Composable
internal fun ToneAvatar(initials: String, tone: Tone, modifier: Modifier = Modifier) {
    val container = if (tone == Tone.NEUTRAL) MaterialTheme.colorScheme.surfaceContainer else tone.container
    Box(
        modifier = modifier.size(40.dp).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, style = CollectType.label, color = tone.onContainer)
    }
}

/** A status pill: 11sp / 600 on [tone]'s container, `px-2.5 py-0.5 rounded-full`. */
@Composable
internal fun Pill(text: String, tone: Tone, modifier: Modifier = Modifier, horizontal: Dp = 10.dp) {
    Text(
        text = text,
        style = CollectType.pill,
        color = tone.onContainer,
        maxLines = 1,
        modifier = modifier
            .clip(CircleShape)
            .background(tone.container)
            .padding(horizontal = horizontal, vertical = 2.dp),
    )
}

/** A meeting card's status: 12sp / 600, `px-3 py-1`. */
@Composable
internal fun CardPill(text: String, tone: Tone, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = CollectType.small,
        color = tone.onContainer,
        maxLines = 1,
        modifier = modifier.clip(CircleShape).background(tone.container).padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

/**
 * The filter chips of Today and a run: 48dp pills, the selected one light indigo with a check, the rest warm grey with
 * no outline.
 */
@Composable
internal fun <T> FilterPills(
    entries: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    tag: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        entries.forEach { entry ->
            val on = entry == selected
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(if (on) MaterialTheme.colorScheme.primaryContainer else Tone.NEUTRAL.container)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(entry) })
                    .padding(horizontal = 16.dp)
                    .testTag(tag(entry)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else Tone.NEUTRAL.onContainer
                if (on) {
                    Icon(AppIcons.Check, contentDescription = null, Modifier.size(18.dp), tint = color)
                    Spacer(Modifier.width(6.dp))
                }
                Text(label(entry), style = CollectType.label, color = color, maxLines = 1)
            }
        }
    }
}

/** "4 of 30 visited": a 6dp track with the visited share in the brand colour. */
@Composable
internal fun VisitedBar(visited: Int, total: Int, modifier: Modifier = Modifier) {
    val share = if (total > 0) (visited.toFloat() / total).coerceIn(0f, 1f) else 0f
    Box(modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Tone.NEUTRAL.container)) {
        if (share > 0f) {
            Box(
                Modifier.fillMaxWidth(share).fillMaxHeight().clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
