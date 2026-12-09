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

import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kpt.core.base.designsystem.layout.currentWindowWidth
import kpt.core.base.ui.effects.EventsEffect
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.SearchScope
import kpt.core.model.search.SearchType
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/*
 * Global search, used the same way everywhere (D5): a screen places [GlobalSearchBar] around its own collapsed bar
 * or search icon, and [GlobalSearchOverlay] once, both on one remembered SearchBarState. Opening grows the search
 * view out of that bar (Material 3's expanded full-screen search bar: the container transform, Back to close);
 * the screen's [SearchScope] decides what it looks in and whose Recent searches it shows — Home everything, a
 * section its own kind.
 */

/**
 * The collapsed end of global search: [collapsed] draws the screen's own bar or icon and calls `open` on tap. The
 * expanded view animates from where this sits.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchBar(
    state: SearchBarState,
    modifier: Modifier = Modifier,
    collapsed: @Composable (open: () -> Unit) -> Unit,
) {
    val coroutines = rememberCoroutineScope()
    SearchBar(
        state = state,
        inputField = { collapsed { coroutines.launch { state.animateToExpanded() } } },
        modifier = modifier,
        colors = SearchBarDefaults.colors(containerColor = Color.Transparent),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    )
}

/**
 * The expanded end of global search, over the whole window. Opening a result closes it and leaves through
 * [onOpen] / [onOpenRecent]; closing it (back arrow or system Back) clears the query.
 *
 * @param scope what it looks in and whose Recent searches it keeps
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchOverlay(
    state: SearchBarState,
    scope: SearchScope,
    onOpen: (SearchType, Long) -> Unit,
    onOpenRecent: (RecentRecord) -> Unit,
) {
    val viewModel: SearchViewModel = koinViewModel(key = "search:${scope.id}") { parametersOf(scope) }
    val ui by viewModel.stateFlow.collectAsStateWithLifecycle()
    val coroutines = rememberCoroutineScope()
    val close: () -> Unit = { coroutines.launch { state.animateToCollapsed() } }
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == SearchBarValue.Collapsed) viewModel.trySendAction(SearchAction.Close)
    }
    EventsEffect(viewModel.eventFlow) { event ->
        state.snapTo(0f)
        when (event) {
            is SearchEvent.Open -> onOpen(event.type, event.id)
            is SearchEvent.OpenRecent -> onOpenRecent(event.record)
        }
    }
    val width = currentWindowWidth()
    ExpandedFullScreenSearchBar(
        state = state,
        inputField = { SearchFieldRow(ui, viewModel::trySendAction, close, width, autofocus = true) },
        colors = SearchBarDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface,
            dividerColor = Color.Transparent,
        ),
    ) {
        SearchPane(ui, viewModel::trySendAction, width)
    }
}
