/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.datastore.search

import com.russhwolf.settings.Settings

/** Global search's Recent searches (D5), kept per signed-in user so a shared device never mixes officers'. */
interface RecentSearchStore {
    /** The saved queries for [userId] in [scope] (where search was opened), newest first. */
    fun queries(userId: Long, scope: String): List<String>

    /** Replaces [userId]'s saved queries in [scope] with [queries], newest first. */
    fun setQueries(userId: Long, scope: String, queries: List<String>)
}

internal const val RECENT_SEARCH_KEY = "fork.search.recent"

/** [Settings]-backed: one plain key per user, the queries joined by a separator no one types. */
class SettingsRecentSearchStore(private val plainSettings: Settings) : RecentSearchStore {

    override fun queries(userId: Long, scope: String): List<String> =
        plainSettings.getStringOrNull(key(userId, scope))?.split(SEPARATOR)?.filter { it.isNotEmpty() }.orEmpty()

    override fun setQueries(userId: Long, scope: String, queries: List<String>) {
        if (queries.isEmpty()) {
            plainSettings.remove(key(userId, scope))
        } else {
            plainSettings.putString(key(userId, scope), queries.joinToString(SEPARATOR))
        }
    }

    private fun key(userId: Long, scope: String) = "$RECENT_SEARCH_KEY.$scope.$userId"

    private companion object {
        /** ASCII unit separator: a query can hold a comma or a space, never this. */
        const val SEPARATOR = "\u001F"
    }
}
