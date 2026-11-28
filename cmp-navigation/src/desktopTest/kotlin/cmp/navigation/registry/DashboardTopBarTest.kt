/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.registry

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import kpt.core.designsystem.theme.KptTheme
import org.junit.Test
import kotlin.test.assertEquals

/** screens/home/tests.yaml — the 2026-11-28 top-bar scenarios. */
@OptIn(ExperimentalTestApi::class)
class DashboardTopBarTest {

    @Test
    fun avatarMenuOpensSettingsAndProfile() = runDesktopComposeUiTest {
        val taps = mutableListOf<String>()
        setContent {
            KptTheme {
                DashboardTopBar(
                    onSearchIconClick = { taps += "search" },
                    onNotificationIconClick = { taps += "notifications" },
                    avatarInitials = "IZ",
                    onProfileClick = { taps += "profile" },
                    onSettingsClick = { taps += "settings" },
                )
            }
        }
        onNodeWithTag(DASHBOARD_AVATAR_TAG).performClick()
        onNodeWithTag(DASHBOARD_MENU_SETTINGS_TAG).performClick()
        onNodeWithTag(DASHBOARD_AVATAR_TAG).performClick()
        onNodeWithTag(DASHBOARD_MENU_PROFILE_TAG).performClick()
        onNodeWithTag(DASHBOARD_NOTIFICATION_ACTION_TAG).performClick()
        onNodeWithTag(DASHBOARD_SEARCH_ACTION_TAG).performClick()
        assertEquals(listOf("settings", "profile", "notifications", "search"), taps)
    }

    @Test
    fun avatarHiddenUntilTheSessionLoads() = runDesktopComposeUiTest {
        setContent {
            KptTheme { DashboardTopBar(onSearchIconClick = {}, onNotificationIconClick = {}) }
        }
        onNodeWithTag(DASHBOARD_TOP_BAR_TAG).assertIsDisplayed()
        onNodeWithTag(DASHBOARD_CONNECTION_TAG).assertIsDisplayed()
        onNodeWithTag(DASHBOARD_AVATAR_TAG).assertDoesNotExist()
    }
}
