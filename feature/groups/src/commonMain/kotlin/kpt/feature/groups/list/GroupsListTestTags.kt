/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.groups.list

/** Stable tags for UI tests and Maestro flows. Renaming one breaks both — treat as a contract. */
internal object GroupsListTestTags {
    const val SCREEN = "groups:list"
    const val SEARCH = "groups:list:search"
    const val FILTER_TOGGLE = "groups:list:filter-toggle"
    const val FILTERS = "groups:list:filters"
    const val ROW = "groups:list:row"
    const val CREATE = "GroupsListCreate"

    /** The search + filter-toggle row. */
    const val TOOLBAR = "groups:list:toolbar"

    /** The "clear filters" button in the filter panel. */
    const val CLEAR_FILTERS = "groups:list:clear-filters"

    /** The "8 groups" / "3 of 8 groups" line. */
    const val COUNT = "groups:list:result-count"

    /** The grid of group cards. */
    const val GRID = "groups:list:grid"

    /** The pull-to-refresh container. */
    const val REFRESH = "groups:list:refresh"

    /** The loading skeletons. */
    const val SKELETON = "groups:list:skeleton"

    /** The no-groups-at-all state. */
    const val EMPTY = "groups:list:empty"

    /** The filters-match-nothing state. */
    const val FILTERED_EMPTY = "groups:list:filtered-empty"
}
