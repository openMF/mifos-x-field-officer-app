/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.objects.noncoreobjects

/**
 * How the officer last left the documents list — remembered on this device for every record
 * (MIFOSAC-785: "view and sort are remembered").
 *
 * @property sort the order the list is shown in.
 * @property grid true for the card grid, false for the compact list.
 */
data class DocumentListPreferences(
    val sort: DocumentSort = DocumentSort.NUMBER,
    val grid: Boolean = true,
)

/** Sort orders for the documents list. */
enum class DocumentSort {
    /** By the `-NN-` number in the file name; documents without one go last. The default. */
    NUMBER,

    /** Alphabetically by the shown title. */
    NAME,

    /** Newest upload first (Fineract ids grow with each upload). */
    UPLOADED,

    /** By category, in the profile's category order. */
    CATEGORY,
}
