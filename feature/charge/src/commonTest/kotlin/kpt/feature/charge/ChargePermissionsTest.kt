/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.charge

import kpt.core.model.access.AppFeature
import kpt.core.model.access.PermissionCatalogue
import kpt.core.model.objects.charge.ChargeResource
import kpt.feature.charge.ui.permissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ChargePermissionsTest {

    @Test
    fun eachOwnerUsesItsOwnPermissionSet() {
        assertEquals(AppFeature.LOANCHARGE, ChargeResource.LOAN.permissions().create.feature)
        assertEquals(AppFeature.SAVINGSACCOUNTCHARGE, ChargeResource.SAVINGS.permissions().delete.feature)
        assertEquals(AppFeature.CLIENTCHARGE, ChargeResource.CLIENT.permissions().create.feature)
    }

    @Test
    fun aClientChargeIsNeverEditableBecauseFineractHasNoEndpoint() {
        assertNull(ChargeResource.CLIENT.permissions().update)
    }

    @Test
    fun everyChargePermissionIsOneTheServerDefines() {
        ChargeResource.entries.forEach { owner ->
            val p = owner.permissions()
            listOfNotNull(p.create, p.update, p.delete).forEach {
                assertNotNull(PermissionCatalogue.find(it.feature, it.action), "$owner $it")
            }
        }
    }
}
