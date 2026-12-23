/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.center.list

/** Stable tags for UI tests and Maestro flows. Renaming one breaks both — treat as a contract. */
internal object CenterListTestTags {
    const val SCREEN = "center:list"
    const val CREATE = "center:list:create"
    const val SEARCH = "center:list:search"
    const val FILTER_TOGGLE = "center:list:filter-toggle"
    const val FILTERS = "center:list:filters"
    const val ROW = "center:list:row"
    const val FILTERS_CLEAR = "center:list:filters-clear"
    const val RESULT_COUNT = "center:list:result-count"
    const val GRID = "center:list:grid"
    const val REFRESH = "center:list:refresh"
    const val SKELETON = "center:list:skeleton"
    const val EMPTY = "center:list:empty"
    const val FILTERED_EMPTY = "center:list:filtered-empty"
    const val OFFLINE = "center:list:offline"
}
