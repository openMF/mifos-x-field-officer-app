/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.search

import kpt.core.model.search.SearchType

/** Search's test tags (search ui.yaml#components testTag). */
object SearchTags {
    /** The whole screen. */
    const val SCREEN = "search_screen"

    /** search_field. */
    const val FIELD = "search_field"

    /** The field's back arrow. */
    const val BACK = "search_back"

    /** The field's clear (×). */
    const val CLEAR = "search_clear"

    /** type_chips. */
    const val CHIPS = "search_type_chips"

    /** recent_searches. */
    const val RECENT_SEARCHES = "search_recent_searches"

    /** Recent searches' Clear all. */
    const val CLEAR_ALL = "search_clear_all"

    /** recently_opened. */
    const val RECENTLY_OPENED = "search_recently_opened"

    /** no_recents_hint. */
    const val NO_RECENTS = "search_no_recents"

    /** results_shimmer. */
    const val LOADING = "search_loading"

    /** result_groups / result_list. */
    const val RESULTS = "search_results"

    /** no_results_block. */
    const val NO_RESULTS = "search_no_results"

    /** No results' Search all types. */
    const val SEARCH_ALL_TYPES = "search_all_types"

    /** offline_line. */
    const val OFFLINE = "search_offline"

    /** server_error_line. */
    const val SERVER_ERROR = "search_server_error"

    /** The server error line's Retry. */
    const val RETRY = "search_retry"

    /** A type chip; null is All. */
    fun chip(type: SearchType?) = "search_chip_${type?.name?.lowercase() ?: "all"}"

    /** A recent search's row. */
    fun recent(query: String) = "search_recent_$query"

    /** A recent search's ×. */
    fun removeRecent(query: String) = "search_remove_recent_$query"

    /** A result row. */
    fun result(type: SearchType, id: Long) = "search_result_${type.name.lowercase()}_$id"

    /** A group's header. */
    fun group(type: SearchType) = "search_group_${type.name.lowercase()}"

    /** A group's See all. */
    fun seeAll(type: SearchType) = "search_see_all_${type.name.lowercase()}"
}
