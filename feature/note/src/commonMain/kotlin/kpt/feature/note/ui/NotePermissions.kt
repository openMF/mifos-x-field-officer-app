/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.note.ui

import kpt.core.common.utils.Constants
import kpt.core.model.access.AppFeature
import kpt.core.model.access.FlowEntry
import kpt.core.model.access.UserAction

/** The permissions behind a note list's add, edit and delete, by the notes' owner. */
internal data class NotePermissions(
    val create: FlowEntry,
    val update: FlowEntry,
    val delete: FlowEntry,
)

/** Fineract keeps a separate permission set per owner: CLIENTNOTE, GROUPNOTE, LOANNOTE. */
internal fun notePermissions(resourceType: String): NotePermissions = when (resourceType) {
    Constants.ENTITY_TYPE_LOANS -> NotePermissions(
        create = FlowEntry(AppFeature.LOANNOTE, UserAction.CREATE),
        update = FlowEntry(AppFeature.LOANNOTE, UserAction.UPDATE),
        delete = FlowEntry(AppFeature.LOANNOTE, UserAction.DELETE),
    )
    Constants.ENTITY_TYPE_GROUPS -> NotePermissions(
        create = FlowEntry(AppFeature.GROUPNOTE, UserAction.CREATE),
        update = FlowEntry(AppFeature.GROUPNOTE, UserAction.UPDATE),
        delete = FlowEntry(AppFeature.GROUPNOTE, UserAction.DELETE),
    )
    else -> NotePermissions(
        create = FlowEntry(AppFeature.CLIENTNOTE, UserAction.CREATE),
        update = FlowEntry(AppFeature.CLIENTNOTE, UserAction.UPDATE),
        delete = FlowEntry(AppFeature.CLIENTNOTE, UserAction.DELETE),
    )
}
