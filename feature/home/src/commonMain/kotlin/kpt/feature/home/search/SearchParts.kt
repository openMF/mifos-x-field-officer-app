/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.SearchType
import kpt.feature.home.dashboard.SearchHint
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_d4_search_hint
import kpt.feature.home.generated.resources.feature_home_d4_search_hint_supervisor
import kpt.feature.home.generated.resources.feature_home_d4_search_hint_viewer
import kpt.feature.home.generated.resources.feature_home_d5_back
import kpt.feature.home.generated.resources.feature_home_d5_chip_all
import kpt.feature.home.generated.resources.feature_home_d5_chip_centres
import kpt.feature.home.generated.resources.feature_home_d5_chip_clients
import kpt.feature.home.generated.resources.feature_home_d5_chip_groups
import kpt.feature.home.generated.resources.feature_home_d5_chip_loans
import kpt.feature.home.generated.resources.feature_home_d5_chip_savings
import kpt.feature.home.generated.resources.feature_home_d5_clear_all
import kpt.feature.home.generated.resources.feature_home_d5_clear_query
import kpt.feature.home.generated.resources.feature_home_d5_filter
import kpt.feature.home.generated.resources.feature_home_d5_recent_searches
import kpt.feature.home.generated.resources.feature_home_d5_recently_opened
import kpt.feature.home.generated.resources.feature_home_d5_remove_recent
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The M3 search view header: `min-h-[56px] px-1.5 rounded-full bg-surface-container-high ring-2 ring-primary`, a 48dp
 * back arrow, the query in body-lg and, while there is text, a 48dp clear (×). Focused with the keyboard up on
 * open; the keyboard's Search key searches at once.
 */
@Composable
internal fun SearchField(
    query: String,
    hint: SearchHint,
    autofocus: Boolean,
    onAction: (SearchAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    if (autofocus) LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val placeholder = stringResource(hint.text())
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .border(2.dp, colors.primary, CircleShape)
            .background(colors.surfaceContainerHigh, CircleShape)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag(SearchTags.BACK)) {
            Icon(
                AppIcons.Back,
                contentDescription = stringResource(Res.string.feature_home_d5_back),
                tint = colors.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
        BasicTextField(
            value = query,
            onValueChange = { onAction(SearchAction.QueryChanged(it)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onAction(SearchAction.Submit) }),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
                .semantics { contentDescription = placeholder }
                .testTag(SearchTags.FIELD),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                    }
                    field()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onAction(SearchAction.Clear) },
                modifier = Modifier.size(48.dp).testTag(SearchTags.CLEAR),
            ) {
                Icon(
                    AppIcons.Close,
                    contentDescription = stringResource(Res.string.feature_home_d5_clear_query),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun SearchHint.text(): StringResource = when (this) {
    SearchHint.Records -> Res.string.feature_home_d4_search_hint
    SearchHint.Branch -> Res.string.feature_home_d4_search_hint_supervisor
    SearchHint.Reading -> Res.string.feature_home_d4_search_hint_viewer
}

/**
 * type_chips: `flex gap-2 overflow-x-auto py-0.5` of 40dp label-lg pills — selected primary-container with an 18dp
 * check, the rest surface-container-high. All, then each readable type.
 */
@Composable
internal fun TypeChips(types: List<SearchType>, chip: SearchType?, onAction: (SearchAction) -> Unit) {
    val description = stringResource(Res.string.feature_home_d5_filter)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp)
            .semantics { contentDescription = description }
            .testTag(SearchTags.CHIPS),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (listOf<SearchType?>(null) + types).forEach { type ->
            val selected = type == chip
            val colors = MaterialTheme.colorScheme
            Row(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.primaryContainer else colors.surfaceContainerHigh)
                    .clickable { onAction(SearchAction.SelectChip(type)) }
                    .padding(horizontal = 16.dp)
                    .testTag(SearchTags.chip(type)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val content = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                if (selected) {
                    Icon(AppIcons.Check, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
                }
                Text(stringResource(type.label()), style = MaterialTheme.typography.labelLarge, color = content)
            }
        }
    }
}

/** A chip's and a group header's name. */
internal fun SearchType?.label(): StringResource = when (this) {
    null -> Res.string.feature_home_d5_chip_all
    SearchType.CLIENT -> Res.string.feature_home_d5_chip_clients
    SearchType.GROUP -> Res.string.feature_home_d5_chip_groups
    SearchType.CENTRE -> Res.string.feature_home_d5_chip_centres
    SearchType.LOAN -> Res.string.feature_home_d5_chip_loans
    SearchType.SAVINGS -> Res.string.feature_home_d5_chip_savings
}

/** A section label: title-sm in primary. */
@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

/** A primary label-lg text button, `min-h-[40px] px-3 rounded-full`. */
@Composable
internal fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

/** recent_searches: header with Clear all, then 48dp rows — history icon, the query, a 40dp ×. */
@Composable
internal fun RecentSearches(queries: List<String>, onAction: (SearchAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.testTag(SearchTags.RECENT_SEARCHES), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionLabel(stringResource(Res.string.feature_home_d5_recent_searches))
            TextAction(
                stringResource(Res.string.feature_home_d5_clear_all),
                onClick = { onAction(SearchAction.ClearRecents) },
                modifier = Modifier.offset(x = 12.dp).testTag(SearchTags.CLEAR_ALL),
            )
        }
        Column {
            queries.forEach { query ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        AppIcons.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        query,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onAction(SearchAction.RunRecent(query)) }
                            .padding(vertical = 8.dp)
                            .testTag(SearchTags.recent(query)),
                    )
                    IconButton(
                        onClick = { onAction(SearchAction.RemoveRecent(query)) },
                        modifier = Modifier.size(40.dp).testTag(SearchTags.removeRecent(query)),
                    ) {
                        Icon(
                            AppIcons.Close,
                            contentDescription = stringResource(Res.string.feature_home_d5_remove_recent, query),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/** recently_opened: the last records opened, as two-line rows with initials or the type icon. */
@Composable
internal fun RecentlyOpened(
    records: List<RecentRecord>,
    onAction: (SearchAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.testTag(SearchTags.RECENTLY_OPENED), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionLabel(stringResource(Res.string.feature_home_d5_recently_opened))
        Column {
            records.forEach { record ->
                ResultRow(
                    leading = { RecordLeading(record.kind.searchType(), record.title) },
                    title = record.title,
                    supporting = listOfNotNull(record.accountNo, record.detail).joinToString(" · "),
                    status = null,
                    onClick = { onAction(SearchAction.OpenRecent(record)) },
                )
            }
        }
    }
}

private fun RecentKind.searchType(): SearchType = when (this) {
    RecentKind.CLIENT -> SearchType.CLIENT
    RecentKind.GROUP -> SearchType.GROUP
    RecentKind.CENTER -> SearchType.CENTRE
    RecentKind.LOAN -> SearchType.LOAN
}
