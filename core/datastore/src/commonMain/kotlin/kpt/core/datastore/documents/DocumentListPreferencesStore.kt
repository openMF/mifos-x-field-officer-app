/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.datastore.documents

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kpt.core.model.objects.noncoreobjects.DocumentListPreferences
import kpt.core.model.objects.noncoreobjects.DocumentSort

/** The documents list's sort order and grid/list choice. */
// datastore-scope: per-device — a viewing preference for this phone, not the officer's account.
interface DocumentListPreferencesStore {
    /** The stored preferences. */
    val preferences: StateFlow<DocumentListPreferences>

    /** Stores `preferences`. */
    fun update(preferences: DocumentListPreferences)
}

internal const val DOCUMENTS_SORT_KEY = "fork.documents.sort"
internal const val DOCUMENTS_GRID_KEY = "fork.documents.grid"

/** [Settings]-backed, on the same plain store as the other device preferences. */
class SettingsDocumentListPreferencesStore(private val plainSettings: Settings) : DocumentListPreferencesStore {

    private val state = MutableStateFlow(read())
    override val preferences: StateFlow<DocumentListPreferences> = state.asStateFlow()

    override fun update(preferences: DocumentListPreferences) {
        plainSettings.putString(DOCUMENTS_SORT_KEY, preferences.sort.name)
        plainSettings.putBoolean(DOCUMENTS_GRID_KEY, preferences.grid)
        state.value = preferences
    }

    private fun read(): DocumentListPreferences {
        val default = DocumentListPreferences()
        val storedSort = plainSettings.getStringOrNull(DOCUMENTS_SORT_KEY)
        return DocumentListPreferences(
            sort = DocumentSort.entries.firstOrNull { it.name == storedSort } ?: default.sort,
            grid = plainSettings.getBoolean(DOCUMENTS_GRID_KEY, default.grid),
        )
    }
}
