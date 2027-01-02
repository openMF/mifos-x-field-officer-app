/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.devtools

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The PRAGMA answers → [DatabaseHealth] mapping the raw-SQL maintenance pass relies on. */
class DatabaseHealthTest {

    @Test
    fun aSingleOkRowIsHealthy() {
        val health = DatabaseHealth.from(quickCheck = listOf("ok"), pageCount = 12, pageSize = 4096, userVersion = 10)

        assertTrue(health.integrityOk)
        assertEquals(12L * 4096, health.sizeBytes)
        assertEquals(10L, health.schemaVersion)
    }

    @Test
    fun anyProblemRowIsUnhealthy() {
        val corrupt = DatabaseHealth.from(
            quickCheck = listOf("*** in database main ***", "Page 3 is never used"),
            pageCount = 1,
            pageSize = 1,
            userVersion = 1,
        )
        val empty = DatabaseHealth.from(quickCheck = emptyList(), pageCount = 1, pageSize = 1, userVersion = 1)

        assertFalse(corrupt.integrityOk)
        assertFalse(empty.integrityOk)
    }
}
