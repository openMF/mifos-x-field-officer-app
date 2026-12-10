/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.ui.run

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kpt.core.base.platform.LocalPdfManager
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.util.ShareUtils
import kpt.core.designsystem.component.state.RowLoadingShimmer
import kpt.core.designsystem.icon.AppIcons
import kpt.core.ui.components.AppProgressIndicatorOverlay
import kpt.feature.collectionsheet.generated.resources.Res
import kpt.feature.collectionsheet.generated.resources.feature_collect_absent
import kpt.feature.collectionsheet.generated.resources.feature_collect_attendance
import kpt.feature.collectionsheet.generated.resources.feature_collect_back
import kpt.feature.collectionsheet.generated.resources.feature_collect_cancel
import kpt.feature.collectionsheet.generated.resources.feature_collect_chip_paid
import kpt.feature.collectionsheet.generated.resources.feature_collect_chip_part
import kpt.feature.collectionsheet.generated.resources.feature_collect_collected_amount
import kpt.feature.collectionsheet.generated.resources.feature_collect_days_late
import kpt.feature.collectionsheet.generated.resources.feature_collect_filter_all
import kpt.feature.collectionsheet.generated.resources.feature_collect_filter_not_yet
import kpt.feature.collectionsheet.generated.resources.feature_collect_footer_none
import kpt.feature.collectionsheet.generated.resources.feature_collect_individual_place
import kpt.feature.collectionsheet.generated.resources.feature_collect_loan_due
import kpt.feature.collectionsheet.generated.resources.feature_collect_loan_due_late
import kpt.feature.collectionsheet.generated.resources.feature_collect_mark_all
import kpt.feature.collectionsheet.generated.resources.feature_collect_mark_all_body
import kpt.feature.collectionsheet.generated.resources.feature_collect_mark_all_title
import kpt.feature.collectionsheet.generated.resources.feature_collect_not_paid
import kpt.feature.collectionsheet.generated.resources.feature_collect_nothing_collected
import kpt.feature.collectionsheet.generated.resources.feature_collect_paid_in_full
import kpt.feature.collectionsheet.generated.resources.feature_collect_part
import kpt.feature.collectionsheet.generated.resources.feature_collect_part_of
import kpt.feature.collectionsheet.generated.resources.feature_collect_present
import kpt.feature.collectionsheet.generated.resources.feature_collect_retry
import kpt.feature.collectionsheet.generated.resources.feature_collect_review
import kpt.feature.collectionsheet.generated.resources.feature_collect_sheet_error
import kpt.feature.collectionsheet.ui.CollectTags
import kpt.feature.collectionsheet.ui.CollectType
import kpt.feature.collectionsheet.ui.FilterPills
import kpt.feature.collectionsheet.ui.Pill
import kpt.feature.collectionsheet.ui.Tone
import kpt.feature.collectionsheet.ui.ToneAvatar
import kpt.feature.collectionsheet.ui.container
import kpt.feature.collectionsheet.ui.ink
import kpt.feature.collectionsheet.ui.joined
import kpt.feature.collectionsheet.ui.onContainer
import kpt.feature.collectionsheet.ui.shortDate
import kpt.feature.collectionsheet.ui.today.Amount
import kpt.feature.collectionsheet.ui.today.PersonDue
import kpt.feature.collectionsheet.ui.today.amountsOf
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kpt.core.ui.generated.resources.Res as CoreUiRes

/** The widest the run grows; wider windows centre it. */
private val MAX_WIDTH = 720.dp

/**
 * One collection run: mark, review, save (FR-COL-02..07).
 *
 * @param onBack leave the run
 * @param args which run
 * @param onOpenDrafts open Sync & drafts (after a run was kept on the phone)
 */
@Composable
internal fun CollectionRunScreen(
    args: RunArgs,
    onBack: () -> Unit,
    onOpenDrafts: () -> Unit,
    modifier: Modifier = Modifier,
    // One view model per run: the tablet's pane swaps runs in place, so the key carries which one.
    viewModel: CollectionRunViewModel = koinViewModel(key = args.toString()) { parametersOf(args) },
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    // The receipt PDF is made here, where the app's PdfManager is provided; previews and tests pass their own.
    val pdf = LocalPdfManager.current
    val scope = rememberCoroutineScope()
    CollectionRunContent(state, viewModel::trySendAction, onBack, onOpenDrafts, modifier) { share ->
        scope.launch {
            // The brand mark a fork replaces in core/ui (app-profile branding) is the receipt's logo.
            val logo = runCatching { CoreUiRes.readBytes(BRAND_MARK) }.getOrNull()
            val document = share.receipt.document(share.labels, logo)
            // core-BASE's ShareUtils for the text fallback: the one MainActivity wires.
            val shared = runCatching { pdf.shareReceipt(document, share.receipt.reference) }.getOrDefault(false)
            if (!shared) ShareUtils.shareText(share.text)
        }
    }
}

