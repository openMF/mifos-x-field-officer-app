/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.ui

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import cmp.navigation.authenticatednavbar.AuthenticatedNavBarTabItem
import kotlinx.collections.immutable.persistentListOf
import kpt.core.designsystem.theme.KptTheme
import kpt.core.ui.navigation.NavigationItem
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [KptRootScaffold] renders its navigation through the adaptive navigation suite: the same two tabs
 * are a bar, a rail or a drawer depending on the window, and each tab keeps its own test tag so a
 * test (or Maestro) finds it whichever surface the window got.
 *
 * File is `KptFork*`-prefixed like the screen it tests: cmp-navigation is a template module with fork
 * pieces (3-way merged on sync), so its ownership contract is `merge`.
 */
@OptIn(ExperimentalTestApi::class)
class KptForkRootScaffoldUiTest {

    private val tabs = persistentListOf<NavigationItem>(
        AuthenticatedNavBarTabItem.HomeTab,
        AuthenticatedNavBarTabItem.ProfileTab,
    )

    @Test
    fun navigationSuiteRendersEveryTabAndReportsTheTappedOne() = runComposeUiTest {
        var clicked: NavigationItem? = null
        setContent {
            KptTheme {
                KptRootScaffold(
                    snackbarHost = {},
                    navigationData = ScaffoldNavigationData(
                        onNavigationClick = { clicked = it },
                        navigationItems = tabs,
                        selectedNavigationItem = AuthenticatedNavBarTabItem.HomeTab,
                        shouldShowNavigation = true,
                    ),
                ) { Text("body", Modifier.testTag("body")) }
            }
        }
        onNodeWithTag(NAVIGATION_SUITE_TEST_TAG).assertExists()
        onNodeWithTag("body").assertIsDisplayed()
        onNodeWithTag(AuthenticatedNavBarTabItem.HomeTab.testTag).assertIsDisplayed()
        onNodeWithTag(AuthenticatedNavBarTabItem.ProfileTab.testTag).assertIsDisplayed().performClick()
        assertEquals(AuthenticatedNavBarTabItem.ProfileTab, clicked)
    }

    @Test
    fun hiddenNavigationComposesOnlyTheContent() = runComposeUiTest {
        setContent {
            KptTheme {
                KptRootScaffold(
                    snackbarHost = {},
                    navigationData = ScaffoldNavigationData(
                        onNavigationClick = {},
                        navigationItems = tabs,
                        selectedNavigationItem = null,
                        shouldShowNavigation = false,
                    ),
                ) { Text("body", Modifier.testTag("body")) }
            }
        }
        onNodeWithTag("body").assertIsDisplayed()
        onNodeWithTag(AuthenticatedNavBarTabItem.HomeTab.testTag).assertDoesNotExist()
        onNodeWithTag(AuthenticatedNavBarTabItem.ProfileTab.testTag).assertDoesNotExist()
    }
}
