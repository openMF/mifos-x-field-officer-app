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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kpt.core.designsystem.theme.LocalFinanceColors
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_d4_avatar_cd
import kpt.feature.home.generated.resources.feature_home_d4_due_amount
import kpt.feature.home.generated.resources.feature_home_d4_first_sync
import kpt.feature.home.generated.resources.feature_home_d4_meetings
import kpt.feature.home.generated.resources.feature_home_d4_months
import kpt.feature.home.generated.resources.feature_home_d4_no_collections
import kpt.feature.home.generated.resources.feature_home_d4_pending_approvals
import kpt.feature.home.generated.resources.feature_home_d4_retry
import kpt.feature.home.generated.resources.feature_home_d4_search_hint
import kpt.feature.home.generated.resources.feature_home_d4_search_hint_branch
import kpt.feature.home.generated.resources.feature_home_d4_search_hint_viewer
import kpt.feature.home.generated.resources.feature_home_d4_sync_cd_failed
import kpt.feature.home.generated.resources.feature_home_d4_sync_cd_offline
import kpt.feature.home.generated.resources.feature_home_d4_sync_cd_synced
import kpt.feature.home.generated.resources.feature_home_d4_sync_cd_waiting
import kpt.feature.home.generated.resources.feature_home_d4_sync_failed
import kpt.feature.home.generated.resources.feature_home_d4_weekdays
import kpt.feature.home.generated.resources.feature_home_d6_sync_cd_downloading
import kpt.feature.home.generated.resources.feature_home_d6_sync_cd_sending
import kpt.feature.home.generated.resources.feature_home_dashboard_greeting_afternoon
import kpt.feature.home.generated.resources.feature_home_dashboard_greeting_evening
import kpt.feature.home.generated.resources.feature_home_dashboard_greeting_morning
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/**
 * The top of Home (ui.yaml#search_bar): `min-h-[56px] pl-4 pr-2 rounded-full bg-light-surface-container gap-2` — search
 * icon, the [hint], the sync icon (48dp) and the avatar (a 36dp circle in a 48dp target). No app name or logo
 * (white-label). The whole bar opens Search; the icons open their own targets. [onSearch] null — no record type the
 * user may read (D5) — drops the search icon and hint and leaves sync and the avatar.
 */
@Composable
internal fun HomeSearchBar(
    hint: SearchHint,
    sync: SyncStatus,
    initials: String,
    firstName: String,
    onSearch: (() -> Unit)?,
    onSync: () -> Unit,
    onAvatar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .then(if (onSearch != null) Modifier.clickable(onClick = onSearch) else Modifier)
            .padding(start = 16.dp, end = 8.dp)
            .testTag(HomeTags.SEARCH_BAR),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onSearch == null) {
            Spacer(Modifier.weight(1f))
        } else {
            SearchHintText(hint, Modifier.weight(1f))
        }
        SyncIconButton(sync = sync, onClick = onSync)
        val avatarCd = stringResource(Res.string.feature_home_d4_avatar_cd, firstName)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onAvatar)
                .semantics { contentDescription = avatarCd }
                .testTag(HomeTags.AVATAR),
            contentAlignment = Alignment.Center,
        ) {
            Initials(initials, Modifier.size(36.dp))
        }
    }
}

