/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.store.scope

/**
 * WHOSE records a scoped store should read — the key of an owner-partitioned `Store<OwnerScope, T>`.
 *
 * [ownerId] `null` means UNSCOPED: a principal entitled to the whole set (an office-level or admin
 * user). A non-null id scopes the read to that one owner.
 *
 * The id is deliberately OPAQUE here. `core-base` does not know what a "staff" or an "office" is —
 * the FORK decides which real identity (a Fineract staffId, an officeId, …) an [ownerId] stands for
 * when it builds the inner store and its [CurrentOwner]. That is what keeps this primitive reusable
 * across record types and across forks.
 *
 * Because it is the Store5 KEY of the inner store, Store5 partitions BOTH the in-memory cache and
 * the source-of-truth read per owner: a different signed-in user reads a different cache entry and
 * can never observe the previous user's rows.
 */
data class OwnerScope(
    /** The owner id (here a Fineract `officeId`); `null` means UNSCOPED — the whole set (an office/admin principal). */
    val ownerId: Long?,
)
