/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.search

import kpt.core.model.client.Client
import kpt.core.model.group.Group
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The owner-scope filter the global-search device leg applies before matching: records are narrowed to the
 * signed-in owner's office, an unscoped principal sees the whole set, and a record with no office is never a
 * match for a scoped owner.
 */
class OwnerScopeFilterTest {

    private val central1 = Client(id = 1, displayName = "A", officeId = 10)
    private val central2 = Client(id = 2, displayName = "B", officeId = 10)
    private val branch = Client(id = 3, displayName = "C", officeId = 20)
    private val clients = listOf(central1, central2, branch)

    @Test
    fun aScopedOwnerKeepsOnlyItsOwnOfficesRecords() {
        val scoped = clients.scopedTo(ownerId = 10L) { it.officeId.toLong() }
        assertEquals(listOf(1, 2), scoped.map { it.id })
    }

    @Test
    fun anUnscopedPrincipalSeesEveryOffice() {
        val all = clients.scopedTo(ownerId = null) { it.officeId.toLong() }
        assertEquals(listOf(1, 2, 3), all.map { it.id })
    }

    @Test
    fun aRecordWithNoOfficeIsNeverAMatchForAScopedOwner() {
        val groups = listOf(
            Group(id = 1, name = "has-office", officeId = 10),
            Group(id = 2, name = "no-office", officeId = null),
        )
        val scoped = groups.scopedTo(ownerId = 10L) { it.officeId?.toLong() }
        assertEquals(listOf(1), scoped.mapNotNull { it.id })
    }
}
