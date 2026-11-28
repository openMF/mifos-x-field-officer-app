/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.DayOfWeekNames
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.theme.finance
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_dashboard_greeting_afternoon
import kpt.feature.home.generated.resources.feature_home_dashboard_greeting_evening
import kpt.feature.home.generated.resources.feature_home_dashboard_greeting_morning
import kpt.feature.home.generated.resources.feature_home_dashboard_offline_label
import kpt.feature.home.ui.TestTags
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** "Mon 26 Oct 2026" — English names, as every date in the app is today (DateHelper). */
internal val headerDate = LocalDate.Format {
    dayOfWeek(DayOfWeekNames.ENGLISH_ABBREVIATED)
    char(' ')
    day()
    char(' ')
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    char(' ')
    year()
}

/** "Oct 26" — the meetings header. */
internal val shortDate = LocalDate.Format {
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    char(' ')
    day()
}

internal fun String.headerDate(): String = runCatching { headerDate.format(LocalDate.parse(this)) }.getOrDefault(this)
internal fun String.shortDate(): String = runCatching { shortDate.format(LocalDate.parse(this)) }.getOrDefault(this)

internal enum class HeaderStyle { Loading, Content, Error, Offline }

@Composable
internal fun Header(header: HomeHeader, style: HeaderStyle) {
    // A preview renders a fixed hour, so its golden does not change with the time of day it was recorded.
    val hour = if (LocalInspectionMode.current) {
        PREVIEW_HOUR
    } else {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour
    }
    val greeting = when {
        hour < NOON -> Res.string.feature_home_dashboard_greeting_morning
        hour < EVENING -> Res.string.feature_home_dashboard_greeting_afternoon
        else -> Res.string.feature_home_dashboard_greeting_evening
    }
    val c = KptTheme.colorScheme
    val parts = listOfNotNull(
        header.officeName.takeIf { it.isNotBlank() },
        header.businessDate?.headerDate(),
        header.instanceName?.takeUnless { style == HeaderStyle.Offline || it.isBlank() },
    )
    // 2026-11-28 redesign: TEXT ONLY. The avatar and the settings gear moved to the shell top bar
    // (cmp-navigation DashboardTopBar — avatar menu → Profile / Settings), so nothing crowds the greeting.
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 1.tw).testTag(TestTags.Home.HEADER),
        verticalArrangement = Arrangement.spacedBy(if (style == HeaderStyle.Loading) 1.5f.tw else 1.tw),
    ) {
        Text(
            text = stringResource(greeting, header.name.toNameCase()),
            style = if (style == HeaderStyle.Loading) {
                KptTheme.typography.titleLarge
            } else {
                KptTheme.typography.headlineSmall
            },
            fontWeight = FontWeight.Bold,
            color = c.onSurface,
            letterSpacing = TIGHT,
        )
        HeaderMeta(parts, style)
    }
}

/** The meta line under the greeting — office, business date and instance, styled per state. */
@Composable
private fun HeaderMeta(parts: List<String>, style: HeaderStyle) {
    val c = KptTheme.colorScheme
    when (style) {
        // 01: one line, text-[11px] medium
        HeaderStyle.Loading -> Text(
            parts.joinToString(META_SEPARATOR),
            style = KptTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = c.onSurfaceVariant,
        )
        // 02: text-xs medium, parts split by 1-unit slate dots
        HeaderStyle.Content -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.tw),
        ) {
            parts.forEachIndexed { i, part ->
                if (i > 0) Box(Modifier.size(1.tw).background(c.outlineVariant, CircleShape))
                Text(
                    part,
                    style = KptTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (i == parts.lastIndex) Modifier.weight(1f, fill = false) else Modifier,
                )
            }
        }
        // 04: a cell-tower glyph in amber leads the meta line
        HeaderStyle.Error -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.5f.tw),
        ) {
            Icon(
                Icons.Outlined.CellTower,
                contentDescription = null,
                tint = c.tertiary,
                modifier = Modifier.size(3.5f.tw),
            )
            Text(
                parts.joinToString(META_SEPARATOR),
                style = KptTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = c.onSurfaceVariant,
            )
        }
        // 05: "· Offline" in rose semibold where the instance name would be
        HeaderStyle.Offline -> {
            val offlineLabel = stringResource(Res.string.feature_home_dashboard_offline_label)
            val negative = MaterialTheme.finance.moneyNegative
            Text(
                buildAnnotatedString {
                    append(parts.joinToString(META_SEPARATOR))
                    append(META_SEPARATOR)
                    withStyle(
                        SpanStyle(color = negative, fontWeight = FontWeight.SemiBold),
                    ) { append(offlineLabel) }
                },
                style = KptTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = c.onSurfaceVariant,
            )
        }
    }
}

/** Fineract usernames are often upper-case ("IRVING"); the greeting reads them as a name. */
internal fun String.toNameCase(): String = if (this == uppercase()) {
    lowercase().split(
        ' ',
    ).joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }
} else {
    this
}

// ── Section chrome (02: h2 text-lg bold · summary text-xs · trailing action) ───────────────────
