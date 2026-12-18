/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.paging

import kotlinx.coroutines.test.runTest
import kpt.core.model.objects.clients.Page
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [fetchAllPages] is the fix for the single-page cap that hid ~90% of a large office. These prove it
 * assembles the WHOLE roster across page boundaries and can never spin on a stale total.
 */
class FineractPagingTest {

    @Test
    fun walksEveryPageUntilTheFullRosterIsAssembled() = runTest {
        // 250 rows, chunk 100 → three requests (100 + 100 + 50).
        val roster = (1..250).toList()
        val calls = mutableListOf<Pair<Int, Int>>()

        val result = fetchAllPages(chunk = 100) { offset, limit ->
            calls += offset to limit
            Page(totalFilteredRecords = roster.size, pageItems = roster.drop(offset).take(limit))
        }

        assertEquals(roster, result)
        assertEquals(listOf(0 to 100, 100 to 100, 200 to 100), calls)
    }

    @Test
    fun oneRequestWhenTheWholeRosterFitsInTheFirstChunk() = runTest {
        var calls = 0
        val result = fetchAllPages(chunk = 100) { offset, limit ->
            calls++
            Page(totalFilteredRecords = 40, pageItems = (1..40).toList().drop(offset).take(limit))
        }

        assertEquals((1..40).toList(), result)
        assertEquals(1, calls)
    }

    @Test
    fun stopsOnAnEmptyPageWhenTheServerOverstatesTheTotal() = runTest {
        // Claims 500 but runs dry after 30 — the loop must break, not spin forever.
        var calls = 0
        val result = fetchAllPages(chunk = 100) { offset, _ ->
            calls++
            val items = if (offset == 0) (1..30).toList() else emptyList()
            Page(totalFilteredRecords = 500, pageItems = items)
        }

        assertEquals((1..30).toList(), result)
        assertEquals(2, calls) // the first page, then the empty page that breaks the loop
    }
}
