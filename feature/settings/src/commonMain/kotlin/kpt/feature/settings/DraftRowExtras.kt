/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.settings

/**
 * What an app adds to one draft row: a readable [title] / [subtitle] in place of the raw form key,
 * and [onOpen] — reopen the form the draft came from, so it can be resumed. Supplied by the
 * navigation registry (`rememberCreateDraftExtras`); null fields keep the raw form-key defaults.
 */
data class DraftRowExtras(
    /** Title shown in place of the form key. */
    val title: String? = null,
    /** Subtitle shown under the title. */
    val subtitle: String? = null,
    /** Reopens the form the draft came from. */
    val onOpen: (() -> Unit)? = null,
)
