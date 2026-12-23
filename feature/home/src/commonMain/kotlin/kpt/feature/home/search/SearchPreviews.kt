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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.designsystem.theme.KptTheme

@Composable
private fun Frame(state: SearchState, width: WindowWidth = WindowWidth.Compact) {
    KptTheme(darkTheme = false) {
        SearchContent(state = state, onAction = {}, onBack = {}, width = width, autofocus = false)
    }
}

/** "Search — Recents". */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SearchRecentsPreview() = Frame(SearchSamples.recents)

/** no_recents — no Stitch frame; one guidance line under the chips. */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SearchNoRecentsPreview() = Frame(SearchSamples.noRecents)

/** "Search — Searching". */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SearchSearchingPreview() = Frame(SearchSamples.searching)

/** "Search — Results". */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SearchResultsPreview() = Frame(SearchSamples.grouped)

/** "Search — Results" at the tablet review width: the 720dp column. */
@Preview(widthDp = 744, heightDp = 1024)
@Composable
internal fun SearchResultsTabletPreview() = Frame(SearchSamples.grouped, WindowWidth.Medium)

/** "Search — Results" at the wide review width. */
@Preview(widthDp = 1000, heightDp = 1024)
@Composable
internal fun SearchResultsWidePreview() = Frame(SearchSamples.grouped, WindowWidth.Expanded)

/** "Search — Clients only". */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SearchClientsOnlyPreview() = Frame(SearchSamples.clientsOnly)

/** "Search — No results". */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SearchNoResultsPreview() = Frame(SearchSamples.noResults)

/** "Search — Offline". */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SearchOfflinePreview() = Frame(SearchSamples.offline)

/** "Search — Server error". */
@Preview(widthDp = 412, heightDp = 884)
@Composable
internal fun SearchServerErrorPreview() = Frame(SearchSamples.serverError)
