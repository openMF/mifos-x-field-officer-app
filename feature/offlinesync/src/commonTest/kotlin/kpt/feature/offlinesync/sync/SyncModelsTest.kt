/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.sync

import kpt.core.base.store.submit.SubmitOutboxStatus.FAILED
import kpt.core.base.store.submit.SubmitOutboxStatus.PENDING
import kpt.core.base.store.submit.SubmitOutboxStatus.RETRYING
import kpt.core.base.store.submit.SubmitOutboxStatus.SUBMITTED
import kpt.core.model.offline.OfflineRecord
import kpt.core.model.offline.RecordKind
import kpt.core.model.offline.RefreshSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** D6 business rules that need no screen: headline priority, row order, offline summary, form names. */
class SyncModelsTest {

    @Test
    fun headlineFollowsThePriorityFailedOfflineSendingWaitingSent() {
        // failed, online, sending, waiting — a running download is NOT a headline state (design: the
        // status stays "Everything is sent"; the download shows only in the offline-data card).
        assertEquals(SyncHeadline.FAILED, syncHeadline(1, false, 1, 2))
        assertEquals(SyncHeadline.OFFLINE, syncHeadline(0, false, 1, 2))
        assertEquals(SyncHeadline.SENDING, syncHeadline(0, true, 1, 2))
        assertEquals(SyncHeadline.WAITING, syncHeadline(0, true, 0, 2))
        assertEquals(SyncHeadline.ALL_SENT, syncHeadline(0, true, 0, 0))
    }

    @Test
    fun rowsListFailedThenSendingThenWaitingNewestFirstAndNeverSent() {
        val rows = listOf(
            change(1, PENDING, updatedAtMs = 10),
            change(2, FAILED, updatedAtMs = 5),
            change(3, RETRYING, updatedAtMs = 7),
            change(4, PENDING, updatedAtMs = 20),
            change(5, SUBMITTED, updatedAtMs = 30),
            change(6, FAILED, updatedAtMs = 9),
        )

        assertEquals(listOf(6L, 2L, 3L, 4L, 1L), rows.inSyncOrder().map { it.id })
    }

    @Test
    fun offlineSummaryCountsChosenRecordsAndMarksAStaleDownload() {
        val hour = 3_600_000L
        val records = listOf(
            OfflineRecord(kind = RecordKind.CENTRE, id = 1, name = "Rampur", chosen = true, refreshedAtMs = 2 * hour),
            OfflineRecord(kind = RecordKind.GROUP, id = 2, name = "Mahila", chosen = true, refreshedAtMs = hour),
            OfflineRecord(kind = RecordKind.CLIENT, id = 3, name = "Asha", chosen = false, refreshedAtMs = 3 * hour),
        )
        val fresh = offlineSummary(records, RefreshSettings(), nowMs = 3 * hour)
        val stale = offlineSummary(records, RefreshSettings(), nowMs = 2 * hour + RefreshSettings().maxAgeMs + 1)

        assertEquals(OfflineSummary(centres = 1, groups = 1, clients = 0, lastDownloadMs = 2 * hour), fresh)
        assertFalse(fresh.stale)
        assertTrue(stale.stale)
        assertFalse(offlineSummary(emptyList(), RefreshSettings(), 0).hasChosen)
    }

    @Test
    fun formNameIsReadableWhenAChangeHasNoTitle() {
        assertEquals("Create client", change(1, PENDING, formKey = "create_client").formName())
        assertEquals("Repayment", change(1, PENDING, formKey = "kpt.forms/repayment").formName())
    }
}
