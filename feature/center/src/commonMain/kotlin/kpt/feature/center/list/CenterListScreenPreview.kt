/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.center.list

import androidx.compose.runtime.Composable
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.center.Center
import kpt.core.model.client.ClientStatus
import kpt.core.model.loan.LoanTimeline
import org.jetbrains.compose.ui.tooling.preview.Preview

/*
 * @Preview siblings for the device-free CMP render tier: `CommonComposablePreviewScanner`
 * discovers these from commonMain and renders them off `desktopTest`. The Koin-bound
 * `CenterListScreen` is not previewed; its stateless `CenterListContent` is.
 *
 * Names, officers and account numbers are PREVIEW FIXTURE DATA (server content, not app copy), hence
 * `// i18n:skip`.
 */

// i18n:skip — preview fixtures
private fun status(state: String) = ClientStatus(code = "groupingStatusType.$state", value = state)

// i18n:skip — preview fixtures
internal val previewCenters = listOf(
    Center(
        id = 1,
        accountNo = "000000001",
        name = "Ward 4 Centre",
        officeName = "Head Office",
        staffName = "Zepeda, Irving",
        status = status("active"),
        activationDate = listOf(2024, 2, 5),
        externalId = "CEN-001",
        sync = true,
    ),
    Center(
        id = 2,
        accountNo = "000000002",
        name = "Riverside Centre",
        officeName = "Branch A",
        staffName = "Ruiz, Ana",
        status = status("active"),
        activationDate = listOf(2024, 9, 10),
    ),
    Center(
        id = 3,
        accountNo = "000000003",
        name = "Market Road Centre",
        officeName = "Branch A",
        status = status("pending"),
        timeline = LoanTimeline(submittedOnDate = listOf(2025, 3, 10)),
    ),
)

private fun content(ui: CenterListState = CenterListState()) = ScreenState.Content(previewCenters.viewFor(ui))

@Preview
@Composable
internal fun CenterListContentPreview() {
    KptTheme {
        CenterListContent(ui = CenterListState(), rows = content(), onAction = {}, canCreate = true)
    }
}

@Preview
@Composable
internal fun CenterListContentFilteredPreview() {
    // Filter panel open with one office selected — the state the chips themselves render.
    val ui = CenterListState(selectedOffices = setOf("Branch A"), filtersVisible = true)
    KptTheme {
        CenterListContent(ui = ui, rows = content(ui), onAction = {})
    }
}

/** Rows loaded but the search matches none — the Clear filters state, not the empty roster. */
@Preview
@Composable
internal fun CenterListFilteredEmptyPreview() {
    val ui = CenterListState(query = "Tlalpan")
    KptTheme {
        CenterListContent(ui = ui, rows = content(ui), onAction = {})
    }
}

@Preview
@Composable
internal fun CenterListContentEmptyPreview() {
    KptTheme {
        CenterListContent(ui = CenterListState(), rows = ScreenState.Empty, onAction = {}, canCreate = true)
    }
}

/** The saved copy under the offline banner: no Create, no long-press. */
@Preview
@Composable
internal fun CenterListOfflinePreview() {
    KptTheme {
        CenterListContent(ui = CenterListState(), rows = content(), onAction = {}, isOnline = false)
    }
}
