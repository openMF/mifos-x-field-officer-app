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
import kpt.core.model.access.PermissionCatalogue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class NotePermissionsTest {

    @Test
    fun eachOwnerUsesItsOwnPermissionSet() {
        assertEquals(AppFeature.LOANNOTE, notePermissions(Constants.ENTITY_TYPE_LOANS).create.feature)
        assertEquals(AppFeature.GROUPNOTE, notePermissions(Constants.ENTITY_TYPE_GROUPS).delete.feature)
        assertEquals(AppFeature.CLIENTNOTE, notePermissions(Constants.ENTITY_TYPE_CLIENTS).update.feature)
    }

    @Test
    fun everyNotePermissionIsOneTheServerDefines() {
        val owners = listOf(Constants.ENTITY_TYPE_LOANS, Constants.ENTITY_TYPE_GROUPS, Constants.ENTITY_TYPE_CLIENTS)
        owners.forEach { owner ->
            val p = notePermissions(owner)
            listOf(p.create, p.update, p.delete).forEach {
                assertNotNull(PermissionCatalogue.find(it.feature, it.action), "$owner $it")
            }
        }
    }
}