private const val BRAND_MARK = "drawable/core_ui_brand_mark.png"

/** The run for [state]; stateless, so previews and UI tests drive it directly. */
@Composable
internal fun CollectionRunContent(
    state: CollectionRunState,
    onAction: (CollectionRunAction) -> Unit,
    onBack: () -> Unit,
    onOpenDrafts: () -> Unit,
    modifier: Modifier = Modifier,
    onShareReceipt: (ReceiptShare) -> Unit = {},
) {
    // Surface, not a background: it also sets the content colour, so text reads in light and dark.
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        // The run's footer bar spans the screen and sits under the gesture strip; everything else keeps the column.
        val bar = state.stage == RunStage.RUN && state.canSave && state.sheet is ScreenState.Content
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.widthIn(max = MAX_WIDTH).weight(1f).statusBarsPadding()
                    .then(if (bar) Modifier else Modifier.navigationBarsPadding()),
            ) {
                when (state.stage) {
                    RunStage.RUN -> Run(state, onAction, onBack)
                    RunStage.REVIEW -> CollectionReview(state, onAction)
                    RunStage.DONE -> CollectionDone(state, onBack, onOpenDrafts, onShareReceipt)
                }
            }
            if (bar) Footer(state) { onAction(CollectionRunAction.Review) }
        }
        if (state.saving) AppProgressIndicatorOverlay(Modifier.fillMaxSize())
    }
    state.part?.let { editor ->
        val person = state.people.firstOrNull { it.clientId == editor.clientId }
        val sheet = (state.sheet as? ScreenState.Content)?.data
        if (person != null && sheet != null) PartPaymentSheet(state, person, sheet, editor, onAction)
    }
    if (state.confirmMarkAll) MarkAllDialog(state, onAction)
}

/**
 * The run's title: the place at 22sp on one line (`Rampur Centre`), the day beneath it — "Individual clients · Thu 10
 * Dec" does not fit one line. Review and the end pass their own [title] and keep place and day beneath it.
 */
@Composable
internal fun RunTitle(
    state: CollectionRunState,
    onBack: () -> Unit,
    title: String? = null,
    actions: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp).heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                AppIcons.Back,
                contentDescription = stringResource(Res.string.feature_collect_back),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val day = shortDate(state.request.date)
        Column(Modifier.weight(1f).padding(start = 4.dp)) {
            Text(title ?: place(state), style = CollectType.day, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (title == null) day else "${place(state)} · $day",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        actions()
    }
}

@Composable
internal fun place(state: CollectionRunState): String =
    state.request.place.ifEmpty { stringResource(Res.string.feature_collect_individual_place) }

@Composable
private fun ColumnScope.Run(state: CollectionRunState, onAction: (CollectionRunAction) -> Unit, onBack: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    RunTitle(state, onBack = onBack) {
        if (state.canSave && state.unmarked.isNotEmpty()) {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(
                        AppIcons.MoreVert,
                        contentDescription = stringResource(Res.string.feature_collect_mark_all),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.feature_collect_mark_all)) },
                        onClick = {
                            menu = false
                            onAction(CollectionRunAction.AskMarkAll)
                        },
                        modifier = Modifier.testTag(CollectTags.MARK_ALL),
                    )
                }
            }
        }
    }
    when (val sheet = state.sheet) {
        ScreenState.Loading -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(LOADING_ROWS) { RowLoadingShimmer() }
        }
        is ScreenState.Content -> {
            FilterPills(
                entries = RunFilter.entries,
                selected = state.filter,
                label = { stringResource(it.label) },
                tag = { CollectTags.FILTER_PREFIX + it.name },
                onSelect = { onAction(CollectionRunAction.Filter(it)) },
                modifier = Modifier.padding(top = 8.dp),
            )
            val list = rememberLazyListState()
            val people = state.visiblePeople
            LaunchedEffect(state.focusClientId, people.size) {
                val at = people.indexOfFirst { it.clientId == state.focusClientId }
                if (at > 0) list.scrollToItem(at)
            }
            LazyColumn(
                state = list,
                modifier = Modifier.weight(1f).testTag(CollectTags.RUN),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(people, key = { it.clientId }) { p ->
                    PersonCard(
                        person = p,
                        mark = state.marks[p.clientId],
                        attendance = Attendance(state.attendance[p.clientId])
                            .takeIf { sheet.data.meeting && state.canAttend },
                        canMark = state.canSave,
                        onAction = onAction,
                    )
                }
            }
            // Without the save permission the run is read-only: amounts and status show, chips and Save are hidden.
            // Without the save permission the run is read-only: there is no footer (CollectionRunContent draws it).
        }
        else -> Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(Res.string.feature_collect_sheet_error), style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(onClick = onBack, shape = CircleShape) {
                Text(stringResource(Res.string.feature_collect_retry))
            }
        }
    }
}

