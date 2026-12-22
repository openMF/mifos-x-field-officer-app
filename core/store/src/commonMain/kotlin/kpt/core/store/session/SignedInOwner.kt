/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kpt.core.base.store.scope.CurrentOwner
import kpt.core.base.store.scope.OwnerScope
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.StoreReadResponseOrigin

/**
 * The records-scoping SoT for this app: names *whose records* the signed-in user sees.
 *
 * The owner id is the user's **office** (`officeId`). Fineract data-scopes a user's records by their
 * office hierarchy (a field officer on mifos-bank-1 sees office CENTRAL's 1,116 clients), so the
 * office — not the individual staff member — is the real scope boundary the server enforces. The
 * `/clients` list carries no `staffId` at all, so staff is NOT a roster axis; it is only a per-client
 * assignment used elsewhere (e.g. defaulting a new client's loan officer). Resolved straight from the
 * stored session — login returns `officeId`, so no extra fetch.
 *
 * [kpt.core.base.store.scope.OwnerScopedStore] uses this to partition the Store5 cache per office and
 * to fail closed; it does NOT row-filter the roster (the server already scoped it, and the logout
 * purge keeps a shared device clean). A staff "my book" filter, if ever wanted, is an opt-in on top.
 *
 * This is the fork's concrete binding of [CurrentOwner] (as `SessionSource` is the session port), and
 * is distinct from the PERMISSION SoT (what a user may *do*); this answers only *whose records*.
 *
 * ## Fail-closed (SECURITY-CRITICAL)
 * - not signed in (`userId <= 0`, incl. the empty user a sign-out re-emits) → **Error**: the list
 *   shows an error, never the previous user's rows (see [kpt.core.base.store.scope.OwnerScopedStore]);
 * - signed in with an office (`officeId > 0`) → `Data(OwnerScope(officeId))` → their office's records;
 * - signed in with no resolvable office → `Data(OwnerScope(null))` → the whole set the server already
 *   data-scopes to them. This is the one principal `OwnerScope(null)` is for.
 */
class SignedInOwner(
    private val session: SessionSource,
) : CurrentOwner {

    override fun scope(): Flow<StoreReadResponse<OwnerScope>> =
        session.observe()
            .map { user ->
                if (user.userId <= 0) {
                    StoreReadResponse.Error.Message(NOT_SIGNED_IN, ORIGIN)
                } else {
                    // officeId 0/absent → OwnerScope(null) = unscoped partition (server-scoped set as-is).
                    StoreReadResponse.Data(OwnerScope(user.officeId.takeIf { it > 0 }), ORIGIN)
                }
            }
            .catch { cause -> emit(StoreReadResponse.Error.Exception(cause, ORIGIN)) }

    private companion object {
        val ORIGIN = StoreReadResponseOrigin.SourceOfTruth
        const val NOT_SIGNED_IN = "No signed-in user to scope records to"
    }
}
