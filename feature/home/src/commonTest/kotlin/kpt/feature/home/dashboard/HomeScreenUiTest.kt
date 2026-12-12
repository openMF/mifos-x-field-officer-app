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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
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
import kpt.core.model.center.GeoPoint
import kpt.core.model.dashboard.PortfolioBook
import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.SearchType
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
    fun theSearchBarOpensSearchTheSyncIconTheSyncSheetAndTheAvatarItsMenu() = runComposeUiTest {
        setContent(screen(officer))
        onNodeWithTag(HomeTags.SEARCH_BAR).performClick()
        onNodeWithTag(HomeTags.SYNC_ICON).performClick()
        onNodeWithTag(HomeTags.AVATAR).performClick()
        // D6: the sync icon opens the Sync & offline sheet (HomeNavigation.SyncSheet), not the
        // Download-for-offline screen (OfflineSync, reached from the first-sync row / avatar menu).
        assertEquals(listOf(HomeNavigation.Search(), HomeNavigation.SyncSheet), targets)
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
    fun needsAttentionRowOpensTheCollectionSheetForAUserWithCollect() = runComposeUiTest {
        setContent(screen(officer))
        onNodeWithText("Overdue follow-ups").assertHasClickAction().performClick()
        assertEquals(listOf<HomeNavigation>(HomeNavigation.CollectionSheet), targets)
    }

    @Test
    fun needsAttentionRowIsNotTappableWithoutCollectPermission() = runComposeUiTest {
        // Permission SoT: the overdue count still shows, but the row does not open the collection
        // sheet for a user who lacks COLLECT (it would otherwise be a dead-end into a sheet they
        // cannot use).
        val noCollect = officer.copy(actions = officer.actions.filterNot { it == HomeQuickAction.COLLECT })
        setContent(screen(noCollect))
        onNodeWithTag(HomeTags.NEEDS_ATTENTION).assertIsDisplayed()
        onNodeWithText("Overdue follow-ups").assertIsDisplayed().assertHasNoClickAction()
        assertEquals(emptyList(), targets)
    }

    @Test
    fun anActionOpensItsTargetAndMoreAndCreateOpenAllActions() = runComposeUiTest {
        setContent(screen(officer))
        onNodeWithTag(HomeTags.action(HomeQuickAction.NEW_CLIENT.name)).performClick()
        onNodeWithTag(HomeTags.action(HomeQuickAction.REPAYMENT.name)).performClick()
        onNodeWithTag(HomeTags.ACTIONS_MORE).performClick()
        onNodeWithTag(HomeTags.CREATE).performClick()
        // Repayment acts on a client, so it asks which one through Search, pre-filtered to clients.
        assertEquals(
            listOf<HomeNavigation>(HomeNavigation.NewClient, HomeNavigation.Search(SearchType.CLIENT)),
            targets,
        )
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
    fun offlineEveryReportSaysItNeedsTheNetwork() = runComposeUiTest {
        // Reports run on the server only, so none works offline; online the line is not drawn.
        setContent(screen(officer.copy(sync = SyncStatus(online = false))))
        onNodeWithText("Needs network").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun onlineTheReportsCarryNoNetworkLine() = runComposeUiTest {
        setContent(screen(officer))
        onAllNodesWithText("Needs network").assertCountEquals(0)
    }

    @Test
    fun aSubmissionSaysHowLongItHasWaited() = runComposeUiTest {
        setContent(
            screen(
                officer.copy(
                    submissions = ScreenState.Content(
                        listOf(
                            Submission.Client(9, "Meena Kumari", waitedDays = 2),
                            Submission.Client(10, "Asha", waitedDays = 0),
                        ),
                    ),
                ),
            ),
        )
        // The count and its word never part across lines: a no-break space joins them.
        onNodeWithText("2 days", substring = true).performScrollTo().assertIsDisplayed()
        onNodeWithText("today", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun documentsMissingOpensTheClientsWithoutAnIdentifier() = runComposeUiTest {
        setContent(screen(officer.copy(attention = ScreenState.Content(Attention(null, null, missingKyc = 2)))))
        onNodeWithText("Documents missing").assertIsDisplayed()
        onNodeWithText("2 clients · KYC").performClick()
        assertEquals(listOf<HomeNavigation>(HomeNavigation.MissingKyc), targets)
    }

    @Test
    fun aSavedPlaceGivesDistanceMapAndDirections() = runComposeUiTest {
        val opened = mutableListOf<String>()
        val place = GeoPoint(28.6129, 77.2295)
        setContent {
            KptTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalUriHandler provides object : UriHandler {
                        override fun openUri(uri: String) {
                            opened += uri
                        }
                    },
                ) {
                    NextStopCard(
                        stop = NextStop.Meeting(1, "Rampur Centre", "10:00", listOf(inr(24_000.0)), 12, place = place),
                        onStart = {},
                        // About 2.9 km east of the centre.
                        here = GeoPoint(28.6129, 77.2595),
                    )
                }
            }
        }
        onNodeWithText("2.9 km").assertIsDisplayed()
        onNodeWithTag(HomeTags.MAP_THUMBNAIL).assertIsDisplayed()
        onNodeWithTag(HomeTags.DIRECTIONS).performClick()
        assertEquals(listOf(place.directionsUrl()), opened)
    }

    @Test
    fun withoutASavedPlaceThereIsNoDistanceMapOrDirections() = runComposeUiTest {
        setContent {
            KptTheme(darkTheme = false) {
                NextStopCard(
                    stop = NextStop.Meeting(1, "Rampur Centre", "10:00", listOf(inr(24_000.0)), 12),
                    onStart = {},
                    here = GeoPoint(28.6, 77.2),
                )
            }
        }
        onAllNodesWithText("km", substring = true).assertCountEquals(0)
        onNodeWithTag(HomeTags.MAP_THUMBNAIL).assertDoesNotExist()
        onNodeWithTag(HomeTags.DIRECTIONS).assertDoesNotExist()
    }

    @Test
    fun withoutThePhonesPositionTheDirectionsStayButNoDistance() = runComposeUiTest {
        setContent {
            KptTheme(darkTheme = false) {
                NextStopCard(
                    stop = NextStop.Meeting(
                        1,
                        "Rampur Centre",
                        "10:00",
                        emptyList(),
                        null,
                        place = GeoPoint(28.6, 77.2),
                    ),
                    onStart = {},
                    here = null,
                )
            }
        }
        onAllNodesWithText("km", substring = true).assertCountEquals(0)
        onNodeWithTag(HomeTags.DIRECTIONS).assertIsDisplayed()
    }

    @Test
    fun syncFailedShowsTheAlertWhoseRetryRetriesTheChanges() = runComposeUiTest {
        setContent(screen(officer.copy(sync = SyncStatus(failed = 3))))
        onNodeWithText("3 failed to sync").assertIsDisplayed()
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

    private val twoCurrencies = Portfolio(
        office = false,
        books = listOf(
            PortfolioBook("MXN", "$", 1_958_790.0, 1_025_510.0, activeLoans = 53, clients = 31, atRisk30 = 1_025_510.0),
            PortfolioBook("USD", "$", 5_938.0, 3_387.0, activeLoans = 7, clients = 1, atRisk30 = 3_387.0),
        ),
        fromDevice = false,
    )

    @Test
    fun thePortfolioShowsEachCurrencyApartAndOpensTheReport() = runComposeUiTest {
        setContent(screen(officer.copy(portfolio = ScreenState.Content(twoCurrencies))))
        onNodeWithText("Your portfolio").performScrollTo().assertIsDisplayed()
        onAllNodesWithTag(HomeTags.PORTFOLIO_BOOK, useUnmergedTree = true).assertCountEquals(2)
        onNodeWithText("52.4%", useUnmergedTree = true).assertExists()
        onNodeWithText("57.0%", useUnmergedTree = true).assertExists()
        onNodeWithText("60 active loans", substring = true, useUnmergedTree = true).assertExists()
        onNodeWithTag(HomeTags.PORTFOLIO_CARD).performScrollTo().performClick()
        assertEquals(listOf<HomeNavigation>(HomeNavigation.Report("Active Loans - Summary")), targets)
    }

    @Test
    fun aBookFromTheDownloadedLoansSaysSoAndOpensNothing() = runComposeUiTest {
        val office = twoCurrencies.copy(office = true, fromDevice = true)
        setContent(screen(officer.copy(portfolio = ScreenState.Content(office))))
        onNodeWithText("Branch portfolio").performScrollTo().assertIsDisplayed()
        onNodeWithText("From downloaded loans", substring = true, useUnmergedTree = true).assertExists()
        onNodeWithTag(HomeTags.PORTFOLIO_CARD).performScrollTo().performClick()
        assertTrue(targets.isEmpty())
    }

    @Test
    fun withoutPar30TheCardShowsTheOutstandingAloneNoBar() = runComposeUiTest {
        // The report alone (no READ_LOAN) has no days-late threshold: the amount stays, the PAR and its bar go.
        val reportOnly = twoCurrencies.copy(books = twoCurrencies.books.map { it.copy(atRisk30 = null) })
        setContent(screen(officer.copy(portfolio = ScreenState.Content(reportOnly))))
        onNodeWithText("Your portfolio").performScrollTo().assertIsDisplayed()
        onNodeWithText("52.4%", useUnmergedTree = true).assertDoesNotExist()
        onNodeWithText("PAR30", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun noActiveLoansIsOneLineNotAnEmptyCard() = runComposeUiTest {
        val none = Portfolio(office = false, books = emptyList(), fromDevice = false)
        setContent(screen(officer.copy(portfolio = ScreenState.Content(none))))
        onNodeWithText("No active loans").performScrollTo().assertIsDisplayed()
        onAllNodesWithTag(HomeTags.PORTFOLIO_BOOK, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun aBranchFigureHomeCannotWorkOutIsLeftOutNotDrawnAsADash() = runComposeUiTest {
        // Device-found 2026-12-10 (mifos-bank-2 administrator): nothing collected to compare drew "—" over Collected.
        val branch = BranchToday(collectedPercent = null, par30 = 35.0)
        setContent(screen(officer.copy(branch = ScreenState.Content(branch))))
        onNodeWithText("35.0%").performScrollTo().assertIsDisplayed()
        onNodeWithText("Collected").assertDoesNotExist()
        onNodeWithText("—").assertDoesNotExist()
    }
}
