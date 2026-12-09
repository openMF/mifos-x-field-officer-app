/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.applock.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kpt.core.designsystem.icon.AppIcons
import kpt.feature.applock.generated.resources.Res
import kpt.feature.applock.generated.resources.feature_applock_cd_backspace
import kpt.feature.applock.generated.resources.feature_applock_cd_dots
import kpt.feature.applock.generated.resources.feature_applock_cd_keypad
import org.jetbrains.compose.resources.stringResource

/**
 * passcode_dots: `flex gap-4 py-1` of 16dp circles with a 2dp border — primary and filled per digit, outline when
 * empty, error after a mismatch or a wrong passcode; one per digit of the [length] the officer chose. Shakes each time
 * [shake] changes. Announces how many digits are typed, never which.
 */
@Composable
internal fun PasscodeDots(entered: Int, length: Int, error: Boolean, shake: Int, modifier: Modifier = Modifier) {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(shake) {
        if (shake > 0) {
            offset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = SHAKE_MILLIS
                    SHAKE_STEPS.forEachIndexed { i, x -> x at (i + 1) * SHAKE_MILLIS / (SHAKE_STEPS.size + 1) }
                },
            )
        }
    }
    val description = stringResource(Res.string.feature_applock_cd_dots, entered, length)
    Row(
        modifier = modifier
            .offset { IntOffset(offset.value.dp.roundToPx(), 0) }
            .padding(vertical = 4.dp)
            .semantics { contentDescription = description }
            .testTag(AppLockTestTags.PASSCODE_DOTS),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(length) { i ->
            val filled = i < entered
            val ring = when {
                filled -> MaterialTheme.colorScheme.primary
                error -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outline
            }
            Box(
                Modifier
                    .size(16.dp)
                    .border(2.dp, ring, CircleShape)
                    .then(if (filled) Modifier.background(ring, CircleShape) else Modifier),
            )
        }
    }
}

/**
 * number_pad: `grid grid-cols-3 gap-x-6 gap-y-4` of round surface-container-high keys, title-lg digits, 72dp (64dp at
 * the expanded size class, where the frame also narrows the gap to 20dp). The bottom-left cell is empty.
 */
@Composable
internal fun NumberPad(
    keySize: Dp,
    columnGap: Dp,
    enabled: Boolean,
    onKey: (Int) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    rowGap: Dp = ROW_GAP,
) {
    val description = stringResource(Res.string.feature_applock_cd_keypad)
    Column(
        modifier = modifier.semantics { contentDescription = description }.testTag(AppLockTestTags.NUMBER_PAD),
        verticalArrangement = Arrangement.spacedBy(rowGap),
    ) {
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(columnGap)) {
                row.forEach { digit -> DigitKey(digit, keySize, enabled, onKey) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(columnGap)) {
            Spacer(Modifier.size(keySize))
            DigitKey(0, keySize, enabled, onKey)
            PadKey(
                size = keySize,
                enabled = enabled,
                onClick = onBackspace,
                modifier = Modifier.testTag(AppLockTestTags.BACKSPACE),
            ) {
                Icon(
                    imageVector = AppIcons.BackspaceOutlined,
                    contentDescription = stringResource(Res.string.feature_applock_cd_backspace),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun DigitKey(digit: Int, size: Dp, enabled: Boolean, onKey: (Int) -> Unit) {
    PadKey(
        size = size,
        enabled = enabled,
        onClick = { onKey(digit) },
        modifier = Modifier.testTag(AppLockTestTags.key(digit)),
    ) {
        Text(text = digit.toString(), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun PadKey(
    size: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

/**
 * [NumberPad] at [keySize], or smaller when the height left in the window is less — the pad always fits on screen,
 * never behind a scroll (user, 2026-12-09). Keys shrink to [MIN_KEY] at the least; the gaps shrink with them.
 */
@Composable
internal fun FittedNumberPad(
    keySize: Dp,
    columnGap: Dp,
    enabled: Boolean,
    onKey: (Int) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        // Four rows of keys and three gaps, the gaps shrinking in proportion: h = 4k + 3·(gap·k/size).
        val rows = 4 + 3 * (ROW_GAP / keySize)
        val fit = if (maxHeight == Dp.Infinity) keySize else (maxHeight / rows).coerceIn(MIN_KEY, keySize)
        NumberPad(
            keySize = fit,
            columnGap = columnGap * (fit / keySize),
            rowGap = ROW_GAP * (fit / keySize),
            enabled = enabled,
            onKey = onKey,
            onBackspace = onBackspace,
        )
    }
}

private val ROW_GAP = 16.dp
private val MIN_KEY = 44.dp

private const val SHAKE_MILLIS = 360
private val SHAKE_STEPS = listOf(-10f, 10f, -8f, 8f, -4f, 4f)
