/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.directory

/** Stable tags for the shared A–Z directory list, so tests address it without string drift. */
object DirectoryTestTags {
    /** The A–Z sectioned list. */
    const val LIST = "directory:list"

    /** A sticky section-letter header. */
    const val SECTION_HEADER = "directory:section-header"

    /** The fast-scroll A–Z rail on the trailing edge. */
    const val RAIL = "directory:rail"

    /** The large letter bubble shown while the rail is dragged. */
    const val BUBBLE = "directory:bubble"

    /** One directory row. */
    const val ROW = "directory:row"

    /** The trailing Call button on a client row. */
    const val ROW_CALL = "directory:row-call"
}
