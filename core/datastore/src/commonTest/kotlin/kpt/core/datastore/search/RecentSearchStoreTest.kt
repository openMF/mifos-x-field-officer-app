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

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class RecentSearchStoreTest {

    private val plain = MapSettings()

    private fun store() = SettingsRecentSearchStore(plainSettings = plain)

    @Test
    fun eachUserHasTheirOwnQueriesAndTheySurviveARestart() {
        store().setQueries(7, "all", listOf("Rampur", "Meena Kumari, Rampur", "000004521"))
        store().setQueries(8, "all", listOf("Sitapur"))
        store().setQueries(7, "client", listOf("Lakshmi"))

        assertEquals(listOf("Rampur", "Meena Kumari, Rampur", "000004521"), store().queries(7, "all"))
        assertEquals(listOf("Sitapur"), store().queries(8, "all"))
        // Each place search opens from keeps its own.
        assertEquals(listOf("Lakshmi"), store().queries(7, "client"))
        assertEquals(emptyList(), store().queries(9, "all"))
    }

    @Test
    fun anEmptyListRemovesTheKey() {
        store().setQueries(7, "all", listOf("Rampur"))
        store().setQueries(7, "all", emptyList())
        assertEquals(emptyList(), store().queries(7, "all"))
        assertEquals(emptySet(), plain.keys)
    }
}
