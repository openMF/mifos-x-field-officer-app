/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.collectionsheet

import io.github.mobilebytelabs.kmptoolkit.networkmonitor.NetworkInfo
import io.github.mobilebytelabs.kmptoolkit.networkmonitor.NetworkStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kpt.core.base.store.infra.impl.RoomSubmitOutbox
import kpt.core.base.store.submit.OfflineSubmitSyncer
import kpt.core.data.infra.FakeDraftDao
import kpt.core.data.testing.FakeCollectionSheetCommandRepository
import kpt.core.model.collectionsheet.CollectionRunDraft
import kpt.core.model.collectionsheet.CollectionRunResult
import kpt.core.model.collectionsheet.RunKind
import kpt.core.model.collectionsheet.RunRepayment
import kpt.core.model.note.NoteDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CollectionRunWiringTest {

    private val dao = FakeDraftDao()

    private val run = CollectionRunDraft(
        kind = RunKind.INDIVIDUAL,
        officeId = 1,
        date = "2026-12-10",
        place = "Individual clients",
        repayments = listOf(RunRepayment(loanId = 3, clientId = 5, amount = 1.0, due = 4550.0)),
        idempotencyKey = "k1",
    )

    @Test
    fun theCollectionOutboxSeesOnlyCollectionRuns() = runTest {
        RoomSubmitOutbox(dao, NoteDraft.serializer()).saveByUniqueKey(
            "note",
            "client:7:new",
            NoteDraft(resourceId = 7, text = "x", resourceType = "clients", idempotencyKey = "k"),
        )
        provideCollectionRunOutbox(dao).saveByUniqueKey(COLLECTION_RUN_FORM_KEY, run.uniqueKey, run)

        assertEquals(listOf(run), provideCollectionRunOutbox(dao).getAllPending().map { it.payload })
    }

    @Test
    fun aKeptRunIsSentWhenTheConnectionReturns() = runTest(UnconfinedTestDispatcher()) {
        val outbox = provideCollectionRunOutbox(dao)
        outbox.saveByUniqueKey(COLLECTION_RUN_FORM_KEY, run.uniqueKey, run)
        val status = MutableStateFlow<NetworkStatus>(NetworkStatus.Unavailable)
        val sent = mutableListOf<CollectionRunDraft>()
        OfflineSubmitSyncer<CollectionRunDraft, CollectionRunResult>(
            scope = backgroundScope,
            outbox = outbox,
            networkStatusFlow = status,
            submitBlock = {
                sent += it
                CollectionRunResult(posted = it.repayments.size)
            },
        ).start()
        assertTrue(sent.isEmpty(), "nothing is sent while offline")

        status.value = NetworkStatus.Available(NetworkInfo())

        assertEquals(listOf(run), sent)
        assertTrue(outbox.getAllPending().isEmpty(), "a sent run leaves the outbox")
    }

    @Test
    fun aKeptRunWithNothingLeftToSendStaysFailedWithTheReason() = runTest(UnconfinedTestDispatcher()) {
        // The late send drops a loan no longer owed; when that is every loan, nothing posts. In the background the
        // run then left Sync & drafts as if sent (device 2026-12-10). It stays, FAILED, with why.
        val outbox = provideCollectionRunOutbox(dao)
        val id = outbox.saveByUniqueKey(COLLECTION_RUN_FORM_KEY, run.uniqueKey, run)
        val commands = FakeCollectionSheetCommandRepository().apply {
            runOutcome = { CollectionRunResult(posted = 0, dropped = it.repayments) }
        }
        OfflineSubmitSyncer<CollectionRunDraft, CollectionRunResult>(
            scope = backgroundScope,
            outbox = outbox,
            networkStatusFlow = MutableStateFlow(NetworkStatus.Available(NetworkInfo())),
            submitBlock = { commands.sendKept(it) },
        ).start()
        testScheduler.advanceTimeBy(60_000)

        val row = requireNotNull(dao.getById(id))
        assertEquals("FAILED", row.status)
        assertTrue(row.errorMessage.orEmpty().contains("no longer owe"), row.errorMessage)
    }

    @Test
    fun aKeptRunThatPostsIsSentAsBefore() = runTest {
        val commands = FakeCollectionSheetCommandRepository()
        assertEquals(1, commands.sendKept(run).posted)
    }

    @Test
    fun theSyncerHasItsOwnQualifier() {
        // Koin keys an unqualified OfflineSubmitSyncer by its raw class: sharing one with the note syncer means
        // one of the two is never created. Each syncer after the first must be qualified, and uniquely.
        assertEquals("syncer.collection", COLLECTION_RUN_SYNCER_QUALIFIER)
        assertTrue(COLLECTION_RUN_SYNCER_QUALIFIER != kpt.core.data.draft.CREATE_SYNCER_QUALIFIER)
    }
}
