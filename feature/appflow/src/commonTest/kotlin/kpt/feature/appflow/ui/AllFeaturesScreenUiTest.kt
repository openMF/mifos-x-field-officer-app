/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.appflow.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import kpt.core.base.designsystem.layout.AdaptivePreview
import kpt.core.base.designsystem.layout.ContentWidth
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.access.Access
import kpt.core.model.access.AppFeature
import kpt.feature.appflow.AppFlowMap
import kpt.feature.appflow.VisibleFeature
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AllFeaturesScreenUiTest {

    private val role = AppFlowMap.visibleTo(
        Access(
            setOf(
                "READ_CLIENT",
                "CREATE_CLIENTNOTE",
                "CREATE_GUARANTOR",
                "READ_REPORT",
                "READ_Balance Sheet",
                "READ_GLACCOUNT",
            ),
        ),
    )

    private fun ComposeUiTest.show(
        opens: Map<AppFeature, () -> Unit> = emptyMap(),
        features: List<VisibleFeature> = role,
    ) =
        setContent { KptTheme { AllFeaturesContent(features = features, opens = opens, onBack = {}) } }

    private fun ComposeUiTest.scrollTo(tag: String) =
        onNodeWithTag(AllFeaturesTestTags.LIST).performScrollToNode(hasTestTag(tag))

    @Test
    fun theSummaryAndEachRowShowWhatTheRoleHolds() = runComposeUiTest {
        show()
        onNodeWithTag(AllFeaturesTestTags.SUMMARY).assertIsDisplayed()
        onNodeWithTag(AllFeaturesTestTags.available(AppFeature.CLIENT), useUnmergedTree = true).assertExists()
        onNodeWithTag(AllFeaturesTestTags.comingSoon(AppFeature.GUARANTOR), useUnmergedTree = true).assertExists()
        onNodeWithTag(AllFeaturesTestTags.available(AppFeature.GUARANTOR), useUnmergedTree = true).assertDoesNotExist()
        // A feature the role has no permission for is not drawn at all.
        onNodeWithTag(AllFeaturesTestTags.feature(AppFeature.LOAN)).assertDoesNotExist()
    }

    @Test
    fun aBackOfficePermissionIsListedAsInTheWebApp() = runComposeUiTest {
        show()
        scrollTo(AllFeaturesTestTags.feature(AppFeature.GLACCOUNT))
        onNodeWithTag(AllFeaturesTestTags.webApp(AppFeature.GLACCOUNT), useUnmergedTree = true).assertExists()
    }

    @Test
    fun theFilterNarrowsTheListToOneStatus() = runComposeUiTest {
        show()
        onNodeWithTag(AllFeaturesTestTags.filter(AllFeaturesFilter.COMING_SOON)).performClick()
        onNodeWithTag(AllFeaturesTestTags.feature(AppFeature.GUARANTOR)).assertExists()
        onNodeWithTag(AllFeaturesTestTags.feature(AppFeature.CLIENT)).assertDoesNotExist()
        onNodeWithTag(AllFeaturesTestTags.filter(AllFeaturesFilter.AVAILABLE)).performClick()
        onNodeWithTag(AllFeaturesTestTags.feature(AppFeature.CLIENT)).assertExists()
        onNodeWithTag(AllFeaturesTestTags.feature(AppFeature.GUARANTOR)).assertDoesNotExist()
    }

    @Test
    fun aReportIsNamedByTheServer() = runComposeUiTest {
        show()
        scrollTo(AllFeaturesTestTags.feature(AppFeature.BALANCE_SHEET))
        onNodeWithText("Balance Sheet").assertExists()
    }

    @Test
    fun aFeatureWithAScreenOpensIt() = runComposeUiTest {
        var opened = false
        show(opens = mapOf(AppFeature.REPORT to { opened = true }))
        onNodeWithTag(AllFeaturesTestTags.open(AppFeature.CLIENT)).assertDoesNotExist()
        scrollTo(AllFeaturesTestTags.open(AppFeature.REPORT))
        onNodeWithTag(AllFeaturesTestTags.open(AppFeature.REPORT)).performClick()
        assertTrue(opened)
    }

    @Test
    fun expandingAFeatureListsItsActions() = runComposeUiTest {
        show()
        onNodeWithTag(AllFeaturesTestTags.feature(AppFeature.GUARANTOR)).performClick()
        onNodeWithTag(AllFeaturesTestTags.actions(AppFeature.GUARANTOR), useUnmergedTree = true).assertExists()
        onNodeWithText("Create", substring = true).assertExists()
    }

    @Test
    fun aRoleWithNothingToShowSaysSo() = runComposeUiTest {
        show(features = emptyList())
        onNodeWithTag(AllFeaturesTestTags.EMPTY).assertIsDisplayed()
    }

    // Responsive: the list fills a phone and stops at the Detail width on a tablet, desktop or web
    // window, so rows never stretch edge to edge.
    @Test
    fun theListFillsAPhoneAndStaysReadableOnWideWindows() {
        listWidthAt(WindowWidth.Compact, expected = WindowWidth.Compact.previewWidth)
        listWidthAt(WindowWidth.Medium, expected = WindowWidth.Medium.previewWidth)
        listWidthAt(WindowWidth.Expanded, expected = ContentWidth.Detail.max)
    }

    private fun listWidthAt(width: WindowWidth, expected: Dp) = runComposeUiTest {
        setContent {
            AdaptivePreview(width) {
                KptTheme { AllFeaturesContent(features = role, opens = emptyMap(), onBack = {}) }
            }
        }
        onNodeWithTag(AllFeaturesTestTags.LIST).assertWidthIsEqualTo(expected)
    }
}
