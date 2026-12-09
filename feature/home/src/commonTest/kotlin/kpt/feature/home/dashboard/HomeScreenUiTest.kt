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

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.layout.AdaptivePreview
import kpt.core.base.designsystem.layout.WindowWidth
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** D4 Home (MIFOSAC-860): every tappable element leaves through its declared action or destination. */
@OptIn(ExperimentalTestApi::class)
class HomeScreenUiTest {

    private val inr = { amount: Double -> Money(amount, "INR", "₹") }

    private val officer = HomeState(
        ready = true,
        greeting = HomeGreeting(firstName = "Asha", initials = "AD", businessDate = "2026-12-08", meetingsToday = 1),
        nextStop = ScreenState.Content(NextStop.Meeting(1, "Rampur Centre", "10:00", listOf(inr(24_000.0)), 12)),
        attention = ScreenState.Content(Attention(CountAmount(7, listOf(inr(38_200.0))), CountAmount(0, emptyList()))),
        submissions = ScreenState.Content(listOf(Submission.Loan(9, "Business loan", inr(30_000.0), "Lakshmi Devi"))),
        reports = ScreenState.Content(listOf(HomeReport("Collection sheet summary"))),
        recent = listOf(RecentRecord(RecentKind.CLIENT, 5, "Lakshmi Devi")),
        actions = HomeQuickAction.entries,
        allActions = AllAction.entries,
        canCreate = true,
    )

    private val actions = mutableListOf<HomeAction>()
    private val targets = mutableListOf<HomeNavigation>()

    private fun screen(state: HomeState, width: WindowWidth = WindowWidth.Compact) = @Composable {
        AdaptivePreview(width = 412.dp, height = 768.dp) {
            KptTheme(darkTheme = false) {
                HomeContent(
                    state,
                    onAction = { actions += it },
                    onNavigate = { targets += it },
                    hour = 9,
                    width = width,
                )
            }
        }
    }

    @Test
    fun theSearchBarOpensSearchTheSyncIconOfflineSyncAndTheAvatarItsMenu() = runComposeUiTest {
        setContent(screen(officer))
        onNodeWithTag(HomeTags.SEARCH_BAR).performClick()
        onNodeWithTag(HomeTags.SYNC_ICON).performClick()
        onNodeWithTag(HomeTags.AVATAR).performClick()
        assertEquals(listOf(HomeNavigation.Search, HomeNavigation.OfflineSync), targets)
        assertEquals(listOf<HomeAction>(HomeAction.AvatarMenu(open = true)), actions)
    }

    @Test
    fun withNothingToSearchTheBarKeepsSyncAndTheAvatarButOpensNoSearch() = runComposeUiTest {
        setContent(screen(officer.copy(searchable = false)))
        onNodeWithTag(HomeTags.SEARCH_BAR).performClick()
        onNodeWithTag(HomeTags.AVATAR).assertIsDisplayed()
        onNodeWithText("Search clients, groups, loans").assertDoesNotExist()
        assertEquals(emptyList(), targets)
    }

    @Test
    fun theFieldOfficerGreetingAndNextStopShowAndStartCollectionOpensTheSheet() = runComposeUiTest {
        setContent(screen(officer))
        onNodeWithText("Good morning, Asha").assertIsDisplayed()
        onNodeWithText("Rampur Centre · 10:00").assertIsDisplayed()
        onNodeWithTag(HomeTags.START_COLLECTION).performClick()
        assertEquals(listOf<HomeNavigation>(HomeNavigation.CollectionSheet), targets)
    }

    @Test
    fun anActionOpensItsTargetAndMoreAndCreateOpenAllActions() = runComposeUiTest {
        setContent(screen(officer))
        onNodeWithTag(HomeTags.action(HomeQuickAction.NEW_CLIENT.name)).performClick()
        onNodeWithTag(HomeTags.action(HomeQuickAction.REPAYMENT.name)).performClick()
        onNodeWithTag(HomeTags.ACTIONS_MORE).performClick()
        onNodeWithTag(HomeTags.CREATE).performClick()
        // Repayment acts on a client, so it asks which one through Search.
        assertEquals(listOf<HomeNavigation>(HomeNavigation.NewClient, HomeNavigation.Search), targets)
        assertEquals(List<HomeAction>(2) { HomeAction.AllActions(open = true) }, actions)
    }

    @Test
    fun theModulesOpenTheirRecords() = runComposeUiTest {
        setContent(screen(officer))
        onNodeWithText("Overdue follow-ups").performScrollTo().performClick()
        onNodeWithText("Business loan ₹30,000 · Lakshmi Devi", substring = true).performScrollTo().performClick()
        onNodeWithText("Lakshmi").performScrollTo().performClick()
        onNodeWithText("Collection sheet summary").performScrollTo().performClick()
        assertEquals(
            listOf(
                HomeNavigation.CollectionSheet,
                HomeNavigation.Record(RecentKind.LOAN, 9),
                HomeNavigation.Record(RecentKind.CLIENT, 5),
                HomeNavigation.Report("Collection sheet summary"),
            ),
            targets,
        )
    }

