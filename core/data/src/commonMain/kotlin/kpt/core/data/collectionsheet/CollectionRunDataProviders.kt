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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kpt.core.base.data.annotation.DataProvider
import kpt.core.base.data.annotation.FromQualifier
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.database.infra.dao.DraftDao
import kpt.core.base.store.infra.impl.RoomSubmitOutbox
import kpt.core.base.store.submit.OfflineSubmitSyncer
import kpt.core.base.store.submit.SubmitOutbox
import kpt.core.data.note.gateOnAuth
import kpt.core.datastore.prefs.UserPreferencesRepository
import kpt.core.model.collectionsheet.CollectionRunDraft
import kpt.core.model.collectionsheet.CollectionRunResult

/**
 * Collection runs kept on the phone. Save sends a run to Fineract at once; only when the NETWORK fails is it written
 * here (FR-COL-06), listed in Sync & drafts as "collection · {place} · {date}", and sent by [provideCollectionRunSyncer]
 * when the phone is back online and signed in.
 */
@DataProvider(qualifier = COLLECTION_RUN_OUTBOX_QUALIFIER)
fun provideCollectionRunOutbox(dao: DraftDao): SubmitOutbox<CollectionRunDraft> = RoomSubmitOutbox(
    dao = dao,
    serializer = CollectionRunDraft.serializer(),
    ownsFormKey = { it == COLLECTION_RUN_FORM_KEY },
)

/**
 * Sends kept runs through [CollectionSheetCommandRepository.submitRun] — the same call a live Save makes, which reads
 * the server's sheet first and leaves out what was collected elsewhere since, so a late send never posts twice. A run
 * the server rejects is marked FAILED for the officer to look at; an offline one stays PENDING.
 *
 * QUALIFIED, like every syncer after the first: Koin keys `single<OfflineSubmitSyncer<A, B>>` by the raw class, so an
 * unqualified one replaces (or is replaced by) the note syncer and is simply never created — found on a device, a run
 * kept on the phone stayed Pending after the connection came back.
 */
@DataProvider(createdAtStart = true, qualifier = COLLECTION_RUN_SYNCER_QUALIFIER)
fun provideCollectionRunSyncer(
    scope: CoroutineScope,
    @FromQualifier(COLLECTION_RUN_OUTBOX_QUALIFIER) outbox: SubmitOutbox<CollectionRunDraft>,
    networkMonitor: NetworkMonitor,
    userPreferences: UserPreferencesRepository,
    commands: CollectionSheetCommandRepository,
): OfflineSubmitSyncer<CollectionRunDraft, CollectionRunResult> =
    OfflineSubmitSyncer<CollectionRunDraft, CollectionRunResult>(
        scope = scope,
        outbox = outbox,
        networkStatusFlow = combine(
            networkMonitor.networkStatus,
            userPreferences.userData,
        ) { status, user -> gateOnAuth(status, user.isAuthenticated) },
        submitBlock = { draft -> commands.sendKept(draft) },
    ).also { it.start() }

/** Qualifier of the collection-run outbox. */
const val COLLECTION_RUN_OUTBOX_QUALIFIER: String = "outbox.collection"

/** Form key of collection runs in the outbox (Sync & drafts shows it). */
const val COLLECTION_RUN_FORM_KEY: String = "collection"

/** Koin qualifier of the collection-run syncer (see [provideCollectionRunSyncer]). */
const val COLLECTION_RUN_SYNCER_QUALIFIER: String = "syncer.collection"

/**
 * [CollectionSheetCommandRepository.submitRun] for a run kept on the phone. When the server's sheet says nothing in it
 * is owed any more, nothing posts — and a live Save shows that on its Sent screen, but in the background the run would
 * leave Sync & drafts as if it had been sent (a kept run vanished unsent, device 2026-12-10). It stays, FAILED, with
 * the reason.
 */
internal suspend fun CollectionSheetCommandRepository.sendKept(draft: CollectionRunDraft): CollectionRunResult =
    submitRun(draft).also { result ->
        if (result.posted == 0 && result.dropped.isNotEmpty()) {
            throw CollectionRunException.NothingLeft(result.dropped.size)
        }
    }
