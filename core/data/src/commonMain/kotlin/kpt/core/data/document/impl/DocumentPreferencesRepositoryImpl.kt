/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.document.impl

import kotlinx.coroutines.flow.StateFlow
import kpt.core.base.data.annotation.RepositoryBinding
import kpt.core.data.document.DocumentPreferencesRepository
import kpt.core.datastore.documents.DocumentListPreferencesStore
import kpt.core.model.objects.noncoreobjects.DocumentListPreferences

/** A pass-through to the device store: features reach `core/datastore` only through `core/data`. */
@RepositoryBinding(binds = DocumentPreferencesRepository::class)
internal class DocumentPreferencesRepositoryImpl(
    private val store: DocumentListPreferencesStore,
) : DocumentPreferencesRepository {
    override val listPreferences: StateFlow<DocumentListPreferences> = store.preferences

    override fun update(preferences: DocumentListPreferences) = store.update(preferences)
}
