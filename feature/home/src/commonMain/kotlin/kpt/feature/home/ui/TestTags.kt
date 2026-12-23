/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.ui

/**
 * Test-tag registry for the home / bottom-nav dashboard.
 *
 * Consumed by:
 *  - `HomeScreen` via `Modifier.testTag(...)`.
 *  - Maestro on-device flow `maestro/screen-state/tab-switch.yaml` — references
 *    the `home_dashboard_scroll` string constant directly.
 */
object TestTags {

    /** Tags for `HomeScreen` (the bottom-nav home dashboard). */
    object Home {
        /**
         * Root [Scaffold] surface of `HomeScreen` — always rendered regardless
         * of dashboard loading state. Stable target for Compose UI tests.
         */
        const val SCREEN: String = "home.screen"

        /** The loan-queue screen's list. */
        const val LOAN_QUEUE: String = "home_loan_queue"

        /** One loan-queue row, keyed by its loan id. */
        fun loanQueueRow(loanId: Long): String = "home_loan_queue_row_$loanId"

        /** The pending-activation list. */
        const val PENDING_CLIENTS: String = "home_pending_clients"

        /** One pending client, keyed by its id. */
        fun pendingClientRow(clientId: Long): String = "home_pending_client_row_$clientId"

        /** A pending client's Activate button. */
        fun pendingClientActivate(clientId: Long): String = "home_pending_client_activate_$clientId"

        /** Search — its own destination behind the top bar's magnifier (SearchNavigation). */
        const val SEARCH: String = "home.search"

        /** The search query field. */
        const val SEARCH_FIELD: String = "home.search.field"

        /** The row of record-type filter chips. */
        const val SEARCH_FILTERS: String = "home.search.filters"

        /** The exact-match switch. */
        const val SEARCH_EXACT_MATCH: String = "home.search.exact_match"

        /** The search results list. */
        const val SEARCH_RESULTS: String = "home.search.results"

        /**
         * One result row, keyed by its entity id — so a test can assert that a CLIENT row is
         * clickable while a SAVING row, whose destination is not ported, is not.
         */
        fun searchResult(entityId: Int): String = "home.search.result.$entityId"
    }
}
