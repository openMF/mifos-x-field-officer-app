/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.layout.AdaptivePreview
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.search.SearchType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SearchScreenUiTest {

    private val sent = mutableListOf<SearchAction>()
    private var backs = 0

    private fun screen(state: SearchState) = @Composable {
        AdaptivePreview(width = 412.dp, height = 768.dp) {
            KptTheme(darkTheme = false) {
                SearchContent(
                    state = state,
                    onAction = { sent += it },
                    onBack = { backs++ },
                    width = WindowWidth.Compact,
                    autofocus = false,
                )
            }
        }
    }

    @Test
    fun recentsRunAgainAreRemovedOrClearedAndBackLeaves() = runComposeUiTest {
        setContent(screen(SearchSamples.recents))
        onNodeWithTag(SearchTags.recent("Rampur")).performClick()
        onNodeWithTag(SearchTags.removeRecent("Meena Kumari")).performClick()
        onNodeWithTag(SearchTags.CLEAR_ALL).performClick()
        onNodeWithText("Lakshmi Devi").performClick()
        onNodeWithTag(SearchTags.BACK).performClick()
        assertEquals(
            listOf(
                SearchAction.RunRecent("Rampur"),
                SearchAction.RemoveRecent("Meena Kumari"),
                SearchAction.ClearRecents,
                SearchAction.OpenRecent(SearchSamples.recents.recentlyOpened.first()),
            ),
            sent,
        )
        assertEquals(1, backs)
    }

    @Test
    fun typingIsSentAndClearAppearsOnlyWithText() = runComposeUiTest {
        setContent(screen(SearchSamples.recents))
        onNodeWithTag(SearchTags.CLEAR).assertDoesNotExist()
        onNodeWithTag(SearchTags.FIELD).performTextInput("La")
        assertEquals(SearchAction.QueryChanged("La"), sent.last())
    }

    @Test
    fun oneReadableTypeShowsNoChips() = runComposeUiTest {
        setContent(screen(SearchSamples.recents.copy(types = listOf(SearchType.CLIENT))))
        onNodeWithTag(SearchTags.CHIPS).assertDoesNotExist()
    }

    @Test
    fun allGroupsByTypeShowsThreeAndSeeAllSelectsTheType() = runComposeUiTest {
        setContent(screen(SearchSamples.grouped))
        onNodeWithText("Clients · 4").assertIsDisplayed()
        onNodeWithText("Lakshmi Kumari").assertDoesNotExist()
        onNodeWithText("000000012 · Rampur Centre · CENTRAL").assertIsDisplayed()
        onNodeWithText("Pending").assertIsDisplayed()
        onNodeWithTag(SearchTags.seeAll(SearchType.CLIENT)).performClick()
        onNodeWithTag(SearchTags.result(SearchType.CLIENT, 12)).performClick()
        onNodeWithTag(SearchTags.chip(SearchType.GROUP)).performClick()
        assertEquals(SearchAction.SeeAll(SearchType.CLIENT), sent[0])
        assertTrue(sent[1] is SearchAction.OpenHit)
        assertEquals(SearchAction.SelectChip(SearchType.GROUP), sent[2])
    }

    @Test
    fun aTypeChipListsEveryRowWithNoHeader() = runComposeUiTest {
        setContent(screen(SearchSamples.clientsOnly))
        onNodeWithText("Lakshmi Kumari").assertIsDisplayed()
        onNodeWithTag(SearchTags.group(SearchType.CLIENT)).assertDoesNotExist()
    }

    @Test
    fun searchingIsShimmerNeverASpinner() = runComposeUiTest {
        setContent(screen(SearchSamples.searching))
        onNodeWithTag(SearchTags.LOADING).assertIsDisplayed()
        onNodeWithTag(SearchTags.RESULTS).assertDoesNotExist()
    }

    @Test
    fun noResultsOffersSearchAllTypesOnlyWithAChip() = runComposeUiTest {
        setContent(screen(SearchSamples.noResults))
        onNodeWithText("No matches for 'Laksmy'").assertIsDisplayed()
        onNodeWithTag(SearchTags.SEARCH_ALL_TYPES).performClick()
        assertEquals(listOf<SearchAction>(SearchAction.SearchAllTypes), sent)
    }

    @Test
    fun noResultsWithAllHasNoSearchAllTypes() = runComposeUiTest {
        setContent(screen(SearchSamples.noResults.copy(chip = null)))
        onNodeWithTag(SearchTags.NO_RESULTS).assertIsDisplayed()
        onNodeWithTag(SearchTags.SEARCH_ALL_TYPES).assertDoesNotExist()
    }

    @Test
    fun offlineShowsTheLineAboveTheDevicesRows() = runComposeUiTest {
        setContent(screen(SearchSamples.offline))
        onNodeWithTag(SearchTags.OFFLINE).assertIsDisplayed()
        onNodeWithText("Lakshmi Bai").assertIsDisplayed()
        onNodeWithTag(SearchTags.SERVER_ERROR).assertDoesNotExist()
    }

    @Test
    fun aServerErrorKeepsTheDevicesRowsAndRetries() = runComposeUiTest {
        setContent(screen(SearchSamples.serverError))
        onNodeWithText("Business loan").assertIsDisplayed()
        onNodeWithTag(SearchTags.RETRY).performClick()
        assertEquals(listOf<SearchAction>(SearchAction.Retry), sent)
    }

    @Test
    fun noRecentsIsOneLine() = runComposeUiTest {
        setContent(screen(SearchSamples.noRecents))
        onNodeWithText("Search by name, account number or phone.").assertIsDisplayed()
        onNodeWithTag(SearchTags.RECENT_SEARCHES).assertDoesNotExist()
    }
}
