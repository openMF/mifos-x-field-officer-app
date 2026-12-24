/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.standinginstruction.ui

/** Append-only tags for Standing Instructions Compose UI tests and Maestro flows. */
object TestTags {

    /** Tags for the standing instruction list screen. */
    object StandingInstructionList {
        /** Screen root. */
        const val SCREEN: String = "standing_instruction_list_screen"

        /** Toolbar refresh button. */
        const val REFRESH: String = "standing_instruction_list_refresh"

        /** Refreshable screen content. */
        const val CONTENT: String = "standing_instruction_list_content"

        /** Empty state for a client or account with no instructions. */
        const val EMPTY: String = "standing_instruction_list_empty"

        /** Scrollable table of instructions. */
        const val LIST: String = "standing_instruction_list"

        /** Sticky column headings. */
        const val HEADER: String = "standing_instruction_list_header"

        /** Confirmation for deleting the selected instruction. */
        const val DELETE_DIALOG: String = "standing_instruction_list_delete_dialog"

        /** Error after an edit or deletion. */
        const val WRITE_ERROR: String = "standing_instruction_list_write_error"

        /** One row keyed by the standing instruction ID. */
        fun row(id: Long): String = "standing_instruction_list_row_$id"
    }
}
