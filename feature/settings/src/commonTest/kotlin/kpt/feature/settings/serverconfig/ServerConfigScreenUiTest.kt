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
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * RENDER-level cover for what `ServerConfigViewModelTest` cannot see: which parts of the D2a frames show in each
 * state, and that each control sends its action. The state machine itself is the ViewModel test's.
 */
@OptIn(ExperimentalTestApi::class)
class ServerConfigScreenUiTest {

    private val gateway = ServerConfig(
        protocol = "https://",
        endPoint = "apis.mifos.community",
        apiPath = "/fineract-provider/api/v1/",
        port = "443",
        tenant = "mifos-bank-1",
    )
    private val arin = ServerInstance(
        id = "own-arin",
        name = "Banco Arin (staging)",
        config = gateway.copy(endPoint = "fineract.bancoarin.mx", tenant = "arin"),
    )
    private val demo2 = ServerInstance(
        "demo-2",
        "Mifos demo bank 2",
        gateway.copy(tenant = "mifos-bank-2"),
        demoAccounts = listOf(DemoCredentials("Field officer", "", "")),
    )
    private val content = ServerConfigUiState(
        inUse = gateway,
        inUseName = "Mifos field officer gateway",
        signedInAs = "fieldofficer",
        own = listOf(arin),
        demo = ScreenState.Content(listOf(ServerInstance("demo-1", "Mifos field officer gateway", gateway), demo2)),
        demoExpanded = false,
    )
    private val sent = mutableListOf<ServerConfigAction>()

    // 760dp tall: the test window is 768px, and a frame taller than it would put the top bar off-screen.
    private fun screen(state: ServerConfigUiState, width: Dp = 412.dp, height: Dp = 760.dp) = @Composable {
        AdaptivePreview(width = width, height = height) {
            KptTheme(darkTheme = false) {
                ServerConfigContent(
                    state = state,
                    onAction = { sent += it },
                    onBackClick = {},
                    now = Instant.parse("2026-12-09T11:40:00Z"),
                    zone = TimeZone.UTC,
                )
            }
        }
    }

