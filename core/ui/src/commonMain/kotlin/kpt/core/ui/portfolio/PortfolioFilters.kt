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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.icon.AppIcons
import kpt.core.ui.generated.resources.Res
import kpt.core.ui.generated.resources.core_ui_list_clear_search
import kpt.core.ui.generated.resources.core_ui_list_office
import kpt.core.ui.generated.resources.core_ui_list_office_chip
import kpt.core.ui.generated.resources.core_ui_list_remove_filter
import kpt.core.ui.generated.resources.core_ui_list_reset
import kpt.core.ui.generated.resources.core_ui_list_search_hint
import kpt.core.ui.generated.resources.core_ui_list_show
import kpt.core.ui.generated.resources.core_ui_list_sort_by
import kpt.core.ui.generated.resources.core_ui_list_sort_default
import kpt.core.ui.generated.resources.core_ui_list_sort_filter
import kpt.core.ui.generated.resources.core_ui_list_sort_filter_active
import kpt.core.ui.generated.resources.core_ui_list_sort_label
import org.jetbrains.compose.resources.stringResource

/*
 * The search, filter and sort pattern shared by the client, group and center lists (Stitch
 * "… - Search and filter" / "… - Sort and filter sheet", approved 2026-11-30): a pinned pill search
 * with the sort-and-filter button inside it, removable chips for the offices in force, a summary line
 * that names the sort, and a bottom sheet holding sort and office. Nothing here knows the entity —
 * each list passes its own labels and counts.
 */

/**
 * The pinned pill search: search icon, the query, a clear button once typed, and the
 * sort-and-filter button with a badge counting the filters in force (sort + offices).
 */
@Composable
fun PortfolioSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    activeFilters: Int,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filterLabel = if (activeFilters > 0) {
        stringResource(Res.string.core_ui_list_sort_filter_active, activeFilters)
    } else {
        stringResource(Res.string.core_ui_list_sort_filter)
    }
    val clearLabel = stringResource(Res.string.core_ui_list_clear_search)
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        shape = CircleShape,
        placeholder = { Text(stringResource(Res.string.core_ui_list_search_hint)) },
        leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(AppIcons.Close, contentDescription = clearLabel)
                    }
                }
                IconButton(onClick = onOpenFilters, modifier = Modifier.testTag(PortfolioTestTags.FILTER_BUTTON)) {
                    BadgedBox(
                        badge = {
                            if (activeFilters > 0) {
                                Badge(
                                    containerColor = KptTheme.colorScheme.primary,
                                    contentColor = KptTheme.colorScheme.onPrimary,
                                ) { Text(activeFilters.toString()) }
                            }
                        },
                    ) {
                        Icon(AppIcons.FilterList, contentDescription = filterLabel)
                    }
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = KptTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = KptTheme.colorScheme.surfaceContainerHigh,
            focusedBorderColor = KptTheme.colorScheme.primary,
            unfocusedBorderColor = Color.Transparent,
        ),
        modifier = modifier.fillMaxWidth().testTag(PortfolioTestTags.SEARCH),
    )
}

/** One removable chip per office in force — "Office: CENTRAL ✕". Draws nothing when none are. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveOfficeChips(offices: Set<String>, onRemove: (String) -> Unit, modifier: Modifier = Modifier) {
    if (offices.isEmpty()) return
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
        offices.sorted().forEach { office ->
            val label = stringResource(Res.string.core_ui_list_office_chip, office)
            InputChip(
                selected = true,
                onClick = { onRemove(office) },
                label = { Text(label) },
                trailingIcon = {
                    Icon(
                        AppIcons.Close,
                        contentDescription = stringResource(Res.string.core_ui_list_remove_filter, label),
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }
    }
}

/**
 * "42 of 100 clients" on the left, "Sort: Activation date ▾" on the right; the sort opens the sheet.
 * A null [sortLabel] reads "Sort: Default order".
 */
@Composable
fun SummaryLine(
    count: @Composable () -> Unit,
    sortLabel: String?,
    onSortClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sortName = sortLabel ?: stringResource(Res.string.core_ui_list_sort_default)
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(modifier = Modifier.weight(1f)) { count() }
        TextButton(onClick = onSortClick, modifier = Modifier.testTag(PortfolioTestTags.SORT_BUTTON)) {
            Text(
                stringResource(Res.string.core_ui_list_sort_label, sortName),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(AppIcons.ArrowDropDown, contentDescription = null)
        }
    }
}

/**
 * Sort and office in one bottom sheet. Choices apply as they are tapped, so [showCount] ("42 clients")
 * is always the live result; Show closes the sheet, Reset clears sort and offices. [sortOptions] are
 * the list's own sort labels; index -1 is the server's default order. The office section appears only
 * when the rows span more than one office.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortFilterSheet(
    sortOptions: List<String>,
    selectedSort: Int,
    onSortSelected: (Int) -> Unit,
    offices: List<String>,
    selectedOffices: Set<String>,
    onToggleOffice: (String) -> Unit,
    showCount: String,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier.testTag(PortfolioTestTags.SHEET),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = KptTheme.spacing.lg),
            ) {
                Text(stringResource(Res.string.core_ui_list_sort_filter), style = KptTheme.typography.titleLarge)
                Spacer(Modifier.size(KptTheme.spacing.md))
                SectionLabel(stringResource(Res.string.core_ui_list_sort_by))
                SortRow(stringResource(Res.string.core_ui_list_sort_default), selectedSort == -1) { onSortSelected(-1) }
                sortOptions.forEachIndexed { index, label ->
                    SortRow(label, selectedSort == index) { onSortSelected(index) }
                }
                if (offices.size > 1) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = KptTheme.spacing.sm))
                    SectionLabel(stringResource(Res.string.core_ui_list_office))
                    offices.forEach { office ->
                        OfficeRow(office, office in selectedOffices) { onToggleOffice(office) }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(KptTheme.spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            ) {
                TextButton(onClick = onReset, modifier = Modifier.testTag(PortfolioTestTags.SHEET_RESET)) {
                    Text(stringResource(Res.string.core_ui_list_reset))
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).testTag(PortfolioTestTags.SHEET_SHOW),
                ) {
                    Text(stringResource(Res.string.core_ui_list_show, showCount))
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = KptTheme.typography.labelLarge,
        color = KptTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = KptTheme.spacing.xs),
    )
}

@Composable
private fun SortRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = KptTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = if (selected) KptTheme.colorScheme.primary else KptTheme.colorScheme.onSurface,
        )
        RadioButton(selected = selected, onClick = null)
    }
}

@Composable
private fun OfficeRow(office: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(vertical = KptTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcons.Business, contentDescription = null, tint = KptTheme.colorScheme.onSurfaceVariant)
        Text(office, modifier = Modifier.weight(1f).padding(start = KptTheme.spacing.md))
        Checkbox(checked = checked, onCheckedChange = null)
    }
}
