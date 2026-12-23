/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.collectionsheet

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class CollectionRunDraftTest {

    private val run = CollectionRunDraft(
        kind = RunKind.INDIVIDUAL,
        officeId = 1,
        date = "2026-12-10",
        place = "Individual clients",
        repayments = listOf(
            RunRepayment(loanId = 3, clientId = 5, amount = 22650.0, due = 22650.0),
            RunRepayment(loanId = 4, clientId = 5, amount = 3000.0, due = 23634.8),
            RunRepayment(loanId = 9, clientId = 7, amount = 500.0, due = 500.0),
        ),
        idempotencyKey = "k1",
    )

    @Test
    fun aLateSendLeavesOutWhatTheServerNoLongerOwes() {
        // Since the run was kept on the phone: loan 3 was paid elsewhere down to 100, loan 9 is fully paid (gone from
        // the sheet). Only loan 4 is still owed at least what was collected.
        val (send, dropped) = run.stillDue(mapOf(3 to 100.0, 4 to 23634.8))
        assertEquals(listOf(4), send.map { it.loanId })
        assertEquals(listOf(3, 9), dropped.map { it.loanId })
    }

    @Test
    fun withNoSheetToCompareNothingIsDropped() {
        val (send, dropped) = run.stillDue(null)
        assertEquals(3, send.size)
        assertEquals(0, dropped.size)
    }

    @Test
    fun aRunIsDatedTheWayFineractsSheetsReadIt() {
        assertEquals("10 December 2026", run.transactionDate)
        assertEquals("05 March 2026", run.copy(date = "2026-03-05").transactionDate)
    }

    @Test
    fun aKeptRunSurvivesTheOutboxUnchanged() {
        val json = Json { ignoreUnknownKeys = true }
        val stored = json.encodeToString(CollectionRunDraft.serializer(), run)
        assertEquals(run, json.decodeFromString<CollectionRunDraft>(stored))
        assertEquals("Individual clients · 2026-12-10 · k1", run.uniqueKey)
    }
}
