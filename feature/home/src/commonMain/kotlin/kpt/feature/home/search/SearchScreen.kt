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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.designsystem.layout.currentWindowWidth
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.effects.EventsEffect
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.SearchScope
import kpt.core.model.search.SearchType
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Global search (D5, MIFOSAC-861; Stitch "Search — …" frames, export 18). Opened from Home's search bar with the
 * field focused; back returns to Home.
 *
 * @param onBack leaves search
 * @param onOpen opens a found record by kind and id
 * @param onOpenRecent opens a recently opened record
 * @param preselect the record kind to pre-filter to on open (a Home action that acts on one kind), or
 *   null to open on all kinds
 */
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpen: (SearchType, Long) -> Unit,
    onOpenRecent: (RecentRecord) -> Unit,
    modifier: Modifier = Modifier,
    preselect: SearchType? = null,
    viewModel: SearchViewModel = koinViewModel { parametersOf(SearchScope.Everything) },
) {
    val base by viewModel.stateFlow.collectAsStateWithLifecycle()
    // The results stream is exposed, not copied into the ViewModel's state (vm-stream-idiom); the
    // screen resolves it with the freshness error into the rows + server state it renders.
    val found by viewModel.results.state.collectAsStateWithLifecycle(ScreenState.Loading)
    val fresh by viewModel.results.freshness.collectAsStateWithLifecycle(FreshnessSignal.initial())
    // Fold each emission onto the last rendered state so a failure keeps the rows already on screen.
    val state by produceState(base, base, found, fresh) {
        value = viewModel.foldResults(value, base, found, fresh.lastError)
    }
    // An action opened Search for one kind (e.g. a client to add a note to) — select that chip so the
    // results are already narrowed. The officer can still tap "All" or another chip to widen it.
    LaunchedEffect(preselect) {
        if (preselect != null) viewModel.trySendAction(SearchAction.SelectChip(preselect))
    }
    EventsEffect(viewModel.eventFlow) { event ->
        when (event) {
            is SearchEvent.Open -> onOpen(event.type, event.id)
            is SearchEvent.OpenRecent -> onOpenRecent(event.record)
        }
    }
    SearchContent(state = state, onAction = viewModel::trySendAction, onBack = onBack, modifier = modifier)
}

/**
 * Stateless search, for previews and tests. Phone: the full-width search view with 16dp gutters. From 600dp: a 720dp
 * column centred beside the shell's rail or drawer (`md:max-w-[720px] md:mx-auto md:px-6`), never a phone column.
 */
@Composable
internal fun SearchContent(
    state: SearchState,
    onAction: (SearchAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    width: WindowWidth = currentWindowWidth(),
    autofocus: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag(SearchTags.SCREEN),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SearchFieldRow(state, onAction, onBack, width, autofocus)
        SearchPane(state, onAction, width)
    }
}

/** The search view's field: `pt-4`, the page gutters, the 720dp column from 600dp. */
@Composable
internal fun SearchFieldRow(
    state: SearchState,
    onAction: (SearchAction) -> Unit,
    onBack: () -> Unit,
    width: WindowWidth,
    autofocus: Boolean,
) {
    SearchField(state.query, state.hint, autofocus, onAction, onBack, Modifier.column(width).padding(top = 16.dp))
}

/** Under the field: the type chips (`gap-3`), then the status line and the list (`gap-4`). */
@Composable
internal fun SearchPane(state: SearchState, onAction: (SearchAction) -> Unit, width: WindowWidth) {
    Column(
        modifier = Modifier.column(width).padding(top = if (state.showsChips) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.showsChips) TypeChips(state.types, state.chip, onAction)
        // The status line sits in the page's gap-4 flow; the list's own pt-1 applies only without it.
        val line = state.searched != null && state.serverState in LINE_STATES
        if (line && state.serverState == ServerState.Offline) OfflineLine()
        if (line && state.serverState == ServerState.Failed) ServerErrorLine(onAction)
        Body(state, onAction, topPadding = if (line) 0.dp else 4.dp)
    }
}

/** Phone: full width in 16dp gutters. From 600dp: `md:max-w-[720px] md:mx-auto md:px-6`, never a phone column. */
private fun Modifier.column(width: WindowWidth): Modifier {
    val compact = width == WindowWidth.Compact
    return then(if (compact) Modifier else Modifier.widthIn(max = COLUMN))
        .fillMaxWidth()
        .padding(horizontal = if (compact) 16.dp else 24.dp)
}

@Composable
private fun Body(state: SearchState, onAction: (SearchAction) -> Unit, topPadding: Dp) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = topPadding, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(if (state.view == SearchView.Results) 20.dp else 24.dp),
    ) {
        when (state.view) {
            SearchView.Recents -> {
                if (state.recentSearches.isNotEmpty()) item { RecentSearches(state.recentSearches, onAction) }
                val recents = state.visibleRecentlyOpened
                if (recents.isNotEmpty()) item { RecentlyOpened(recents, onAction) }
            }
            SearchView.NoRecents -> item { NoRecents() }
            SearchView.Searching -> item { ResultsShimmer() }
            SearchView.NoResults -> item { NoResults(state.searched.orEmpty(), state.chip != null, onAction) }
            SearchView.Results -> results(state, onAction)
        }
    }
}

/** All: up to 3 per type with See all; a chip: every row of its type, no header. */
private fun LazyListScope.results(state: SearchState, onAction: (SearchAction) -> Unit) {
    val max = if (state.chip == null) GROUP_ROWS else null
    state.groups.forEachIndexed { i, group ->
        item(key = group.type) {
            ResultGroup(
                group = group,
                max = max,
                onAction = onAction,
                modifier = if (i == 0) Modifier.testTag(SearchTags.RESULTS) else Modifier,
            )
        }
    }
}

/** The server states that draw a line above the results. */
private val LINE_STATES = setOf(ServerState.Offline, ServerState.Failed)

/** md:max-w-[720px]. */
private val COLUMN: Dp = 720.dp

/** Rows per type while All is selected. */
private const val GROUP_ROWS = 3
