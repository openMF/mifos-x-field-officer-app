/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.dashboard.DashboardClient
import kpt.feature.home.ui.TestTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Its own class, without Dispatchers.setMain: a Compose UI test under the Android host runner owns
// the main dispatcher, and the ViewModel tests' test dispatcher broke it there (desktop was fine).
@OptIn(ExperimentalTestApi::class)
class PendingClientsScreenUiTest {

    private val pending = listOf(
        DashboardClient(7, "Ana Ruiz", "000000007", "CENTRAL"),
        DashboardClient(9, "Luis Paz", "000000009", "CENTRAL"),
    )

    @Test
    fun aRowOpensTheClientAndBackLeaves() = runComposeUiTest {
        val opened = mutableListOf<Long>()
        var back = false
        setContent {
            KptTheme {
                PendingClientsContent(
                    state = ScreenState.Content(pending),
                    onBack = { back = true },
                    onRefresh = {},
                    onClientClick = { opened += it },
                )
            }
        }
        onNodeWithTag(TestTags.Home.PENDING_CLIENTS).assertIsDisplayed()
        onNodeWithText("Ana Ruiz").assertIsDisplayed()
        onNodeWithTag(TestTags.Home.pendingClientRow(9)).performClick()
        assertEquals(listOf(9L), opened)
        onNodeWithContentDescription("Back", substring = true, ignoreCase = true).performClick()
        assertTrue(back)
    }

    @Test
    fun aRoleThatMayActivateGetsActivateOnEachRow() = runComposeUiTest {
        val activated = mutableListOf<Long>()
        setContent {
            KptTheme {
                PendingClientsContent(
                    state = ScreenState.Content(pending),
                    onBack = {},
                    onRefresh = {},
                    onClientClick = {},
                    onActivate = { activated += it },
                )
            }
        }
        onNodeWithTag(TestTags.Home.pendingClientActivate(7)).performClick()
        assertEquals(listOf(7L), activated)
    }

    @Test
    fun withoutTheActivatePermissionThereIsNoActivateButton() = runComposeUiTest {
        setContent {
            KptTheme {
                PendingClientsContent(ScreenState.Content(pending), onBack = {}, onRefresh = {}, onClientClick = {})
            }
        }
        onNodeWithTag(TestTags.Home.pendingClientActivate(7)).assertDoesNotExist()
    }
}
