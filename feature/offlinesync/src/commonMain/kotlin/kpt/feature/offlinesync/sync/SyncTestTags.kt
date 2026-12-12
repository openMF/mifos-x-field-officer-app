/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.sync

/** The test tags of the D6 surfaces (screens/syncAndDrafts/ui.yaml testTag). */
internal object SyncTestTags {
    const val SHEET = "sync_sheet"
    const val STATUS = "sync_sheet_status"
    const val SYNC_NOW = "sync_sheet_sync_now"
    const val ROWS = "sync_sheet_rows"
    const val CONFLICTS = "sync_sheet_conflicts"
    const val SEE_ALL = "sync_sheet_see_all"
    const val OFFLINE_DATA = "sync_sheet_offline_data"
    const val DOWNLOAD_NOW = "sync_sheet_download_now"
    const val CHOOSE = "sync_sheet_choose"
    const val LOW_STORAGE = "sync_sheet_low_storage"
    const val CHANGE_ROW = "sync_change_row"
    const val RETRY = "sync_row_retry"
    const val DRAFTS = "sync_and_drafts_screen"
    const val DRAFTS_LOADING = "sync_and_drafts_loading"
    const val PRUNE = "sync_and_drafts_prune"
    const val CONFLICT = "conflict_screen"
    const val CONFLICT_DIFF = "conflict_diff"
    const val KEEP_MINE = "conflict_keep_mine"
    const val USE_SERVER = "conflict_use_server"
}
