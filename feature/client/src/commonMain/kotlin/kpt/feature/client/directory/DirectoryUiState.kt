/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.client.directory

import kotlinx.coroutines.flow.MutableStateFlow
import kpt.core.ui.portfolio.StatusFilter

/**
 * App-session-lived holder for the Clients directory's view state — the status filter, the active scope
 * tab, and the roster scroll position.
 *
 * It is a Koin **single**, deliberately, so the state outlives the Clients tab's navigation entry: tab
 * roots in the bottom bar are torn down and rebuilt as the officer moves between Home and Clients, which
 * would otherwise reset a ViewModel-held filter and scroll on every return. Holding it here keeps the
 * directory exactly where it was left — the behaviour a roster screen needs. [DirectoryViewModel] is the
 * only reader/writer; [reset] clears it (e.g. on sign-out).
 */
class DirectoryUiState {
    /** The status filter (All / Active / Pending / Closed) the tune sheet last chose. */
    val statusFilter = MutableStateFlow(StatusFilter.All)

    /** The active scope-tab index (into the visible tabs). */
    val selectedTab = MutableStateFlow(0)

    /** The roster's first-visible item index, restored on return. */
    var scrollIndex: Int = 0

    /** The roster's first-visible item pixel offset, restored on return. */
    var scrollOffset: Int = 0

    /** Clear the view state back to defaults. */
    fun reset() {
        statusFilter.value = StatusFilter.All
        selectedTab.value = 0
        scrollIndex = 0
        scrollOffset = 0
    }
}
