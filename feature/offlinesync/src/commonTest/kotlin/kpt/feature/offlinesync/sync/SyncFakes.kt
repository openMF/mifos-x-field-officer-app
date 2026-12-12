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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kpt.core.base.store.infra.DraftInventory
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.mutation.conflict.ConflictEntry
import kpt.core.base.store.mutation.conflict.ConflictInbox
import kpt.core.base.store.mutation.conflict.ConflictResolution
import kpt.core.base.store.submit.SubmitOutboxStatus

/** The outbox, recording what the D6 surfaces ask of it. */
internal class FakeDraftInventory(initial: List<DraftRecord> = emptyList()) : DraftInventory {
    val rows = MutableStateFlow(initial)
    val retried = mutableListOf<Long>()
    val discarded = mutableListOf<Long>()
    var pruned = 0
        private set

    override fun observeAll(): Flow<List<DraftRecord>> = rows
    override suspend fun discard(id: Long) {
        discarded += id
    }
    override suspend fun retry(id: Long) {
        retried += id
    }
    override suspend fun pruneExpired() {
        pruned++
    }
}

/** The conflict inbox, recording resolutions. */
internal class FakeConflictInbox(initial: List<ConflictEntry> = emptyList()) : ConflictInbox {
    val pending = MutableStateFlow(initial)
    val resolved = mutableListOf<Pair<String, ConflictResolution>>()

    override suspend fun record(
        entity: String,
        key: String,
        localPayloadJson: String,
        serverPayloadJson: String,
        formRoute: String?,
    ): String = error("not used by the D6 surfaces")

    override fun observePending(): Flow<List<ConflictEntry>> = pending
    override suspend fun resolve(conflictId: String, resolution: ConflictResolution) {
        resolved += conflictId to resolution
        pending.value = pending.value.filterNot { it.id == conflictId }
    }
}

/** An outbox row. */
internal fun change(
    id: Long,
    status: SubmitOutboxStatus,
    updatedAtMs: Long = 1_000L * id,
    formKey: String = "create_client",
    error: String? = if (status == SubmitOutboxStatus.FAILED) "Loan is closed" else null,
) = DraftRecord(
    id = id,
    formKey = formKey,
    uniqueKey = null,
    status = status,
    createdAtMs = updatedAtMs,
    updatedAtMs = updatedAtMs,
    errorMessage = error,
)

/** A pending conflict. */
internal fun conflict(
    id: String,
    local: String = """{"mobileNo":"98765 43210","name":"Rekha Yadav"}""",
    server: String = """{"mobileNo":"91234 56780","name":"Rekha Yadav"}""",
    formRoute: String? = null,
    recordedAtMs: Long = 0,
) = ConflictEntry(
    id = id,
    entity = "clients",
    key = "42",
    localPayloadJson = local,
    serverPayloadJson = server,
    formRoute = formRoute,
    recordedAtMs = recordedAtMs,
)
