/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

/** The D4 Home's test tags — the `testTag` values in home ui.yaml#components; change one there, change it here. */
object HomeTags {
    /** The scrolling body. */
    const val SCROLL = "home_dashboard_scroll"

    /** The search bar at the top of Home. */
    const val SEARCH_BAR = "home_search_bar"

    /** The search bar's sync icon. */
    const val SYNC_ICON = "home_sync_icon"

    /** The search bar's avatar. */
    const val AVATAR = "home_avatar"

    /** The greeting and day line. */
    const val GREETING = "home_greeting"

    /** The Home-shaped shimmer on first open. */
    const val LOADING = "home_loading"

    /** The first sign-in download's progress row. */
    const val FIRST_SYNC = "home_first_sync"

    /** The sync-failed alert. */
    const val SYNC_FAILED = "home_sync_failed"

    /** The sync-failed alert's Retry. */
    const val RETRY_SYNC = "home_retry_sync"

    /** The Next stop card. */
    const val NEXT_STOP = "home_next_stop"

    /** Next stop's Start collection. */
    const val START_COLLECTION = "home_start_collection"

    /** Next stop's Directions (the centre's saved place). */
    const val DIRECTIONS = "home_directions"

    /** Next stop's route thumbnail; opens Directions too. */
    const val MAP_THUMBNAIL = "home_map_thumbnail"

    /** The no-meetings line in place of Next stop. */
    const val NO_MEETINGS = "home_no_meetings"

    /** Your actions. */
    const val YOUR_ACTIONS = "home_your_actions"

    /** Your actions' More. */
    const val ACTIONS_MORE = "home_actions_more"

    /** The All actions sheet. */
    const val ALL_ACTIONS = "home_all_actions"

    /** Needs attention. */
    const val NEEDS_ATTENTION = "home_needs_attention"

    /** The All caught up line. */
    const val ALL_CAUGHT_UP = "home_all_caught_up"

    /** Waiting for approval. */
    const val WAITING_FOR_APPROVAL = "home_waiting_for_approval"

    /** Recent clients. */
    const val RECENT_CLIENTS = "home_recent_clients"

    /** Your reports (the supervisor's Reports too). */
    const val YOUR_REPORTS = "home_your_reports"

    /** The extended Create FAB (compact). */
    const val CREATE = "home_create"

    /** The supervisor's Needs your approval. */
    const val NEEDS_YOUR_ACTION = "home_needs_your_action"

    /** One approval's Approve. */
    const val APPROVE = "home_approve"

    /** Supervisor actions. */
    const val SUPERVISOR_ACTIONS = "home_supervisor_actions"

    /** Branch today. */
    const val BRANCH_TODAY = "home_branch_today"

    /** Your portfolio / Branch portfolio. */
    const val PORTFOLIO = "home_portfolio"

    /** The portfolio card's surface — opens the report when the user may run it. */
    const val PORTFOLIO_CARD = "home_portfolio_card"

    /** One currency's block in the portfolio card. */
    const val PORTFOLIO_BOOK = "home_portfolio_book"

    /** The read-only viewer's Find a client. */
    const val FIND_A_CLIENT = "home_find_a_client"

    /** The avatar menu. */
    const val AVATAR_MENU = "home_avatar_menu"

    /** The combined error with Retry. */
    const val SCREEN_ERROR = "home_screen_error"

    /** One action button, by its enum name: `home_action_COLLECT`. */
    fun action(name: String) = "home_action_$name"
}
