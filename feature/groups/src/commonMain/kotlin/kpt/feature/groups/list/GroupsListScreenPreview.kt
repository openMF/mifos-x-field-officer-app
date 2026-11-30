/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.groups.list

import androidx.compose.runtime.Composable
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.client.ClientStatus
import kpt.core.model.group.Group
import org.jetbrains.compose.ui.tooling.preview.Preview

/*
 * @Preview siblings for the device-free CMP render tier: `CommonComposablePreviewScanner`
 * discovers these from commonMain and renders them off `desktopTest`. The Koin-bound screens are
 * not previewed; their stateless `*Content` halves are. Fixture names are server content, not app
 * copy — `// i18n:skip`.
 */

// i18n:skip — preview fixtures
internal val previewGroups = listOf(
    previewGroup(11, "Grupo Mujeres Emprendedoras", "active", "Centro Las Flores", sync = true),
    previewGroup(12, "Grupo Esperanza", "active", "Centro Arin"),
    previewGroup(13, "Grupo Las Margaritas", "pending", "Centro Las Flores", office = "Branch A"),
    previewGroup(14, "Grupo Progreso Xochimilco", "closed", null),
)

private fun previewGroup(
    id: Int,
    name: String,
    status: String,
    center: String?,
    office: String = "Head Office",
    sync: Boolean = false,
) = Group(
    id = id,
    accountNo = "0000000$id",
    externalId = "GRP-0$id",
    name = name,
    status = ClientStatus(code = "clientStatusType.$status", value = status),
    centerName = center,
    staffName = "Zepeda, Irving",
    officeName = office,
    activationDate = if (status == "pending") emptyList() else listOf(2024, 2, id),
    sync = sync,
)

@Preview
@Composable
internal fun GroupsListContentPreview() {
    KptTheme {
        GroupsListContent(
            ui = GroupsListState(),
            rows = ScreenState.Content(previewGroups.viewFor(GroupsListState())),
            onAction = {},
            onCreateGroup = {},
        )
    }
}

@Preview
@Composable
internal fun GroupsListContentOfflinePreview() {
    KptTheme {
        val ui = GroupsListState()
        GroupsListContent(
            ui = ui,
            rows = ScreenState.Content(previewGroups.viewFor(ui)),
            onAction = {},
            isOnline = false,
        )
    }
}

@Preview
@Composable
internal fun GroupsListContentEmptyPreview() {
    KptTheme {
        GroupsListContent(ui = GroupsListState(), rows = ScreenState.Empty, onAction = {})
    }
}
