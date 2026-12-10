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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kpt.core.designsystem.icon.AppIcons
import kpt.feature.collectionsheet.generated.resources.Res
import kpt.feature.collectionsheet.generated.resources.feature_collect_months
import kpt.feature.collectionsheet.generated.resources.feature_collect_weekdays
import kpt.feature.collectionsheet.ui.today.Amount
import org.jetbrains.compose.resources.stringArrayResource

/** `2026-12-10` → `Thu 10 Dec`, in the device's language. */
@Composable
internal fun shortDate(iso: String): String {
    val date = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return iso
    val days = stringArrayResource(Res.array.feature_collect_weekdays)
    val months = stringArrayResource(Res.array.feature_collect_months)
    // Non-breaking: a date is never split across lines ("Thu 10 / Dec").
    return "${days[date.dayOfWeek.ordinal]}\u00A0${date.day}\u00A0${months[date.month.ordinal]}"
}

/** Amounts in different currencies, side by side and never added: `MX$1,958 · US$40`. */
internal fun List<Amount>.joined(): String = joinToString(" · ") { it.formatted() }

/** A status pill: `px-3 py-1 rounded-full label-md`. */
@Composable
internal fun StatusPill(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = content,
        modifier = modifier.clip(CircleShape).background(container).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

/** The offline line: `min-h-[40px] px-3 rounded bg-surface-container`, cloud_off 18dp, body-md. */
@Composable
internal fun OfflineLine(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            AppIcons.CloudOff,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
