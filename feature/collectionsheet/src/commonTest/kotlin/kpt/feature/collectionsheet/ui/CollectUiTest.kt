/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.collectionsheet.RunKind
import kpt.feature.collectionsheet.ui.run.CollectionRunAction
import kpt.feature.collectionsheet.ui.run.CollectionRunContent
import kpt.feature.collectionsheet.ui.run.CollectionRunState
import kpt.feature.collectionsheet.ui.run.Mark
import kpt.feature.collectionsheet.ui.run.RunOutcome
import kpt.feature.collectionsheet.ui.run.RunRequest
import kpt.feature.collectionsheet.ui.run.RunSheet
import kpt.feature.collectionsheet.ui.run.RunStage
import kpt.feature.collectionsheet.ui.today.Amount
import kpt.feature.collectionsheet.ui.today.CollectScope
import kpt.feature.collectionsheet.ui.today.CollectTodayContent
import kpt.feature.collectionsheet.ui.today.CollectTodayState
import kpt.feature.collectionsheet.ui.today.LoanDue
import kpt.feature.collectionsheet.ui.today.MeetingStop
import kpt.feature.collectionsheet.ui.today.PersonDue
import kpt.feature.collectionsheet.ui.today.TodayView
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CollectUiTest {

    private val people = listOf(
        PersonDue(
            5,
            "Lakshmi Devi",
            listOf(LoanDue(3, "GL", "0003", 500.0, "MXN"), LoanDue(4, "GL", "0004", 20.0, "USD")),
        ),
        PersonDue(7, "Ravi Kumar", listOf(LoanDue(9, "GL", "0009", 300.0, "MXN")), daysLate = 12),
    )

    private val today = CollectTodayState(
        scope = CollectScope(1, null, "2026-12-10"),
        today = ScreenState.Content(
            TodayView(
                "2026-12-10",
                listOf(MeetingStop(2, "Rampur Centre", 11, "10:00", 12, listOf(Amount(240.0, "MXN")))),
                people,
                listOf(Amount(1040.0, "MXN"), Amount(20.0, "USD")),
            ),
        ),
    )

    private val run = CollectionRunState(
        request = RunRequest(RunKind.INDIVIDUAL, null, null, 1, null, "2026-12-10", ""),
        sheet = ScreenState.Content(RunSheet(people)),
        canSave = true,
    )

    @Test
    fun todayListsMeetingsAndPeopleAndKeepsCurrenciesApart() = runComposeUiTest {
        val started = mutableListOf<Int>()
        val opened = mutableListOf<Int?>()
        setContent {
            KptTheme {
                CollectTodayContent(today, {}, { started += it.centreId }, { opened += it })
            }
        }
        onNodeWithTag(CollectTags.TODAY_DUE).assertIsDisplayed()
        // Through the app's formatter: a runner's locale writes USD as "$20" or "US$20".
        onNodeWithText("${mx(1040.0)} · ${us(20.0)} due", substring = true).assertIsDisplayed()
        onNodeWithTag(CollectTags.START_PREFIX + 2).performClick()
        assertEquals(listOf(2), started)
        onNodeWithTag(CollectTags.PERSON_PREFIX + 7).performScrollTo().performClick()
        assertEquals(listOf<Int?>(7), opened)
        // Its own pill now, one line: never split inside "12 days late".
        onNodeWithText("12 days late").assertIsDisplayed()
    }

    @Test
    fun todayFromThePhoneSaysSo() = runComposeUiTest {
        val offline = today.copy(
            today = ScreenState.Content(
                (today.today as ScreenState.Content).data,
                freshnessSignal = FreshnessSignal.initial().copy(lastError = IllegalStateException("offline")),
            ),
        )
        setContent { KptTheme { CollectTodayContent(offline, {}, {}, {}) } }
        onNodeWithTag(CollectTags.TODAY_OFFLINE).assertIsDisplayed()
    }

    @Test
    fun theChipsSendTheirMark() = runComposeUiTest {
        val actions = mutableListOf<CollectionRunAction>()
        setContent { KptTheme { CollectionRunContent(run, { actions += it }, {}, {}) } }
        onNodeWithTag(CollectTags.PAID_PREFIX + 5).performClick()
        onNodeWithTag(CollectTags.PART_PREFIX + 7).performClick()
        onNodeWithTag(CollectTags.NOT_PAID_PREFIX + 7).performClick()
        assertEquals(
            listOf(
                CollectionRunAction.Mark(5, Mark.Paid),
                CollectionRunAction.OpenPart(7),
                CollectionRunAction.Mark(7, Mark.NotPaid),
            ),
            actions,
        )
    }

    @Test
    fun reviewWaitsForAMark() = runComposeUiTest {
        setContent { KptTheme { CollectionRunContent(run, {}, {}, {}) } }
        onNodeWithTag(CollectTags.REVIEW).assertIsNotEnabled()
    }

    @Test
    fun theFooterTotalsPerCurrency() = runComposeUiTest {
        setContent { KptTheme { CollectionRunContent(run.copy(marks = mapOf(5 to Mark.Paid)), {}, {}, {}) } }
        onNodeWithText("1 of 2 collected · ${mx(500.0)} · ${us(20.0)}").assertIsDisplayed()
        onNodeWithTag(CollectTags.REVIEW).assertIsEnabled()
    }

    @Test
    fun saveNeedsTheSavePermission() = runComposeUiTest {
        val review = run.copy(marks = mapOf(5 to Mark.Paid), stage = RunStage.REVIEW)
        setContent { KptTheme { CollectionRunContent(review.copy(canSave = false), {}, {}, {}) } }
        onNodeWithTag(CollectTags.SAVE).assertIsNotEnabled()
    }

    @Test
    fun aRejectionIsShownOnReview() = runComposeUiTest {
        val review = run.copy(marks = mapOf(5 to Mark.Paid), stage = RunStage.REVIEW, rejection = "Loan 3 is closed")
        setContent { KptTheme { CollectionRunContent(review, {}, {}, {}) } }
        onNodeWithTag(CollectTags.REJECTION).assertIsDisplayed()
    }

    @Test
    fun aRunKeptOnThePhoneOffersSyncAndDrafts() = runComposeUiTest {
        var drafts = 0
        val saved = run.copy(marks = mapOf(5 to Mark.Paid), stage = RunStage.DONE, outcome = RunOutcome.SavedOnPhone)
        setContent { KptTheme { CollectionRunContent(saved, {}, {}, { drafts++ }) } }
        onNodeWithTag(CollectTags.SAVED).assertIsDisplayed()
        onNodeWithTag(CollectTags.OPEN_DRAFTS).performClick()
        assertEquals(1, drafts)
    }

    @Test
    fun onlyAnOfficeWideUserCanChangeOfficeOrDay() = runComposeUiTest {
        val actions = mutableListOf<kpt.feature.collectionsheet.ui.today.CollectTodayAction>()
        var state by mutableStateOf(today)
        setContent { KptTheme { CollectTodayContent(state, { actions += it }, {}, {}) } }
        onNodeWithTag(CollectTags.SCOPE).assertDoesNotExist()

        state = today.copy(officeWide = true)
        onNodeWithTag(CollectTags.SCOPE).performClick()
        assertEquals(listOf<Any>(kpt.feature.collectionsheet.ui.today.CollectTodayAction.OpenScope), actions)
    }

    @Test
    fun aSentRunCanShareItsReceipt() = runComposeUiTest {
        val sent = run.copy(
            marks = mapOf(5 to Mark.Paid),
            stage = RunStage.DONE,
            outcome = RunOutcome.Sent(kpt.core.model.collectionsheet.CollectionRunResult(posted = 2)),
        )
        val shared = mutableListOf<kpt.feature.collectionsheet.ui.run.ReceiptShare>()
        setContent { KptTheme { CollectionRunContent(sent, {}, {}, {}, onShareReceipt = { shared += it }) } }
        onNodeWithTag(CollectTags.OPEN_DRAFTS).assertDoesNotExist()
        onNodeWithTag(CollectTags.SHARE_RECEIPT).performClick()
        // What was taken, line by line, with the run's place on it — the PDF is made from this.
        val receipt = shared.single().receipt
        assertEquals(listOf("Lakshmi Devi"), receipt.lines.map { it.client }.distinct())
        assertEquals("Collection receipt", shared.single().labels.title)
    }

    @Test
    fun searchKeepsOnlyMatchingPeople() = runComposeUiTest {
        setContent { KptTheme { CollectTodayContent(today.copy(query = "ravi"), {}, {}, {}) } }
        onNodeWithTag(CollectTags.SEARCH_FIELD).assertIsDisplayed()
        onNodeWithTag(CollectTags.PERSON_PREFIX + 7).assertIsDisplayed()
        onNodeWithTag(CollectTags.PERSON_PREFIX + 5).assertDoesNotExist()
    }

    @Test
    fun withoutTheSavePermissionTheRunIsReadOnly() = runComposeUiTest {
        // ui.yaml#permissions.no_save_permission: chips and Save are hidden, never disabled.
        setContent { KptTheme { CollectionRunContent(run.copy(canSave = false), {}, {}, {}) } }
        onNodeWithTag(CollectTags.RUN_PERSON_PREFIX + 5).assertIsDisplayed()
        onNodeWithTag(CollectTags.PAID_PREFIX + 5).assertDoesNotExist()
        onNodeWithTag(CollectTags.FOOTER).assertDoesNotExist()
    }
}

/** [amount] in pesos as the app writes it on this machine's locale. */
private fun mx(amount: Double) = Amount(amount, "MXN").formatted()

/** [amount] in dollars as the app writes it on this machine's locale. */
private fun us(amount: Double) = Amount(amount, "USD").formatted()
