/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.portfolio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.KptTheme

/** A centred icon, title, one muted line and an optional button — the empty and filtered-empty states. */
@Composable
fun ListMessage(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(KptTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier.size(72.dp).clip(CircleShape).background(KptTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = KptTheme.colorScheme.onPrimaryContainer)
        }
        Text(title, style = KptTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            body,
            style = KptTheme.typography.bodyMedium,
            color = KptTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            FilledTonalButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/** A card-shaped placeholder while the list loads: a circle, two bars and a pill. */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    val fill = KptTheme.colorScheme.surfaceVariant
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = PortfolioCardShape,
        colors = CardDefaults.cardColors(containerColor = KptTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.padding(KptTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
        ) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(fill))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
                Box(Modifier.fillMaxWidth(0.7f).height(14.dp).clip(KptTheme.shapes.small).background(fill))
                Box(Modifier.fillMaxWidth(0.45f).height(10.dp).clip(KptTheme.shapes.small).background(fill))
                Box(Modifier.size(width = 64.dp, height = 18.dp).clip(CircleShape).background(fill))
            }
        }
    }
}