    @Test
    fun whileTheFirstDataLoadsOnlyTheShimmerShows() = runComposeUiTest {
        setContent(screen(ServerConfigUiState()))
        onNodeWithTag(ServerConfigTestTags.LOADING).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.IN_USE).assertDoesNotExist()
    }

    @Test
    fun theListShowsTheServerInUseTheOfficersOwnAndTheCollapsedDemo() = runComposeUiTest {
        setContent(screen(content))
        onNodeWithTag(ServerConfigTestTags.IN_USE).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.OWN_ROW).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.ADD).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.DEMO_ROW).assertDoesNotExist()

        onNodeWithTag(ServerConfigTestTags.DEMO_HEADER).performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.ToggleDemo), sent)
    }

    @Test
    fun useOnAnOwnServerAsksToSwitchToIt() = runComposeUiTest {
        setContent(screen(content))
        onNodeWithTag(ServerConfigTestTags.USE).performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.Use(arin.id)), sent)
    }

    @Test
    fun tappingADemoInstanceAsksToSeeItsDetails() = runComposeUiTest {
        setContent(screen(content.copy(demoExpanded = true)))
        onAllNodesWithTag(ServerConfigTestTags.DEMO_DETAILS)[1].performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.ViewDemo(demo2.id)), sent)
    }

    @Test
    fun aFormOpenedFromADemoSaysWhereItsDetailsCameFrom() = runComposeUiTest {
        setContent(screen(content.copy(form = ServerFormState(name = "Mifos bank 2", fromDemo = "Mifos bank 2"))))
        onNodeWithTag(ServerConfigTestTags.FROM_DEMO_NOTICE).assertIsDisplayed()
    }

    @Test
    fun anOpenDemoListOffersEachRoleOfTheOtherInstances() = runComposeUiTest {
        setContent(screen(content.copy(demoExpanded = true)))
        onAllNodesWithTag(ServerConfigTestTags.DEMO_ROW).assertCountEquals(2)
        onNodeWithTag(ServerConfigTestTags.TRY_AS).performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.TryAs(demo2.id, "Field officer")), sent)
    }

    @Test
    fun theDemoInUseStillOffersItsOtherLogins() = runComposeUiTest {
        // User-found 2026-12-10: with the gateway In use, its demo logins were hidden, so trying it as another user
        // meant switching servers away and back. The row keeps its In use mark AND its Try as chips.
        val gatewayDemo = ServerInstance(
            "demo-1",
            "Mifos field officer gateway",
            gateway,
            demoAccounts = listOf(DemoCredentials("Supervisor", "", "")),
        )
        setContent(screen(content.copy(demoExpanded = true, demo = ScreenState.Content(listOf(gatewayDemo)))))
        onNodeWithText("Try as Supervisor").performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.TryAs("demo-1", "Supervisor")), sent)
    }

    @Test
    fun offlineTheBannerShowsAddServerHidesAndUseIsDisabled() = runComposeUiTest {
        setContent(screen(content.copy(isOffline = true)))
        onNodeWithTag(ServerConfigTestTags.OFFLINE).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.ADD).assertDoesNotExist()
        onNodeWithTag(ServerConfigTestTags.USE).assertIsNotEnabled()
    }

    @Test
    fun noServersOfTheirOwnShowsTheEmptyStateWithAddServer() = runComposeUiTest {
        setContent(screen(content.copy(own = emptyList())))
        onNodeWithTag(ServerConfigTestTags.OWN_EMPTY).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.ADD).performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.AddServer), sent)
    }

    @Test
    fun aDemoListThatFailedToLoadOffersRetry() = runComposeUiTest {
        setContent(screen(content.copy(demo = ScreenState.Error(IllegalStateException("down")))))
        onNodeWithTag(ServerConfigTestTags.ERROR).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.RETRY).performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.RetryDemo), sent)
    }

    @Test
    fun aMissingTenantIsNamedAndSaveStaysOff() = runComposeUiTest {
        val form = ServerFormState(
            name = arin.name,
            address = "https://fineract.bancoarin.mx",
            tenant = "arin",
            result = ConnectionTestResult.TenantNotFound,
            testedFor = arin.config,
        )
        setContent(screen(content.copy(form = form)))
        onNodeWithTag(ServerConfigTestTags.FORM).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.TEST_ERROR).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.TEST_OK).assertDoesNotExist()
        onNodeWithTag(ServerConfigTestTags.SAVE).assertIsNotEnabled()
    }

    @Test
    fun aPassingTestEnablesSave() = runComposeUiTest {
        val form = ServerFormState(
            name = arin.name,
            address = "https://fineract.bancoarin.mx",
            tenant = "arin",
            result = ConnectionTestResult.Ok,
            testedFor = arin.config,
        )
        setContent(screen(content.copy(form = form)))
        onNodeWithTag(ServerConfigTestTags.TEST_OK).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.SAVE).assertIsEnabled().performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.SaveServer), sent)
    }

    @Test
    fun aBlockedSwitchLeadsToSyncAndDrafts() = runComposeUiTest {
        setContent(screen(content.copy(dialog = ServerDialog.SwitchBlocked(3))))
        onNodeWithTag(ServerConfigTestTags.SWITCH_BLOCKED).assertIsDisplayed()
        onNodeWithTag(ServerConfigTestTags.OPEN_SYNC).performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.OpenSyncAndDrafts), sent)
    }

    @Test
    fun confirmingASwitchSignsOut() = runComposeUiTest {
        setContent(screen(content.copy(dialog = ServerDialog.SwitchConfirm("Mifos demo bank 2"))))
        onNodeWithTag(ServerConfigTestTags.SWITCH_CONFIRM).performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.ConfirmSwitch), sent)
    }

    /** lg: (≥840dp) a row selects its server into the detail pane, which edits it; the row has no ⋮ of its own. */
    @Test
    fun onAWideWindowAnOwnRowOpensItInTheDetailPane() = runComposeUiTest {
        setContent(screen(content, 1000.dp, 760.dp))
        onNodeWithTag(ServerConfigTestTags.OWN_MENU).assertDoesNotExist()
        onNodeWithTag(ServerConfigTestTags.OWN_ROW).performClick()
        assertEquals(listOf<ServerConfigAction>(ServerConfigAction.EditServer(arin.id)), sent)
    }
}
