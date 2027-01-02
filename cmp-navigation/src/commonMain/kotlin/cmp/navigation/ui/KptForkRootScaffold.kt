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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.component.KptToastHost
import kpt.core.base.designsystem.layout.AdaptiveNavigationSuiteScaffold
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.ui.navigation.NavigationItem
import kpt.core.ui.scaffold.KptPullToRefreshState
import kpt.core.ui.scaffold.rememberKptPullToRefreshState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The signed-in shell: bottom bar (or rail / drawer by window size) around the nav host.
 *
 * Adaptive-navigation-suite showcase: the navigation surface is an [AdaptiveNavigationSuiteScaffold]
 * (core-base/designsystem) fed with [ScaffoldNavigationData.navigationItems]. The suite picks the
 * surface from the window — a bottom bar on a phone, a rail on a tablet, a drawer on a wide desktop
 * window — so this shell no longer hand-switches bar and rail. With no navigation to show (a
 * full-screen destination, or fewer than two tabs) the suite's layout type is `None` and only the
 * content is composed.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    // Theme-resolved, never a literal: a hardcoded White/Black painted a light scaffold under every
    // dark-mode screen and ignored the fork's brand scheme. Byte-identical UI means the shell's own
    // chrome follows the same tokens the screens do.
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    contentWindowInsets: WindowInsets = ScaffoldDefaults
        .contentWindowInsets
        .only(WindowInsetsSides.Horizontal),
    content: @Composable () -> Unit,
) {
    val hasNavigationItems = navigationData?.shouldShowNavigation == true
    AdaptiveNavigationSuiteScaffold(
        modifier = modifier,
        // The suite reads the window itself; `None` only when there is nothing to navigate between.
        layoutType = if (hasNavigationItems) null else NavigationSuiteType.None,
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            navigationBarContainerColor = MaterialTheme.colorScheme.surface,
            navigationRailContainerColor = MaterialTheme.colorScheme.surface,
            navigationDrawerContainerColor = MaterialTheme.colorScheme.surface,
        ),
        containerColor = containerColor,
        contentColor = contentColor,
        testTag = NAVIGATION_SUITE_TEST_TAG,
        navigationSuiteItems = {
            if (hasNavigationItems) {
                navigationSuiteItems(navigationData = requireNotNull(navigationData))
            }
        },
    ) {
        Scaffold(
            topBar = topBar,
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
                Box(
                    modifier = Modifier
                        .padding(paddingValues = paddingValues)
                        .consumeWindowInsets(paddingValues = paddingValues)
                        .imePadding(),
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
            },
        )
    }
}

/** Test tag of the navigation suite root — the bar, rail or drawer, whichever the window gets. */
const val NAVIGATION_SUITE_TEST_TAG: String = "NavigationBarContainer"

/** One suite item per [NavigationItem]; each keeps its own [NavigationItem.testTag]. */
private fun NavigationSuiteScope.navigationSuiteItems(navigationData: ScaffoldNavigationData) {
    navigationData.navigationItems.forEach { navigationItem ->
        val selected = navigationItem == navigationData.selectedNavigationItem
        item(
            selected = selected,
            onClick = { navigationData.onNavigationClick(navigationItem) },
            icon = {
                Icon(
                    imageVector = if (selected) navigationItem.selectedIcon else navigationItem.icon,
                    contentDescription = stringResource(navigationItem.contentDescriptionRes),
                )
            },
            label = { Text(text = stringResource(navigationItem.labelRes)) },
            alwaysShowLabel = false,
            modifier = Modifier.testTag(tag = navigationItem.testTag),
        )
    }
}
