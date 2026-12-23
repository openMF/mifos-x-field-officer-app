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

import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import org.junit.Test
import kotlin.test.assertEquals

/** D4 shell (home ui.yaml#navigation): the frames' phone, tablet (840) and wide (1280) widths. */
class ShellNavigationTypeTest {

    private fun at(widthDp: Float) =
        shellNavigationType(WindowSizeClass.BREAKPOINTS_V2.computeWindowSizeClass(widthDp = widthDp, heightDp = 900f))

    @Test
    fun phonesGetTheBottomBar() = assertEquals(ShellNavigationType.Bar, at(412f))

    @Test
    fun tabletsGetTheRail() {
        assertEquals(ShellNavigationType.Rail, at(600f))
        assertEquals(ShellNavigationType.Rail, at(840f))
    }

    @Test
    fun wideWindowsGetThePermanentDrawer() = assertEquals(ShellNavigationType.Drawer, at(1280f))

    @Test
    fun searchKeepsTheRailAndDrawerButNotTheBottomBar() {
        // D5 (search ui.yaml#shell): full-screen search view on a phone; the rail or drawer stays beside it.
        assertEquals(false, showsNavigation(ShellNavigationType.Bar, onTabRoot = false, keepsSideNavigation = true))
        assertEquals(true, showsNavigation(ShellNavigationType.Rail, onTabRoot = false, keepsSideNavigation = true))
        assertEquals(true, showsNavigation(ShellNavigationType.Drawer, onTabRoot = false, keepsSideNavigation = true))
        // Any other drill-down hides the navigation, as before.
        assertEquals(false, showsNavigation(ShellNavigationType.Rail, onTabRoot = false, keepsSideNavigation = false))
        assertEquals(true, showsNavigation(ShellNavigationType.Bar, onTabRoot = true, keepsSideNavigation = false))
    }
}
