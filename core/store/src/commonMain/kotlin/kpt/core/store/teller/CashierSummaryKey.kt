/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.teller

/** Addresses one cashier summary/transactions read. */
data class CashierSummaryKey(
    /** The teller's server id. */
    val tellerId: Long,
    /** The cashier's server id. */
    val cashierId: Long,
    /** Optional ISO currency code filter. */
    val currencyCode: String? = null,
) {
    /** Stable cache key suffix. */
    fun toCacheSegment(): String = "$tellerId:$cashierId:${currencyCode.orEmpty()}"
}
