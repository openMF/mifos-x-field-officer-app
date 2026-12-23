/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.settings.serverconfig

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import kpt.core.base.designsystem.layout.AdaptivePreview
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.utils.ConnectionTestResult
import kpt.core.model.utils.DemoCredentials
import kpt.core.model.utils.ServerConfig
import kpt.core.model.utils.ServerInstance
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/*
 * @Preview siblings for the device-free render tier — one per approved D2a Stitch frame
 * (idea-layer/mockups/serverConfig/stitch), at the frame's own size. The clock and zone are pinned so "Tested today,
 * 09:40" and "Updated 2 h ago" are the frames' words on every machine. Names, hosts and tenants are the frames'
 * fixture values, not app copy — `// i18n:skip`.
 */

// i18n:skip — preview fixtures (the frames' servers)
private val previewNow = Instant.parse("2026-12-09T11:40:00Z")
private val gateway = ServerConfig(
    protocol = "https://",
    endPoint = "apis.mifos.community",
    apiPath = "/fineract-provider/api/v1/",
    port = "443",
    tenant = "mifos-bank-1",
)
private val arinConfig = gateway.copy(endPoint = "fineract.bancoarin.mx", tenant = "arin")
private val arin = ServerInstance(
    id = "own-arin",
    name = "Banco Arin (staging)",
    config = arinConfig,
    testedAtMs = Instant.parse("2026-12-09T09:40:00Z").toEpochMilliseconds(),
)
private val demo = listOf(
    ServerInstance(id = "demo-1", name = "Mifos field officer gateway", config = gateway),
    ServerInstance(
        id = "demo-2",
        name = "Mifos demo bank 2",
        config = gateway.copy(tenant = "mifos-bank-2"),
        demoAccounts = listOf("Field officer", "Supervisor", "Cashier").map { DemoCredentials(it, "", "") },
    ),
)

private val content = ServerConfigUiState(
    inUse = gateway,
    inUseName = "Mifos field officer gateway",
    signedInAs = "fieldofficer",
    own = listOf(arin),
    demo = ScreenState.Content(demo),
    demoUpdatedAt = previewNow - 2.hours,
    demoExpanded = false,
)

private val arinForm = ServerFormState(
    name = arin.name,
    address = "https://fineract.bancoarin.mx",
    tenant = "arin",
    advanced = true,
    result = ConnectionTestResult.Ok,
    testedFor = arinConfig,
)

/** One frame at its Stitch size in the light theme the frames are drawn in, with the frames' clock. */
@Composable
private fun Frame(state: ServerConfigUiState, width: Dp = 412.dp, height: Dp = 915.dp) {
    AdaptivePreview(width = width, height = height) {
        KptTheme(darkTheme = false) {
            ServerConfigContent(
                state = state,
                onAction = {},
                onBackClick = {},
                now = previewNow,
                zone = TimeZone.UTC,
            )
        }
    }
}

/** 01 — loading: the list-shaped shimmer. */
@Preview(widthDp = 412, heightDp = 915)
@Composable
internal fun ServerConfigLoadingPreview() = Frame(ServerConfigUiState())

/** 02 — the server in use, the officer's own server, the demo list collapsed. */
@Preview(widthDp = 412, heightDp = 915)
@Composable
internal fun ServerConfigContentPreview() = Frame(content)

/**
 * 02 tablet — the same list centred at 600dp. The frame is 840 wide, which M3 counts as expanded, so medium renders
 * at 720 (as the sign-in previews do).
 */
@Preview(widthDp = 720, heightDp = 1180)
@Composable
internal fun ServerConfigContentMediumPreview() = Frame(content, 720.dp, 1180.dp)

/** 02 wide — the list pane beside the selected own server, edited in the detail pane. */
@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun ServerConfigContentExpandedPreview() =
    Frame(content.copy(form = arinForm.copy(editingId = arin.id)), 1280.dp, 1024.dp)

/** 02 wide, nothing selected — the server in use in the detail pane. */
@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun ServerConfigInUseExpandedPreview() = Frame(content, 1280.dp, 1024.dp)

/** 03 — no servers of the officer's own: the illustration and the open demo list. */
@Preview(widthDp = 412, heightDp = 944)
@Composable
internal fun ServerConfigEmptyOwnPreview() =
    Frame(content.copy(own = emptyList(), demoExpanded = true), height = 944.dp)

/** 04 — offline: the banner; Add server hidden, Use disabled. */
@Preview(widthDp = 412, heightDp = 915)
@Composable
internal fun ServerConfigOfflinePreview() = Frame(content.copy(isOffline = true))

/** 05 — Add server, tested: the full-screen sheet on a phone. */
@Preview(widthDp = 412, heightDp = 915)
@Composable
internal fun ServerConfigAddFormPreview() = Frame(content.copy(form = arinForm))

/** 05 md: — the 360dp side sheet over the list. */
@Preview(widthDp = 720, heightDp = 1180)
@Composable
internal fun ServerConfigAddFormMediumPreview() = Frame(content.copy(form = arinForm), 720.dp, 1180.dp)

/** 05 lg: — the form inline in the detail pane. */
@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun ServerConfigAddFormExpandedPreview() = Frame(content.copy(form = arinForm), 1280.dp, 1024.dp)

private val tenantMissing = arinForm.copy(result = ConnectionTestResult.TenantNotFound)

/** 07 — the test found Mifos X but not the tenant: the Tenant ID field outlined, the message under Test connection. */
@Preview(widthDp = 412, heightDp = 915)
@Composable
internal fun ServerConfigTestFailedPreview() = Frame(content.copy(form = tenantMissing))

/** 07 lg: — inline, the message right under the Tenant ID field. */
@Preview(widthDp = 1280, heightDp = 1024)
@Composable
internal fun ServerConfigTestFailedExpandedPreview() =
    Frame(content.copy(form = tenantMissing.copy(advanced = false)), 1280.dp, 1024.dp)

/** 08 — switching while signed in: confirm signing out. */
@Preview(widthDp = 412, heightDp = 915)
@Composable
internal fun ServerConfigSwitchConfirmPreview() =
    Frame(content.copy(dialog = ServerDialog.SwitchConfirm("Mifos demo bank 2")))

/** 09 — switching with changes not yet synced: blocked, with the way to Sync & Drafts. */
@Preview(widthDp = 412, heightDp = 915)
@Composable
internal fun ServerConfigSwitchBlockedPreview() = Frame(content.copy(dialog = ServerDialog.SwitchBlocked(3)))

/** 10 — the demo list could not be loaded. */
@Preview(widthDp = 412, heightDp = 915)
@Composable
internal fun ServerConfigErrorPreview() =
    Frame(content.copy(demo = ScreenState.Error(IllegalStateException("preview")), demoUpdatedAt = null))
