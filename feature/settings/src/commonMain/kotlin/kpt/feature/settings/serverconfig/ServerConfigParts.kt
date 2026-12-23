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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import kpt.feature.settings.generated.resources.Res
import kpt.feature.settings.generated.resources.feature_settings_server_cancel
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** Shared pieces of the server configuration screen: dialogs, scrim, tiles, notices, pills. */
@Composable
internal fun DialogCard(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    tag: String,
    confirmTag: String?,
    destructive: Boolean = false,
    icon: ImageVector? = null,
    iconTint: Color = Color.Unspecified,
) {
    Scrim(onDismiss) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 342.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .consumeTaps()
                .padding(24.dp)
                .testTag(tag),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // M3 dialog with an icon: the 24dp icon centred on top and the headline centred under it (frame 09).
            icon?.let {
                Icon(
                    it,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (icon != null) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                DialogButton(
                    stringResource(Res.string.feature_settings_server_cancel),
                    MaterialTheme.colorScheme.primary,
                    onDismiss,
                )
                DialogButton(
                    text = confirm,
                    color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    onClick = onConfirm,
                    modifier = confirmTag?.let { Modifier.testTag(it) } ?: Modifier,
                )
            }
        }
    }
}

@Composable
internal fun DialogButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** on-surface/40 over the whole screen; a tap outside dismisses. */
@Composable
internal fun Scrim(onDismiss: () -> Unit, alpha: Float = SCRIM_ALPHA, content: @Composable () -> Unit) {
    // The tap-to-dismiss layer is a sibling BEHIND the content, so the sheet or dialog keeps its own semantics
    // instead of merging into the scrim's click.
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .matchParentSize()
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        content()
    }
}

@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
internal fun SmallLine(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
internal fun IconTile(icon: ImageVector, container: Color, content: Color, size: Dp = 40.dp, iconSize: Dp = 24.dp) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
    }
}

/** flex items-start gap-3 p-4 rounded-DEFAULT, a 24dp icon, body-md text. */
@Composable
internal fun Notice(
    icon: ImageVector,
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    iconTint: Color = content,
) {
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(container).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = content)
    }
}

/** h-10 rounded-full secondary-container pill with an optional 18dp icon (Add server, Test connection). */
@Composable
internal fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val content = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = if (enabled) 1f else DISABLED_ALPHA)
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (enabled) 1f else DISABLED_ALPHA))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = content, modifier = Modifier.size(18.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

/** The zone "Tested today, 09:40" is read in — the device's; previews pin one so goldens don't move. */
internal val LocalTestedZone = staticCompositionLocalOf { TimeZone.currentSystemDefault() }

/** "Now" for the tested line's "today"; previews pin it with the rest of the clock. */
internal val LocalTestedNow = staticCompositionLocalOf { Clock.System.now() }

/** Swallows taps so they don't reach the scrim behind a sheet or dialog — without adding a click to its semantics. */
internal fun Modifier.consumeTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }

internal const val SCRIM_ALPHA = 0.4f
internal const val DISABLED_ALPHA = 0.38f
