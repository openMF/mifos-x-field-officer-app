/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.datastore.account

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Which DEMO account the toolkit is "signed in" as — the template's stand-in for a session.
 *
 * The template has no login, yet `owner-scoped-store` needs a signed-in owner to partition by. The
 * Profile tab lets the user pick one of jsonplaceholder's demo users ([DEMO_ACCOUNT_IDS]); the
 * `CurrentOwner` bound in `core/data` resolves it to an `OwnerScope`, and every
 * `@StoreProvider(scope = Owner)` store (Cloud Todo's list) re-streams for the new owner. A fork
 * replaces this with its real session source; the stores do not change.
 *
 * Device-scoped and non-secret, like the other `Settings`-backed preferences.
 */
interface DemoAccountStore {
    /** The selected demo account id; [DEFAULT_DEMO_ACCOUNT_ID] until the user picks another. */
    val accountId: StateFlow<Int>

    /** Switch the demo account. Must be one of [DEMO_ACCOUNT_IDS]. */
    fun select(id: Int)
}

/** jsonplaceholder ships ten users; three are enough to show the partition moving. */
val DEMO_ACCOUNT_IDS: IntRange = 1..3

/** The account the toolkit starts as. */
const val DEFAULT_DEMO_ACCOUNT_ID: Int = 1

internal const val DEMO_ACCOUNT_KEY = "demo.account_id"

/** [Settings]-backed, like the other non-secret preferences. */
class SettingsDemoAccountStore(private val settings: Settings) : DemoAccountStore {

    private val state = MutableStateFlow(settings.getInt(DEMO_ACCOUNT_KEY, DEFAULT_DEMO_ACCOUNT_ID))

    override val accountId: StateFlow<Int> = state.asStateFlow()

    override fun select(id: Int) {
        require(id in DEMO_ACCOUNT_IDS) { "demo account $id is not one of $DEMO_ACCOUNT_IDS" }
        settings.putInt(DEMO_ACCOUNT_KEY, id)
        state.value = id
    }
}
