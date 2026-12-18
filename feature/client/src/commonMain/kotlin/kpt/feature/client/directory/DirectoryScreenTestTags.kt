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

/** Stable tags for the Clients directory screen, so tests address it without string drift. */
object DirectoryScreenTestTags {
    /** The directory screen root. */
    const val SCREEN = "directory:screen"

    /** The Create-client FAB (Clients tab only). */
    const val CREATE = "directory:create"

    /** An empty-state message. */
    const val EMPTY = "directory:empty"

    /** The search launcher bar. */
    const val SEARCH = "directory:search"

    /** The filter (tune) icon. */
    const val FILTER = "directory:filter"

    /** The red "filter applied" dot on the filter icon. */
    const val FILTER_DOT = "directory:filter:dot"

    /** The toolbar account avatar (opens the same account menu as Home). */
    const val AVATAR = "directory:avatar"

    /** The loading skeleton. */
    const val SKELETON = "directory:skeleton"

    /** The tag for a scope tab, suffixed with the tab name. */
    fun tabTag(tab: DirectoryTab): String = "directory:tab:${tab.name.lowercase()}"
}
