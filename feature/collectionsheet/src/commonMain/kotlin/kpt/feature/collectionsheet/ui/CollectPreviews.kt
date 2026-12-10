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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.core.model.collectionsheet.CollectionRunResult
import kpt.core.model.collectionsheet.RunKind
import kpt.feature.collectionsheet.ui.run.CollectionRunContent
import kpt.feature.collectionsheet.ui.run.CollectionRunState
import kpt.feature.collectionsheet.ui.run.Mark
import kpt.feature.collectionsheet.ui.run.PartEditor
import kpt.feature.collectionsheet.ui.run.PaymentType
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
import kpt.feature.collectionsheet.ui.today.Pick
import kpt.feature.collectionsheet.ui.today.ScopeEditor
import kpt.feature.collectionsheet.ui.today.TodayView
import kpt.feature.collectionsheet.ui.today.Visit

private const val DAY = "2026-12-10"

private val people = listOf(
    PersonDue(
        5,
        "Lakshmi Devi",
        listOf(
            LoanDue(3, "Business loan", "000004518", 3000.0, "INR"),
            LoanDue(4, "Emergency loan", "000004519", 1500.0, "INR"),
        ),
    ),
    PersonDue(6, "Meena Kumari", listOf(LoanDue(6, "Business loan", "000004520", 25000.0, "INR")), daysLate = 45),
    PersonDue(7, "Asha Singh", listOf(LoanDue(7, "Business loan", "000004521", 4000.0, "INR"))),
    PersonDue(8, "Radha Patel", listOf(LoanDue(8, "Business loan", "000004522", 2200.0, "INR"))),
)

/** The Today frame's day: Lakshmi collected, Asha part-paid, Meena late, Radha not yet; Sitapur's meeting under way. */
private val today = TodayView(
    date = DAY,
    meetings = listOf(
        MeetingStop(1, "Rampur Centre", 11, "10:00", 12, listOf(Amount(24000.0, "INR"))),
        MeetingStop(2, "Sitapur Mahila Group", 12, "14:30", 9, listOf(Amount(18450.0, "INR")), visited = 5),
    ),
    people = people.map { p ->
        when (p.clientId) {
            5 -> p.copy(collected = listOf(Amount(4500.0, "INR")), visit = Visit.COLLECTED)
            7 -> p.copy(collected = listOf(Amount(3000.0, "INR")), visit = Visit.PARTLY)
            else -> p
        }
    },
    due = listOf(Amount(124500.0, "INR")),
)

private val todayState = CollectTodayState(
    scope = CollectScope(1, null, DAY),
    officeWide = true,
    today = ScreenState.Content(today),
)

@Composable
private fun Today(state: CollectTodayState) = KptTheme {
    CollectTodayContent(state = state, onAction = {}, onStartMeeting = {}, onCollectIndividuals = {})
}

@Preview
@Composable
internal fun CollectTodayPreview() = Today(todayState)

@Preview
@Composable
internal fun CollectTodayOfflinePreview() = Today(
    todayState.copy(
        today = ScreenState.Content(
            today,
            freshnessSignal = FreshnessSignal.initial().copy(lastError = IllegalStateException("offline")),
        ),
    ),
)

@Preview
@Composable
internal fun CollectNothingTodayPreview() =
    Today(todayState.copy(today = ScreenState.Content(TodayView(DAY, emptyList(), emptyList(), emptyList()))))

@Preview
@Composable
internal fun CollectTodayLoadingPreview() = Today(CollectTodayState())

@Preview(widthDp = 1024, heightDp = 768)
@Composable
internal fun CollectTodayTabletPreview() = Today(todayState)

@Preview
@Composable
internal fun CollectScopePreview() = Today(
    todayState.copy(
        officeWide = true,
        scopeEditor = ScopeEditor(
            offices = listOf(Pick(1, "Head Office"), Pick(2, "Rampur")),
            officers = listOf(Pick(10, "Asha Devi")),
            officeId = 1,
            staffId = null,
            date = DAY,
        ),
    ),
)

private val runState = CollectionRunState(
    request = RunRequest(RunKind.CENTRE, 1, 11, 1, null, DAY, "Rampur Centre"),
    sheet = ScreenState.Content(
        RunSheet(people, listOf(PaymentType(1, "Cash"), PaymentType(2, "Cheque")), meeting = true),
    ),
    canSave = true,
    canAttend = true,
    lateByLoan = mapOf(6 to 45),
)

private val partlyDone = runState.copy(
    marks = mapOf(5 to Mark.Paid, 6 to Mark.NotPaid, 7 to Mark.Part(mapOf(7 to 3000.0), null, null)),
    attendance = mapOf(5 to true, 6 to false, 7 to true),
)

@Composable
private fun Run(state: CollectionRunState) = KptTheme {
    CollectionRunContent(state = state, onAction = {}, onBack = {}, onOpenDrafts = {})
}

@Preview
@Composable
internal fun CollectRunPreview() = Run(runState)

@Preview
@Composable
internal fun CollectRunPartlyDonePreview() = Run(partlyDone)

@Preview
@Composable
internal fun CollectPartPaymentPreview() =
    Run(partlyDone.copy(part = PartEditor(7, mapOf(7 to "3000"))))

@Preview
@Composable
internal fun CollectPartPaymentErrorPreview() =
    Run(partlyDone.copy(part = PartEditor(7, mapOf(7 to "30a0"), errors = setOf(7))))

@Preview
@Composable
internal fun CollectMarkAllPreview() = Run(runState.copy(confirmMarkAll = true))

@Preview
@Composable
internal fun CollectReviewPreview() = Run(partlyDone.copy(stage = RunStage.REVIEW))

@Preview
@Composable
internal fun CollectReviewRejectedPreview() =
    Run(partlyDone.copy(stage = RunStage.REVIEW, rejection = "Loan 3 is closed"))

@Preview
@Composable
internal fun CollectSavedOnPhonePreview() =
    Run(partlyDone.copy(stage = RunStage.DONE, outcome = RunOutcome.SavedOnPhone))

@Preview
@Composable
internal fun CollectSentPreview() =
    Run(partlyDone.copy(stage = RunStage.DONE, outcome = RunOutcome.Sent(CollectionRunResult(posted = 3))))
