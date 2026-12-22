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
 * The composite Store5 key of an owner-partitioned KEYED store — the signed-in [owner] paired with the
 * caller's own key [key]. It is to [OwnerKeyedStore] what [OwnerScope] is to [OwnerScopedStore]: the
 * key the inner store is actually partitioned by.
 *
 * Where [OwnerScopedStore] serves a WHOLE owner-owned set (`Store<Unit, List<T>>`), [OwnerKeyedStore]
 * serves a per-id owner-owned record (`Store<Int, Loan>`, `Store<SavingsAccountKey, …>`): the caller
 * still passes the natural [key] (a loan id, an account key), and the decorator folds in [owner] so
 * Store5 partitions BOTH the in-memory cache and the source-of-truth read per signed-in owner. A
 * sign-out → sign-in on a shared device therefore never observes the previous owner's cached record.
 *
 * The [key] is opaque here; `core-base` does not know what a loan or an account is, exactly as
 * [OwnerScope]'s id is opaque — the fork decides both the owner identity and the natural key type.
 */
data class OwnerKey<out K>(
    /** Whose records this read is scoped to (see [OwnerScope]). */
    val owner: OwnerScope,
    /** The caller's own key — the loan id, the account key, … — unchanged by the scoping. */
    val key: K,
)
