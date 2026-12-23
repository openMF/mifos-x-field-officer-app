/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.document

import kotlinx.coroutines.flow.StateFlow
import kpt.core.model.objects.noncoreobjects.DocumentListPreferences

/** The documents list's remembered sort order and grid/list choice (per device). */
interface DocumentPreferencesRepository {
    /** The current preferences; updates on every [update]. */
    val listPreferences: StateFlow<DocumentListPreferences>

    /** Remembers `preferences` for every documents list on this device. */
    fun update(preferences: DocumentListPreferences)
}