private const val LOADING_ROWS = 5

private val RunFilter.label: StringResource
    get() = when (this) {
        RunFilter.ALL -> Res.string.feature_collect_filter_all
        RunFilter.NOT_YET -> Res.string.feature_collect_filter_not_yet
        RunFilter.PART -> Res.string.feature_collect_chip_part
        RunFilter.PAID -> Res.string.feature_collect_chip_paid
        RunFilter.NOT_PAID -> Res.string.feature_collect_not_paid
    }

/**
 * Attendance at a meeting, before and after it is taken.
 *
 * @property present true present, false absent, null not taken yet
 */
private data class Attendance(val present: Boolean?)

/** A card's tint: what was marked, else red when late, else the brand's light indigo. */
private fun tone(person: PersonDue, mark: Mark?): Tone = when (mark) {
    Mark.Paid -> Tone.GOOD
    is Mark.Part -> Tone.PART
    Mark.NotPaid -> Tone.LATE
    null -> if (person.daysLate != null) Tone.LATE else Tone.BRAND
}

/**
 * A person in the run: `rounded-3xl bg-surface-container-low p-4`. Initials, name, attendance at meetings, one line
 * per loan (the days-late pill after it), what was collected, and three chips — Paid in full / Part… / Not paid.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonCard(
    person: PersonDue,
    mark: Mark?,
    attendance: Attendance?,
    canMark: Boolean,
    onAction: (CollectionRunAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp)
            .testTag(CollectTags.RUN_PERSON_PREFIX + person.clientId),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToneAvatar(person.initials, tone(person, mark))
            Text(
                person.name,
                style = CollectType.emphasis,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (attendance != null) {
                AttendanceChip(attendance.present) {
                    onAction(CollectionRunAction.Attend(person.clientId, attendance.present != true))
                }
            }
        }
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            person.loans.forEachIndexed { i, l ->
                val amount = Amount(l.due, l.code).formatted()
                val text = if (person.daysLate != null) {
                    stringResource(Res.string.feature_collect_loan_due_late, l.product, amount)
                } else {
                    stringResource(Res.string.feature_collect_loan_due, l.product, amount)
                }
                // The days-late pill follows the first loan's line, and moves under it when the line is full.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text, style = CollectType.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val late = person.daysLate
                    if (late != null && i == 0) {
                        Pill(stringResource(Res.string.feature_collect_days_late, late), Tone.LATE, horizontal = 8.dp)
                    }
                }
            }
            when (mark) {
                Mark.Paid -> Collected(
                    stringResource(Res.string.feature_collect_collected_amount, person.due.joined()),
                    Tone.GOOD.ink,
                )
                is Mark.Part -> {
                    val got = person.loans.mapNotNull { l -> mark.amounts[l.loanId]?.let { Amount(it, l.code) } }
                    Collected(
                        stringResource(Res.string.feature_collect_part_of, got.amountsJoined(), person.due.joined()),
                        Tone.PART.ink,
                    )
                }
                else -> Unit
            }
        }
        if (canMark) MarkChips(person, mark, onAction)
    }
}

/** Paid in full / Part… / Not paid — one row of 48dp pills, 16dp under the loans. */
@Composable
private fun MarkChips(person: PersonDue, mark: Mark?, onAction: (CollectionRunAction) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MarkChip(
            Res.string.feature_collect_paid_in_full,
            selected = mark == Mark.Paid,
            tone = Tone.GOOD,
            tag = CollectTags.PAID_PREFIX + person.clientId,
            modifier = Modifier.weight(1f),
        ) { onAction(CollectionRunAction.Mark(person.clientId, Mark.Paid)) }
        MarkChip(
            Res.string.feature_collect_part,
            selected = mark is Mark.Part,
            tone = Tone.PART,
            tag = CollectTags.PART_PREFIX + person.clientId,
            modifier = Modifier.weight(1f),
        ) { onAction(CollectionRunAction.OpenPart(person.clientId)) }
        MarkChip(
            Res.string.feature_collect_not_paid,
            selected = mark == Mark.NotPaid,
            tone = Tone.LATE,
            tag = CollectTags.NOT_PAID_PREFIX + person.clientId,
            modifier = Modifier.weight(1f),
        ) { onAction(CollectionRunAction.Mark(person.clientId, Mark.NotPaid)) }
    }
}

