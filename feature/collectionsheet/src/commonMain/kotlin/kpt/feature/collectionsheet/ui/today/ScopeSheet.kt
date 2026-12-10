/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kpt.core.designsystem.fieldofficer.component.AppBottomSheet
import kpt.core.designsystem.fieldofficer.component.AppTextFieldDropdown
import kpt.core.designsystem.icon.AppIcons
import kpt.feature.collectionsheet.generated.resources.Res
import kpt.feature.collectionsheet.generated.resources.feature_collect_cancel
import kpt.feature.collectionsheet.generated.resources.feature_collect_day
import kpt.feature.collectionsheet.generated.resources.feature_collect_done
import kpt.feature.collectionsheet.generated.resources.feature_collect_everyone
import kpt.feature.collectionsheet.generated.resources.feature_collect_next_day
import kpt.feature.collectionsheet.generated.resources.feature_collect_office
import kpt.feature.collectionsheet.generated.resources.feature_collect_officer
import kpt.feature.collectionsheet.generated.resources.feature_collect_previous_day
import kpt.feature.collectionsheet.generated.resources.feature_collect_scope_apply
import kpt.feature.collectionsheet.generated.resources.feature_collect_scope_title
import kpt.feature.collectionsheet.ui.CollectTags
import kpt.feature.collectionsheet.ui.shortDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * Whose collections and which day — for users who see the whole office. An officer with a staff record never sees
 * this: their own book is the list.
 */
@Composable
internal fun ScopeSheet(editor: ScopeEditor, onAction: (CollectTodayAction) -> Unit) {
    var calendar by remember { mutableStateOf(false) }
    if (calendar) {
        DayPicker(
            date = editor.date,
            onPick = { onAction(CollectTodayAction.ScopeDate(it)) },
            onDismiss = { calendar = false },
        )
    }
    AppBottomSheet(
        onDismiss = { onAction(CollectTodayAction.CloseScope) },
        modifier = Modifier.testTag(CollectTags.SCOPE_SHEET),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(Res.string.feature_collect_scope_title), style = MaterialTheme.typography.headlineSmall)
            if (editor.offices.isNotEmpty()) {
                AppTextFieldDropdown(
                    value = editor.offices.firstOrNull { it.id == editor.officeId }?.name.orEmpty(),
                    onOptionSelected = { i, _ -> onAction(CollectTodayAction.ScopeOffice(editor.offices[i].id)) },
                    options = editor.offices.map { it.name },
                    label = stringResource(Res.string.feature_collect_office),
                )
            }
            val everyone = stringResource(Res.string.feature_collect_everyone)
            AppTextFieldDropdown(
                value = editor.officers.firstOrNull { it.id == editor.staffId }?.name ?: everyone,
                onOptionSelected = { i, _ ->
                    onAction(CollectTodayAction.ScopeOfficer(if (i == 0) null else editor.officers[i - 1].id))
                },
                options = listOf(everyone) + editor.officers.map { it.name },
                label = stringResource(Res.string.feature_collect_officer),
            )
            Column {
                Text(
                    stringResource(Res.string.feature_collect_day),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onAction(CollectTodayAction.ScopeDay(-1)) },
                        modifier = Modifier.testTag(CollectTags.SCOPE_PREVIOUS_DAY),
                    ) {
                        Icon(AppIcons.ChevronLeft, stringResource(Res.string.feature_collect_previous_day))
                    }
                    // Any day from the calendar; the arrows step one day either side.
                    TextButton(
                        onClick = { calendar = true },
                        modifier = Modifier.weight(1f).testTag(CollectTags.SCOPE_DAY),
                    ) {
                        Icon(AppIcons.Calendar, contentDescription = null, Modifier.padding(end = 8.dp))
                        Text(
                            shortDate(editor.date),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                    }
                    IconButton(
                        onClick = { onAction(CollectTodayAction.ScopeDay(1)) },
                        modifier = Modifier.testTag(CollectTags.SCOPE_NEXT_DAY),
                    ) {
                        Icon(AppIcons.ChevronRight, stringResource(Res.string.feature_collect_next_day))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onAction(CollectTodayAction.CloseScope) }) {
                    Text(stringResource(Res.string.feature_collect_cancel))
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onAction(CollectTodayAction.ApplyScope) },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag(CollectTags.SCOPE_APPLY),
                ) { Text(stringResource(Res.string.feature_collect_scope_apply)) }
            }
        }
    }
}

/** The M3 calendar for the scope's day, as the repayment screen uses it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPicker(date: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val initial = remember(date) {
        runCatching { LocalDate.parse(date).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() }.getOrNull()
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initial)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onPick(Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date.toString())
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag(CollectTags.SCOPE_DAY_CONFIRM),
            ) { Text(stringResource(Res.string.feature_collect_done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.feature_collect_cancel)) }
        },
    ) { DatePicker(state = state) }
}
