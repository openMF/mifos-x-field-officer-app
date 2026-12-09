/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.search

import kotlinx.coroutines.flow.Flow

/**
 * Global search's Recent searches (D5): the signed-in officer's last five queries on this device, kept per scope —
 * the place search was opened from ([kpt.core.model.search.SearchScope.id]).
 */
interface RecentSearchesRepository {
    /** The saved queries in [scope], newest first. */
    fun recent(scope: String): Flow<List<String>>

    /** Saves [query] as the newest; the same query (case and spaces aside) moves up instead of repeating. */
    suspend fun save(scope: String, query: String)

    /** Removes one saved query. */
    suspend fun remove(scope: String, query: String)

    /** Removes every saved query in [scope]. */
    suspend fun clear(scope: String)
}
