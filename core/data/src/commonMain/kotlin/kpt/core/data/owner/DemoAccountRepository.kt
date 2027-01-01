/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.owner

import kotlinx.coroutines.flow.StateFlow

/**
 * The demo "signed-in" account — the feature-facing port over `core/datastore`'s `DemoAccountStore`.
 *
 * Features never import infra modules directly (feature-layer boundary); the Profile tab drives
 * this repository, and the app's `CurrentOwner` (see `provideCurrentOwner`) resolves the same
 * selection to the `OwnerScope` every `OwnerScopedStore` partitions by — so [select] is the one
 * write that re-streams every `@StoreProvider(scope = Owner)` store.
 */
interface DemoAccountRepository {
    /** The selectable demo accounts (jsonplaceholder users). */
    val accountIds: IntRange

    /** The selected demo account id, re-emitted on every change. */
    val accountId: StateFlow<Int>

    /** Switch the demo account; owner-scoped stores re-stream for it. */
    fun select(id: Int)
}