/** The bar's search icon and [hint], which fill the space before the sync icon. */
@Composable
private fun SearchHintText(hint: SearchHint, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Search, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Text(
            text = stringResource(
                when (hint) {
                    SearchHint.Records -> Res.string.feature_home_d4_search_hint
                    SearchHint.Branch -> Res.string.feature_home_d4_search_hint_branch
                    SearchHint.Reading -> Res.string.feature_home_d4_search_hint_viewer
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** A circle with the user's or a client's initials — the photo's fallback (`bg-light-primary-container`). */
@Composable
internal fun Initials(initials: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/** What the sync icon says to a screen reader, per [SyncIcon]. */
@Composable
private fun syncIconDescription(sync: SyncStatus): String = when (sync.icon) {
    SyncIcon.Synced -> stringResource(Res.string.feature_home_d4_sync_cd_synced)
    SyncIcon.Waiting -> pluralStringResource(Res.plurals.feature_home_d4_sync_cd_waiting, sync.waiting, sync.waiting)
    SyncIcon.Offline -> stringResource(Res.string.feature_home_d4_sync_cd_offline)
    SyncIcon.Failed -> stringResource(Res.string.feature_home_d4_sync_cd_failed)
    SyncIcon.Sending -> stringResource(Res.string.feature_home_d6_sync_cd_sending)
    SyncIcon.Downloading -> stringResource(Res.string.feature_home_d6_sync_cd_downloading)
}

/**
 * The sync icon (ui.yaml#sync_icon.states_visual): cloud-done synced · cloud-upload + amber count badge waiting ·
 * cloud-download primary while a download runs · cloud-upload primary while a change is being sent (D6) · amber
 * cloud-off offline · cloud-upload + red dot failed. Tapping it opens the Sync & offline sheet (D6).
 */
@Composable
private fun SyncIconButton(sync: SyncStatus, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val finance = LocalFinanceColors.current
    val description = syncIconDescription(sync)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(HomeTags.SYNC_ICON),
        contentAlignment = Alignment.Center,
    ) {
        val (icon, tint) = when {
            sync.firstSync != null -> Icons.Outlined.CloudDownload to colors.primary
            sync.icon == SyncIcon.Synced -> Icons.Outlined.CloudDone to colors.onSurfaceVariant
            sync.icon == SyncIcon.Offline -> Icons.Outlined.CloudOff to finance.urgencyToday
            sync.icon == SyncIcon.Sending -> Icons.Outlined.CloudUpload to colors.primary
            else -> Icons.Outlined.CloudUpload to colors.onSurfaceVariant
        }
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        when (sync.icon) {
            // absolute top-1.5 right-1.5 min-w-4 h-4 px-1 rounded-full bg-light-due-container label-md
            SyncIcon.Waiting -> Text(
                text = sync.waiting.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = finance.onDueContainer,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .sizeIn(minWidth = 16.dp, minHeight = 16.dp)
                    .clip(CircleShape)
                    .background(finance.dueContainer)
                    .padding(horizontal = 4.dp),
            )
            // absolute top-2.5 right-2.5 w-2.5 h-2.5 rounded-full bg-light-error
            SyncIcon.Failed -> Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(colors.error),
            )
            else -> Unit
        }
    }
}

/**
 * The greeting (ui.yaml#greeting): `display-sm-mobile md:display-sm` over a body-lg day line whose amount is
 * title-md in the due colour: the date, then whatever the user's modules hold — today's meetings, the approvals
 * waiting on them (with their office), and the amount still to collect.
 */
@Composable
internal fun HomeGreeting(
    greeting: HomeGreeting,
    hour: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.padding(horizontal = 4.dp).testTag(HomeTags.GREETING),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val hello = when {
            hour < NOON -> Res.string.feature_home_dashboard_greeting_morning
            hour < EVENING -> Res.string.feature_home_dashboard_greeting_afternoon
            else -> Res.string.feature_home_dashboard_greeting_evening
        }
        Text(
            text = stringResource(hello, greeting.firstName),
            style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
            color = colors.onSurface,
        )
        DayLine(greeting)
    }
}

@Composable
private fun DayLine(greeting: HomeGreeting) {
    val date = greeting.businessDate?.let { shortDate(it) } ?: return
    val parts = buildList {
        add(date)
        greeting.meetingsToday?.takeIf { it > 0 }?.let {
            add(pluralStringResource(Res.plurals.feature_home_d4_meetings, it, it))
        }
        // Zero waiting is not news (device-found 2026-12-09: "0 pending approvals" on the day line).
        greeting.pendingApprovals?.takeIf { it > 0 }?.let {
            if (greeting.meetingsToday == null) greeting.officeName.takeIf { name -> name.isNotBlank() }?.let(::add)
            add(pluralStringResource(Res.plurals.feature_home_d4_pending_approvals, it, it))
        }
    }
    val due = greeting.dueToday.takeIf { it.isNotEmpty() }?.format()
    // The amount and its word stay on one line ("MX$4,480 due", never "MX$4,480 / due").
    val dueText = due?.let { stringResource(Res.string.feature_home_d4_due_amount, it).replace(' ', '\u00A0') }
        ?.let { text -> text.replace(due.replace(' ', '\u00A0'), due) }
    val none = stringResource(Res.string.feature_home_d4_no_collections)
    val dueColor = LocalFinanceColors.current.urgencyToday
    val titleMedium = MaterialTheme.typography.titleMedium
    val amountStyle = SpanStyle(color = dueColor, fontWeight = titleMedium.fontWeight, fontSize = titleMedium.fontSize)
    Text(
        text = buildAnnotatedString {
            append(parts.joinToString(SEPARATOR))
            when {
                dueText != null && due != null -> {
                    append(SEPARATOR)
                    val at = dueText.indexOf(due)
                    append(dueText.take(at))
                    withStyle(amountStyle) {
                        append(due)
                    }
                    append(dueText.drop(at + due.length))
                }
                greeting.meetingsToday == 0 -> append(SEPARATOR + none)
            }
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** `2026-12-06` → `Tue 6 Dec`, in the device's language. */
@Composable
internal fun shortDate(iso: String): String {
    val date = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return iso
    val days = stringArrayResource(Res.array.feature_home_d4_weekdays)
    val months = stringArrayResource(Res.array.feature_home_d4_months)
    return "${days[date.dayOfWeek.ordinal]} ${date.day} ${months[date.month.ordinal]}"
}

/**
 * The first sign-in download (state first_sync): `rounded-md bg-light-surface-container-low px-4 py-3`, body-md text
 * and a chevron, a thin determinate line at its foot (`mt-2 h-1 rounded-full`) — the only progress on Home.
 */
@Composable
internal fun FirstSyncRow(progress: Progress, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedMd)
            .background(colors.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(HomeTags.FIRST_SYNC),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(Res.string.feature_home_d4_first_sync, progress.done, progress.total),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        LinearProgressIndicator(
            progress = { if (progress.total > 0) progress.done.toFloat() / progress.total else 0f },
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(4.dp),
            color = colors.primary,
            trackColor = colors.primaryContainer,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

/**
 * The one Home alert (state sync_failed): `min-h-[48px] pl-4 pr-2 rounded-md bg-light-error-container`, error icon,
 * body-md medium text, and a text Retry.
 */
@Composable
internal fun SyncFailedAlert(failed: Int, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedMd)
            .background(colors.errorContainer)
            .padding(start = 16.dp, end = 8.dp)
            .testTag(HomeTags.SYNC_FAILED),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Error, null, tint = colors.onErrorContainer, modifier = Modifier.size(20.dp))
        Text(
            stringResource(Res.string.feature_home_d4_sync_failed, failed),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.onErrorContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry, modifier = Modifier.testTag(HomeTags.RETRY_SYNC)) {
            Text(
                stringResource(Res.string.feature_home_d4_retry),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onErrorContainer,
            )
        }
    }
}

private const val NOON = 12
private const val EVENING = 17
private const val SEPARATOR = " · "
