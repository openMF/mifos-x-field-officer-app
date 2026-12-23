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

import kotlinx.coroutines.flow.Flow
import org.mobilenativefoundation.store.store5.StoreReadResponse

/**
 * The records-scoping SoT: who is signed in, as an [OwnerScope], re-emitted on every change.
 *
 * A PORT — the fork binds the implementation (as it binds its session source), resolving the stored
 * session into an [OwnerScope]. It is distinct from the PERMISSION SoT (what a user may *do* / *see*):
 * this answers only *whose records*. One [CurrentOwner] drives every owner-scoped store in the app,
 * so "whose records" is decided in exactly one place.
 *
 * ## Fail-closed contract (SECURITY-CRITICAL)
 * An implementation MUST emit:
 * - [StoreReadResponse.Data] `OwnerScope(id)` for a resolved, record-owning principal;
 * - [StoreReadResponse.Data] `OwnerScope(null)` ONLY for a principal genuinely entitled to the whole
 *   set (verified — an office/admin user), NEVER as a fallback for "could not resolve";
 * - [StoreReadResponse.Error] whenever the signed-in identity cannot be resolved (no session,
 *   unreadable user, failed fetch). [OwnerScopedStore] re-emits that error unchanged — the list
 *   shows an error and does NOT fall back to the unscoped set. This is the property that stops an
 *   unresolved user from being shown everyone's records.
 */
fun interface CurrentOwner {
    /** The signed-in owner, re-emitted on every change. See the fail-closed contract above. */
    fun scope(): Flow<StoreReadResponse<OwnerScope>>
}
