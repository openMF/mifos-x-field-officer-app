/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kpt.core.data.search.RecentSearchesRepository

/** In memory, with the real rules: newest first, de-duplicated ignoring case, five kept. */
@ExperimentalDataTestingApi
class FakeRecentSearchesRepository(initial: Map<String, List<String>> = emptyMap()) : RecentSearchesRepository {
    /** The saved queries per scope. */
    val saved = MutableStateFlow(initial)

    override fun recent(scope: String): Flow<List<String>> = saved.map { it[scope].orEmpty() }

    override suspend fun save(scope: String, query: String) {
        val q = query.trim()
        if (q.length < 2) return
        update(scope) { (listOf(q) + it.filterNot { old -> old.equals(q, ignoreCase = true) }).take(5) }
    }

    override suspend fun remove(scope: String, query: String) = update(scope) { it - query }

    override suspend fun clear(scope: String) = update(scope) { emptyList() }

    private fun update(scope: String, change: (List<String>) -> List<String>) {
        saved.value = saved.value + (scope to change(saved.value[scope].orEmpty()))
    }
}
