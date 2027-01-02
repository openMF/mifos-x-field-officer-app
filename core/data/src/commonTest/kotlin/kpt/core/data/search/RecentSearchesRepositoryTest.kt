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

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kpt.core.base.common.manager.DispatcherManager
import kpt.core.data.testVault
import kpt.core.data.search.impl.RecentSearchesRepositoryImpl
import kpt.core.datastore.prefs.ForkPreferencesRepositoryImpl
import kpt.core.datastore.prefs.UserPreferencesRepositoryImpl
import kpt.core.datastore.search.SettingsRecentSearchStore
import kpt.core.model.objects.users.User
import kotlin.test.Test
import kotlin.test.assertEquals

class RecentSearchesRepositoryTest {

    private val dispatchers = object : DispatcherManager {
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val main: MainCoroutineDispatcher = Dispatchers.Main
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        override val appScope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined)
    }
    private val plain = MapSettings()
    private val preferences = MapSettings().let { secure ->
        ForkPreferencesRepositoryImpl(
            UserPreferencesRepositoryImpl(plain, secure, dispatchers, testVault(secure)),
            plain,
            secure,
            dispatchers,
        )
    }
    private val repository = RecentSearchesRepositoryImpl(SettingsRecentSearchStore(plain), preferences)

    @Test
    fun theLastFiveDistinctQueriesNewestFirst() = runTest {
        preferences.updateFineractUser(User(userId = 7))
        listOf("Rampur", "Meena", "rampur ", "Sitapur", "Kheri", "000004521", "Lakshmi")
            .forEach { repository.save("all", it) }
        // "rampur " replaced "Rampur" (same query, case and spaces aside), and the oldest fell off past five.
        assertEquals(listOf("Lakshmi", "000004521", "Kheri", "Sitapur", "rampur"), repository.recent("all").first())
    }

    @Test
    fun removeOneOrClearAllAndEachOfficerKeepsTheirOwn() = runTest {
        preferences.updateFineractUser(User(userId = 7))
        repository.save("all", "Rampur")
        repository.save("all", "Meena")
        repository.remove("all", "Rampur")
        assertEquals(listOf("Meena"), repository.recent("all").first())

        preferences.updateFineractUser(User(userId = 8))
        assertEquals(emptyList(), repository.recent("all").first())
        repository.save("all", "Sitapur")
        repository.clear("all")
        assertEquals(emptyList(), repository.recent("all").first())

        preferences.updateFineractUser(User(userId = 7))
        assertEquals(listOf("Meena"), repository.recent("all").first())
    }

    @Test
    fun blankAndOneLetterQueriesAreNotSaved() = runTest {
        preferences.updateFineractUser(User(userId = 7))
        repository.save("all", "  ")
        repository.save("all", "L")
        assertEquals(emptyList(), repository.recent("all").first())
    }
}