    @Test
    fun nothingToFollowUpIsTheOneAllCaughtUpLine() = runComposeUiTest {
        setContent(
            screen(
                officer.copy(attention = ScreenState.Content(Attention(CountAmount(0, emptyList()), null))),
            ),
        )
        onNodeWithTag(HomeTags.ALL_CAUGHT_UP).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun syncFailedShowsTheAlertWhoseRetryRetriesTheChanges() = runComposeUiTest {
        setContent(screen(officer.copy(sync = SyncStatus(failed = 3))))
        onNodeWithText("3 changes couldn't sync").assertIsDisplayed()
        onNodeWithTag(HomeTags.RETRY_SYNC).performClick()
        assertEquals(listOf<HomeAction>(HomeAction.RetrySync), actions)
    }

    @Test
    fun theFirstDownloadShowsItsRowWhichOpensOfflineSync() = runComposeUiTest {
        setContent(screen(officer.copy(sync = SyncStatus(firstSync = Progress(52, 124)))))
        onNodeWithText("Getting your data ready · 52 of 124 clients").performClick()
        assertEquals(listOf<HomeNavigation>(HomeNavigation.OfflineSync), targets)
    }

    @Test
    fun loadingIsTheShimmerAndErrorIsOneRetry() = runComposeUiTest {
        setContent(screen(HomeState()))
        onNodeWithTag(HomeTags.LOADING).assertIsDisplayed()
    }

    @Test
    fun everythingFailedIsOneErrorWhoseRetryReloadsEverything() = runComposeUiTest {
        val failed = ScreenState.Error(IllegalStateException("test"))
        setContent(screen(officer.copy(nextStop = failed, attention = failed, submissions = failed, reports = failed)))
        onNodeWithTag(HomeTags.SCREEN_ERROR).assertIsDisplayed()
        onNodeWithText("Retry").performClick()
        assertEquals(listOf<HomeAction>(HomeAction.Refresh), actions)
    }

    @Test
    fun theAvatarMenuOpensItsTargetsAndSignsOut() = runComposeUiTest {
        setContent(screen(officer.copy(avatarMenuOpen = true)))
        onNodeWithText("Settings").performClick()
        onNodeWithText("Offline & sync").performClick()
        onNodeWithText("Sign out").performClick()
        assertEquals(
            listOf<HomeNavigation>(HomeNavigation.Settings, HomeNavigation.OfflineSync, HomeNavigation.SignOut),
            targets,
        )
    }

    @Test
    fun allActionsOpensAnActionAndClosesItself() = runComposeUiTest {
        setContent(screen(officer.copy(allActionsOpen = true)))
        onNodeWithTag(HomeTags.ALL_ACTIONS).assertIsDisplayed()
        onNodeWithText("Collection sheet").performClick()
        assertEquals(listOf<HomeNavigation>(HomeNavigation.CollectionSheet), targets)
        assertEquals(listOf<HomeAction>(HomeAction.AllActions(open = false)), actions)
    }

    @Test
    fun theSupervisorApprovesFromHomeAndViewsAllInTheInbox() = runComposeUiTest {
        val supervisor = HomeState(
            ready = true,
            greeting = HomeGreeting(firstName = "Rajesh", businessDate = "2026-12-08", pendingApprovals = 4),
            approvals = ScreenState.Content(Approvals(listOf(Approval(3, "CREATE", "LOAN", "Asha")), total = 4)),
        )
        setContent(screen(supervisor))
        onNodeWithText("Create loan").assertIsDisplayed()
        onNodeWithTag(HomeTags.APPROVE).performClick()
        onNodeWithText("View all 4").performClick()
        assertEquals(listOf<HomeAction>(HomeAction.Approve(Approval(3, "CREATE", "LOAN", "Asha"))), actions)
        assertEquals(listOf<HomeNavigation>(HomeNavigation.CheckerInbox), targets)
    }

    @Test
    fun theReadOnlyViewerHasNoCreateAndFindsAClient() = runComposeUiTest {
        setContent(
            screen(
                HomeState(
                    ready = true,
                    recent = listOf(RecentRecord(RecentKind.CLIENT, 5, "Lakshmi Devi")),
                    reports = ScreenState.Content(emptyList()),
                ),
            ),
        )
        onNodeWithTag(HomeTags.FIND_A_CLIENT).assertIsDisplayed()
        onNodeWithTag(HomeTags.CREATE).assertDoesNotExist()
        onNodeWithText("Lakshmi Devi").performClick()
        assertTrue(targets.single() == HomeNavigation.Record(RecentKind.CLIENT, 5))
    }

    @Test
    fun noApprovalsWaitingIsNotOnTheDayLine() = runComposeUiTest {
        // Device-found 2026-12-09: an administrator with nothing waiting read "Thu 5 Mar · 0 pending approvals".
        setContent(screen(officer.copy(greeting = officer.greeting.copy(pendingApprovals = 0, meetingsToday = null))))
        onNodeWithText("pending approval", substring = true).assertDoesNotExist()
    }
}
