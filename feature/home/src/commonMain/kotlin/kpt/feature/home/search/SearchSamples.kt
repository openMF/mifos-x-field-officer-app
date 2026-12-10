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

import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.SearchHit
import kpt.core.model.search.SearchStatus
import kpt.core.model.search.SearchType

/** The D5 frames' data (search ui.yaml#state_detail), shared by the previews and the UI tests. */
internal object SearchSamples {
    private val active = SearchStatus.ACTIVE

    val recents = SearchState(
        types = SearchType.entries,
        recentSearches = listOf("Rampur", "Meena Kumari", "000004521"),
        recentlyOpened = listOf(
            RecentRecord(RecentKind.CLIENT, 12, "Lakshmi Devi", "000000012", "Rampur Centre"),
            RecentRecord(RecentKind.CENTER, 3, "Rampur Centre", detail = "Tue 10:00 · 12 clients"),
            RecentRecord(RecentKind.LOAN, 4530, "Business loan · Meena Kumari", "000004530"),
            RecentRecord(RecentKind.GROUP, 203, "Sitapur Mahila Group", detail = "Sitapur Centre · 9 members"),
        ),
    )

    private val clients = listOf(
        SearchHit(SearchType.CLIENT, 12, "Lakshmi Devi", "000000012", "Rampur Centre", "CENTRAL", active, true),
        SearchHit(SearchType.CLIENT, 47, "Lakshmi Bai", "000000047", "Sitapur Mahila Group", "CENTRAL", active, true),
        SearchHit(SearchType.CLIENT, 81, "Lakshmana Rao", "000000081", "Rampur Centre", status = SearchStatus.PENDING),
        SearchHit(SearchType.CLIENT, 96, "Lakshmi Kumari", "000000096", "Kheri Centre", status = SearchStatus.CLOSED),
    )

    private val others = listOf(
        SearchHit(SearchType.GROUP, 203, "Lakshmi Self-Help Group", "000000203", "Rampur Centre", status = active),
        SearchHit(SearchType.LOAN, 4521, "Business loan", "000004521", "Lakshmi Devi", status = active),
        SearchHit(SearchType.LOAN, 4488, "Agriculture loan", "000004488", "Lakshmi Bai", status = SearchStatus.CLOSED),
        SearchHit(SearchType.SAVINGS, 7812, "Voluntary savings", "000007812", "Lakshmi Devi", status = active),
    )

    private val searchedLaks = recents.copy(query = "Laks", searched = "Laks")

    val searching = searchedLaks.copy(hits = null)

    val grouped = searchedLaks.copy(hits = clients + others, serverState = ServerState.Done)

    // A chip searches its own type, so the stream holds only that type's rows.
    val clientsOnly = grouped.copy(chip = SearchType.CLIENT, hits = clients)

    val noResults = recents.copy(
        query = "Laksmy",
        searched = "Laksmy",
        chip = SearchType.CLIENT,
        hits = emptyList(),
        serverState = ServerState.Done,
    )

    private val onDevice = listOf(
        clients[0],
        clients[1],
        SearchHit(SearchType.LOAN, 4521, "Business loan", "000004521", "Lakshmi Devi", "CENTRAL", active, true),
    )

    val offline = searchedLaks.copy(hits = onDevice, serverState = ServerState.Offline)

    val serverError = searchedLaks.copy(hits = onDevice, serverState = ServerState.Failed)

    val noRecents = SearchState(types = SearchType.entries)
}