private fun List<Amount>.amountsJoined(): String =
    groupBy { it.code }.map { (code, a) -> Amount(a.sumOf { it.value }, code) }.joined()

@Composable
private fun Collected(text: String, color: Color) {
    Text(text, style = CollectType.label, color = color, modifier = Modifier.padding(top = 2.dp))
}

/**
 * One of the three marks: an outlined pill (`border outline-variant`, 12sp / 600), filled with [tone]'s container and
 * a check once chosen.
 */
@Composable
private fun MarkChip(
    label: StringResource,
    selected: Boolean,
    tone: Tone,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val content = if (selected) tone.onContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.background(tone.container)
                } else {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                },
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(AppIcons.Check, contentDescription = null, Modifier.size(16.dp), tint = content)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            stringResource(label),
            style = CollectType.small,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Attendance, as a 40dp pill: "Attendance" outlined until taken, then Present (light indigo, check) or Absent (warm
 * grey). Tapping marks present, then toggles.
 */
@Composable
private fun AttendanceChip(present: Boolean?, onToggle: () -> Unit) {
    val (icon, label) = when (present) {
        null -> AppIcons.PersonOutline to Res.string.feature_collect_attendance
        true -> AppIcons.ApproveAccount to Res.string.feature_collect_present
        false -> AppIcons.PersonOff to Res.string.feature_collect_absent
    }
    val tone = if (present == true) Tone.BRAND else Tone.NEUTRAL
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .then(
                if (present == null) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                } else {
                    Modifier.background(tone.container)
                },
            )
            .selectable(selected = present == true, role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, Modifier.size(16.dp), tint = tone.onContainer)
        Spacer(Modifier.width(6.dp))
        Text(stringResource(label), style = CollectType.small, color = tone.onContainer, maxLines = 1)
    }
}

/**
 * The sticky footer: "Nothing collected yet", or "N of M collected · amounts" in green; and Review. Its background
 * runs edge to edge and under the gesture strip; its content keeps the run's column, so it lines up with the cards.
 */
@Composable
private fun Footer(state: CollectionRunState, onReview: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .navigationBarsPadding()
            .wrapContentWidth()
            .widthIn(max = MAX_WIDTH)
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(CollectTags.FOOTER),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val collected = state.collected
        if (collected.isEmpty()) {
            Text(
                stringResource(Res.string.feature_collect_nothing_collected),
                style = CollectType.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        } else {
            val count = stringResource(Res.string.feature_collect_footer_none, state.collectedCount, state.people.size)
            val money = Tone.GOOD.ink
            Text(
                buildAnnotatedString {
                    append("$count · ")
                    withStyle(SpanStyle(color = money)) { append(collected.joined()) }
                },
                style = CollectType.label,
                modifier = Modifier.weight(1f),
            )
        }
        Button(
            onClick = onReview,
            enabled = state.marks.isNotEmpty(),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag(CollectTags.REVIEW),
        ) { Text(stringResource(Res.string.feature_collect_review), style = CollectType.label) }
    }
}

/** "Mark N people as paid in full?" with the per-currency total — never a silent bulk mark. */
@Composable
private fun MarkAllDialog(state: CollectionRunState, onAction: (CollectionRunAction) -> Unit) {
    val left = state.unmarked
    AlertDialog(
        onDismissRequest = { onAction(CollectionRunAction.DismissMarkAll) },
        title = { Text(stringResource(Res.string.feature_collect_mark_all_title, left.size)) },
        text = {
            val total = left.flatMap { it.loans }.amountsOf().joined()
            Text(stringResource(Res.string.feature_collect_mark_all_body, total))
        },
        confirmButton = {
            Button(
                onClick = { onAction(CollectionRunAction.MarkAll) },
                shape = CircleShape,
                modifier = Modifier.testTag(CollectTags.MARK_ALL_CONFIRM),
            ) { Text(stringResource(Res.string.feature_collect_mark_all)) }
        },
        dismissButton = {
            TextButton(onClick = { onAction(CollectionRunAction.DismissMarkAll) }) {
                Text(stringResource(Res.string.feature_collect_cancel))
            }
        },
    )
}
