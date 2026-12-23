/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.search.impl

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.data.search.RecentSearchesRepository
import kpt.core.datastore.prefs.ForkPreferencesRepository
import kpt.core.datastore.search.RecentSearchStore

/** Kept per signed-in user, as Recently opened is, so a shared device never shows one officer another's searches. */
@RepositoryBinding(binds = RecentSearchesRepository::class)
internal class RecentSearchesRepositoryImpl(
    private val store: RecentSearchStore,
    private val preferences: ForkPreferencesRepository,
) : RecentSearchesRepository {

    /** Bumped on every write: the store is not observable, so this is what makes [recent] re-read it. */
    private val writes = MutableStateFlow(0)

    private val userId: Long get() = preferences.fineractUser.value.userId

    override fun recent(scope: String): Flow<List<String>> =
        combine(preferences.fineractUser.map { it.userId }.distinctUntilChanged(), writes) { id, _ ->
            store.queries(id, scope)
        }

    override suspend fun save(scope: String, query: String) {
        val q = query.trim()
        if (q.length < MIN_CHARS) return
        write(scope, listOf(q) + store.queries(userId, scope).filterNot { it.equals(q, ignoreCase = true) })
    }

    override suspend fun remove(scope: String, query: String) =
        write(scope, store.queries(userId, scope).filterNot { it == query })

    override suspend fun clear(scope: String) = write(scope, emptyList())

    private fun write(scope: String, queries: List<String>) {
        store.setQueries(userId, scope, queries.take(KEEP))
        writes.value++
    }

    private companion object {
        const val KEEP = 5
        const val MIN_CHARS = 2
    }
}
