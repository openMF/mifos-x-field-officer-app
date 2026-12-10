/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.window.core.layout.WindowSizeClass
import kpt.core.base.designsystem.component.KptToastHost
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.ui.scaffold.KptPullToRefreshState
import kpt.core.ui.scaffold.rememberKptPullToRefreshState
import org.koin.compose.koinInject

/** The signed-in shell: bottom bar (or rail/drawer by window size) around the nav host. */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongMethod")
@Composable
fun KptRootScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = { },
    utilityBar: @Composable () -> Unit = { },
    overlay: @Composable () -> Unit = { },
    // Defaults to the app-wide toast host rather than `{ }`. An empty default is why the template
    // had no working transient-message surface: `toastModule` makes ToastDispatcher injectable, so a
    // ViewModel could raise a toast that nothing rendered — it would queue and never appear. The
    // ToastHostState comes from Koin, which is the same instance bound as ToastDispatcher, so what a
    // ViewModel raises is what this renders. Pass your own to override.
    snackbarHost: @Composable () -> Unit = { KptToastHost(hostState = koinInject()) },
    floatingActionButton: @Composable () -> Unit = { },
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    navigationData: ScaffoldNavigationData? = null,
    pullToRefreshState: KptPullToRefreshState = rememberKptPullToRefreshState(),
    containerColor: Color = Color.White,
    contentColor: Color = Color.Black,
    contentWindowInsets: WindowInsets = ScaffoldDefaults
        .contentWindowInsets
        .only(WindowInsetsSides.Horizontal),
    content: @Composable () -> Unit,
) {
    val navigationType = shellNavigationType(currentWindowAdaptiveInfoV2().windowSizeClass)
    val visible = navigationData != null && showsNavigation(
        type = navigationType,
        onTabRoot = navigationData.shouldShowNavigation,
        keepsSideNavigation = navigationData.keepsSideNavigation,
    )
    val isNavigationRailVisible = navigationType != ShellNavigationType.Bar && visible
    val isNavigationBarVisible = navigationType == ShellNavigationType.Bar && visible
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = {
            AnimatedVisibility(
                visible = isNavigationBarVisible,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
            ) {
                ScaffoldBottomAppBar(navigationData = requireNotNull(navigationData))
            }
        },
        snackbarHost = {
            Box(modifier = Modifier.imePadding()) {
                snackbarHost()
            }
        },
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = WindowInsets(0.dp),
        content = { paddingValues ->
            Row(
                modifier = Modifier
                    .padding(paddingValues = paddingValues)
                    .consumeWindowInsets(paddingValues = paddingValues)
                    .imePadding(),
            ) {
                if (isNavigationRailVisible) {
                    ScaffoldNavigationRail(
                        navigationData = requireNotNull(navigationData),
                        drawer = navigationType == ShellNavigationType.Drawer,
                    )
                }
                Box(
                    modifier = Modifier.run {
//                        if (isNavigationRailVisible) {
//                            consumeWindowInsets(
//                                insets = WindowInsets.displayCutout.only(WindowInsetsSides.Start),
//                            )
//                        } else
                        if (isNavigationBarVisible) {
                            consumeWindowInsets(
                                insets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
                            )
                        } else {
                            this
                        }
                    },
                ) {
                    Column {
                        utilityBar()
                        val internalPullToRefreshState = rememberPullToRefreshState()
                        Box(
                            modifier = Modifier
                                .windowInsetsPadding(insets = contentWindowInsets)
                                .pullToRefresh(
                                    state = internalPullToRefreshState,
                                    isRefreshing = pullToRefreshState.isRefreshing,
                                    onRefresh = pullToRefreshState.onRefresh,
                                    enabled = pullToRefreshState.isEnabled,
                                ),
                        ) {
                            content()

                            PullToRefreshDefaults.Indicator(
                                modifier = Modifier.align(Alignment.TopCenter),
                                isRefreshing = pullToRefreshState.isRefreshing,
                                state = internalPullToRefreshState,
                                containerColor = KptTheme.colorScheme.tertiary,
                                color = KptTheme.colorScheme.onTertiary,
                            )
                        }
                    }
                    overlay()
                }
            }
        },
    )
}

/** Which navigation surface the shell draws: home ui.yaml#navigation (compact · medium · expanded). */
internal enum class ShellNavigationType { Bar, Rail, Drawer }

/**
 * Whether the shell draws its navigation: always on a tab root; off one only where the destination [keepsSideNavigation]
 * and the navigation is a rail or drawer — never the compact bar.
 */
internal fun showsNavigation(type: ShellNavigationType, onTabRoot: Boolean, keepsSideNavigation: Boolean): Boolean =
    onTabRoot || (keepsSideNavigation && type != ShellNavigationType.Bar)

/**
 * Bar under 600dp, rail from 600dp, permanent drawer from the Material "large" width (1200dp). The spec writes
 * 1240dp; the window size class only reports its own breakpoints, and the frames put the rail at 840 and the
 * drawer at 1280 — both sides of 1200.
 */
internal fun shellNavigationType(sizeClass: WindowSizeClass): ShellNavigationType = when {
    sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND) -> ShellNavigationType.Drawer
    sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> ShellNavigationType.Rail
    else -> ShellNavigationType.Bar
}

@Composable
private fun ScaffoldBottomAppBar(navigationData: ScaffoldNavigationData) {
    AppNavigationBar(data = navigationData)
}

@Composable
private fun ScaffoldNavigationRail(navigationData: ScaffoldNavigationData, drawer: Boolean) {
    // We set the z-index to 1f in order to make sure the content transitions animate in under the navigation.
    Box(modifier = Modifier.fillMaxHeight().zIndex(zIndex = 1f)) {
        if (drawer) AppNavigationDrawer(data = navigationData) else AppNavigationRail(data = navigationData)
    }
}
