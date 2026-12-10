/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.component.state.RowLoadingShimmer
import kpt.core.designsystem.icon.AppIcons
import kpt.feature.collectionsheet.generated.resources.Res
import kpt.feature.collectionsheet.generated.resources.feature_collect_back
import kpt.feature.collectionsheet.generated.resources.feature_collect_change_scope
import kpt.feature.collectionsheet.generated.resources.feature_collect_close_search
import kpt.feature.collectionsheet.generated.resources.feature_collect_collect_all
import kpt.feature.collectionsheet.generated.resources.feature_collect_continue
import kpt.feature.collectionsheet.generated.resources.feature_collect_count_of
import kpt.feature.collectionsheet.generated.resources.feature_collect_days_late
import kpt.feature.collectionsheet.generated.resources.feature_collect_due
import kpt.feature.collectionsheet.generated.resources.feature_collect_filter
import kpt.feature.collectionsheet.generated.resources.feature_collect_filter_all
import kpt.feature.collectionsheet.generated.resources.feature_collect_filter_not_yet
import kpt.feature.collectionsheet.generated.resources.feature_collect_filter_overdue
import kpt.feature.collectionsheet.generated.resources.feature_collect_filter_partly
import kpt.feature.collectionsheet.generated.resources.feature_collect_individual_due
import kpt.feature.collectionsheet.generated.resources.feature_collect_loans_many
import kpt.feature.collectionsheet.generated.resources.feature_collect_loans_one
import kpt.feature.collectionsheet.generated.resources.feature_collect_meetings_today
import kpt.feature.collectionsheet.generated.resources.feature_collect_members
import kpt.feature.collectionsheet.generated.resources.feature_collect_not_paid
import kpt.feature.collectionsheet.generated.resources.feature_collect_nothing_body
import kpt.feature.collectionsheet.generated.resources.feature_collect_nothing_title
import kpt.feature.collectionsheet.generated.resources.feature_collect_offline
import kpt.feature.collectionsheet.generated.resources.feature_collect_part_of
import kpt.feature.collectionsheet.generated.resources.feature_collect_retry
import kpt.feature.collectionsheet.generated.resources.feature_collect_search
import kpt.feature.collectionsheet.generated.resources.feature_collect_search_hint
import kpt.feature.collectionsheet.generated.resources.feature_collect_sheet_error
import kpt.feature.collectionsheet.generated.resources.feature_collect_start
import kpt.feature.collectionsheet.generated.resources.feature_collect_status_collected
import kpt.feature.collectionsheet.generated.resources.feature_collect_status_not_yet
import kpt.feature.collectionsheet.generated.resources.feature_collect_status_partly
import kpt.feature.collectionsheet.generated.resources.feature_collect_title
import kpt.feature.collectionsheet.generated.resources.feature_collect_visited
import kpt.feature.collectionsheet.navigation.individualRun
import kpt.feature.collectionsheet.navigation.meetingRun
import kpt.feature.collectionsheet.ui.CardPill
import kpt.feature.collectionsheet.ui.CollectTags
import kpt.feature.collectionsheet.ui.CollectType
import kpt.feature.collectionsheet.ui.FilterPills
import kpt.feature.collectionsheet.ui.OfflineLine
import kpt.feature.collectionsheet.ui.Pill
import kpt.feature.collectionsheet.ui.Tone
import kpt.feature.collectionsheet.ui.ToneAvatar
import kpt.feature.collectionsheet.ui.VisitedBar
import kpt.feature.collectionsheet.ui.ink
import kpt.feature.collectionsheet.ui.joined
import kpt.feature.collectionsheet.ui.run.RunArgs
import kpt.feature.collectionsheet.ui.shortDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The widest the Today list grows; wider windows centre it (tablet and wide keep it readable). */
private val MAX_WIDTH = 720.dp

/**
 * Collect's start: today's meetings and the individual clients due (FR-COL-01). A run opens as its own screen at every
 * width; tablets and wide windows get the app's adaptive shell (rail / drawer, centred column).
 *
 * @param onBack leave Today when it was pushed (from Home); null as the Collect tab's start
 * @param onOpenRun open a run
 */
@Composable
internal fun CollectTodayScreen(
    onBack: (() -> Unit)?,
    onOpenRun: (RunArgs) -> Unit,
    viewModel: CollectTodayViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    CollectTodayContent(
        state = state,
        onBack = onBack,
        onAction = viewModel::trySendAction,
        onStartMeeting = { stop -> state.scope?.let { onOpenRun(meetingRun(it, stop)) } },
        onCollectIndividuals = { client -> state.scope?.let { onOpenRun(individualRun(it, client)) } },
    )
}

/** The Today list for [state]; stateless, so previews and UI tests drive it directly. */
@Composable
internal fun CollectTodayContent(
    state: CollectTodayState,
    onAction: (CollectTodayAction) -> Unit,
    onStartMeeting: (MeetingStop) -> Unit,
    onCollectIndividuals: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    // Surface, not a background: it also sets the content colour, so text reads in light and dark.
    Surface(modifier.fillMaxSize().testTag(CollectTags.TODAY), color = MaterialTheme.colorScheme.surface) {
        Box(contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = MAX_WIDTH).fillMaxSize().statusBarsPadding()) {
                Header(state, onBack, onAction)
                when (val today = state.today) {
                    null, ScreenState.Loading -> Loading()
                    is ScreenState.Content -> TodayList(
                        view = today.data,
                        offline = today.freshnessSignal.lastError != null,
                        state = state,
                        onAction = onAction,
                        onStartMeeting = onStartMeeting,
                        onCollectIndividuals = onCollectIndividuals,
                    )
                    ScreenState.Empty -> Nothing(state.scope?.date, state.officeWide, onAction)
                    else -> SheetError(onRetry = { onAction(CollectTodayAction.Refresh) })
                }
            }
        }
    }
    state.scopeEditor?.let { ScopeSheet(it, onAction) }
}

/** Title with search and (office-wide users) the scope filter; while searching, the search field instead. */
@Composable
private fun Header(state: CollectTodayState, onBack: (() -> Unit)?, onAction: (CollectTodayAction) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = if (onBack == null) 16.dp else 4.dp, end = 4.dp, top = 12.dp)
            .heightIn(min = 56.dp),
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(AppIcons.Back, contentDescription = stringResource(Res.string.feature_collect_back))
            }
        }
        val query = state.query
        if (query != null) {
            OutlinedTextField(
                value = query,
                onValueChange = { onAction(CollectTodayAction.Search(it)) },
                placeholder = { Text(stringResource(Res.string.feature_collect_search_hint)) },
                singleLine = true,
                shape = CircleShape,
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { onAction(CollectTodayAction.Search(null)) }) {
                        Icon(AppIcons.Close, stringResource(Res.string.feature_collect_close_search))
                    }
                },
                modifier = Modifier.weight(1f).padding(end = 12.dp).testTag(CollectTags.SEARCH_FIELD),
            )
            return@Row
        }
        Text(
            text = stringResource(Res.string.feature_collect_title),
            style = CollectType.title,
            modifier = Modifier.weight(1f),
        )
        if (state.today is ScreenState.Content) {
            IconButton(
                onClick = { onAction(CollectTodayAction.Search("")) },
                modifier = Modifier.testTag(CollectTags.SEARCH),
            ) {
                Icon(
                    AppIcons.Search,
                    stringResource(Res.string.feature_collect_search),
                    Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // Whose collections and which day: only for users who see the whole office.
        if (state.officeWide && state.scope != null) {
            IconButton(
                onClick = { onAction(CollectTodayAction.OpenScope) },
                modifier = Modifier.testTag(CollectTags.SCOPE),
            ) {
                Icon(
                    AppIcons.FilterList,
                    stringResource(Res.string.feature_collect_filter),
                    Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Loading() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(LOADING_ROWS) { RowLoadingShimmer() }
    }
}

private const val LOADING_ROWS = 6

@Composable
private fun TodayList(
    view: TodayView,
    offline: Boolean,
    state: CollectTodayState,
    onAction: (CollectTodayAction) -> Unit,
    onStartMeeting: (MeetingStop) -> Unit,
    onCollectIndividuals: (Int?) -> Unit,
) {
    if (view.meetings.isEmpty() && view.people.isEmpty()) {
        Nothing(view.date, state.officeWide, onAction)
        return
    }
    val people = state.visiblePeople(view)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        if (offline) {
            item {
                OfflineLine(
                    stringResource(Res.string.feature_collect_offline),
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).testTag(CollectTags.TODAY_OFFLINE),
                )
            }
        }
        item { Summary(view) }
        item {
            FilterPills(
                entries = TodayFilter.entries,
                selected = state.filter,
                label = { stringResource(it.label) },
                tag = { CollectTags.FILTER_PREFIX + it.name },
                onSelect = { onAction(CollectTodayAction.Filter(it)) },
                modifier = Modifier.padding(top = 24.dp),
            )
        }
        if (view.meetings.isNotEmpty()) {
            item { SectionTitle(stringResource(Res.string.feature_collect_meetings_today)) }
            items(view.meetings, key = { "m${it.centreId}" }) {
                MeetingCard(it, onStart = { onStartMeeting(it) }, Modifier.padding(top = 12.dp))
            }
        }
        if (view.people.isNotEmpty()) {
            item {
                SectionTitle(
                    stringResource(Res.string.feature_collect_individual_due, view.people.size),
                    Modifier.padding(bottom = 6.dp),
                )
            }
            items(people, key = { "p${it.clientId}" }) { p ->
                PersonRow(p, onClick = { onCollectIndividuals(p.clientId) })
            }
            item {
                Button(
                    onClick = { onCollectIndividuals(null) },
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp)
                        .heightIn(min = 48.dp).testTag(CollectTags.COLLECT_ALL),
                    shape = CircleShape,
                ) { Text(stringResource(Res.string.feature_collect_collect_all), style = CollectType.label) }
            }
        }
    }
}

/** "Thu 10 Dec   MX$… due", then the visited bar and "4 of 30 visited". */
@Composable
private fun Summary(view: TodayView) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(shortDate(view.date), style = CollectType.day)
            if (view.due.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.feature_collect_due, view.due.joined()),
                    style = CollectType.emphasis,
                    color = MaterialTheme.colorScheme.tertiary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f).padding(start = 12.dp).testTag(CollectTags.TODAY_DUE),
                )
            }
        }
        VisitedBar(view.visited, view.total, Modifier.padding(top = 10.dp).testTag(CollectTags.VISITED))
        Text(
            stringResource(Res.string.feature_collect_visited, view.visited, view.total),
            style = CollectType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

private val TodayFilter.label: StringResource
    get() = when (this) {
        TodayFilter.ALL -> Res.string.feature_collect_filter_all
        TodayFilter.NOT_YET -> Res.string.feature_collect_filter_not_yet
        TodayFilter.PARTLY -> Res.string.feature_collect_filter_partly
        TodayFilter.OVERDUE -> Res.string.feature_collect_filter_overdue
    }

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = CollectType.label,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp),
    )
}

/**
 * A meeting card: `rounded-3xl bg-surface-container-low p-5` — name · time with its status pill, members, the amount
 * due, and Start (or Continue once someone was visited).
 */
@Composable
private fun MeetingCard(stop: MeetingStop, onStart: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(20.dp)
            .testTag(CollectTags.MEETING_PREFIX + stop.centreId),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(listOfNotNull(stop.name, stop.time).joinToString(" · "), style = CollectType.emphasis)
                stop.members?.let {
                    Text(
                        stringResource(Res.string.feature_collect_members, it),
                        style = CollectType.body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            val members = stop.members
            if (stop.visited > 0 && members != null) {
                CardPill(stringResource(Res.string.feature_collect_count_of, stop.visited, members), Tone.PART)
            } else {
                CardPill(stringResource(Res.string.feature_collect_status_not_yet), Tone.NEUTRAL)
            }
        }
        if (stop.due.isNotEmpty()) {
            Text(
                stringResource(Res.string.feature_collect_due, stop.due.joined()),
                style = CollectType.emphasis,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(top = 14.dp),
            )
        }
        val started = stop.visited > 0
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp).heightIn(min = 48.dp)
                .testTag(CollectTags.START_PREFIX + stop.centreId),
            shape = CircleShape,
            colors = if (started) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                ButtonDefaults.buttonColors()
            },
        ) {
            Text(
                stringResource(if (started) Res.string.feature_collect_continue else Res.string.feature_collect_start),
                style = CollectType.label,
            )
        }
    }
}

/** How a person's row is tinted: avatar, amount and pill all follow the visit (late when not visited yet). */
private val PersonDue.tone: Tone
    get() = when (visit) {
        Visit.COLLECTED -> Tone.GOOD
        Visit.PARTLY -> Tone.PART
        Visit.NOT_PAID -> Tone.LATE
        Visit.NOT_YET -> if (daysLate != null) Tone.LATE else Tone.NEUTRAL
    }

/**
 * A person due: initials tinted by how they stand, name, loans · a days-late pill, the amount (collected, "₹3,000 of
 * ₹4,000", or due) and the status pill. Tapping opens the run at them.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonRow(person: PersonDue, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .testTag(CollectTags.PERSON_PREFIX + person.clientId),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ToneAvatar(person.initials, person.tone)
        Column(Modifier.weight(1f)) {
            Text(person.name, style = CollectType.emphasis, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // The days-late pill drops under "1 loan ·" when a wide amount leaves no room — never clipped.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                val loans = loansLabel(person.loans.size)
                Text(
                    if (person.daysLate != null) "$loans ·" else loans,
                    style = CollectType.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                person.daysLate?.let {
                    Pill(stringResource(Res.string.feature_collect_days_late, it), Tone.LATE, horizontal = 8.dp)
                }
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val ink = (if (person.visit == Visit.NOT_YET && person.daysLate == null) Tone.PART else person.tone).ink
            // One currency per line: amounts are never added, and a second currency must not squeeze the name.
            amountLines(person).forEach { line ->
                Text(line, style = CollectType.emphasis, color = ink, maxLines = 1)
            }
            when (person.visit) {
                Visit.COLLECTED -> Pill(stringResource(Res.string.feature_collect_status_collected), Tone.GOOD)
                Visit.PARTLY -> Pill(stringResource(Res.string.feature_collect_status_partly), Tone.PART)
                Visit.NOT_PAID -> Pill(stringResource(Res.string.feature_collect_not_paid), Tone.LATE)
                Visit.NOT_YET -> Pill(stringResource(Res.string.feature_collect_status_not_yet), Tone.NEUTRAL)
            }
        }
    }
}

/** What the row's amount says, per currency: collected, collected of due (partly), or due. */
@Composable
private fun amountLines(person: PersonDue): List<String> = when (person.visit) {
    Visit.COLLECTED -> person.collected.map { it.formatted() }
    Visit.PARTLY -> person.due.map { due ->
        val got = person.collected.firstOrNull { it.code == due.code } ?: Amount(0.0, due.code)
        stringResource(Res.string.feature_collect_part_of, got.formatted(), due.formatted())
    }
    else -> person.due.map { it.formatted() }
}

@Composable
internal fun loansLabel(count: Int): String = if (count == 1) {
    stringResource(Res.string.feature_collect_loans_one)
} else {
    stringResource(Res.string.feature_collect_loans_many, count)
}

@Composable
private fun Nothing(date: String?, canChangeScope: Boolean, onAction: (CollectTodayAction) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).testTag(CollectTags.TODAY_EMPTY),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        date?.let { Text(shortDate(it), style = MaterialTheme.typography.titleLarge) }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(Res.string.feature_collect_nothing_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(Res.string.feature_collect_nothing_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Office-wide users can look at another office, officer or day; an officer's own book has nothing to change.
        if (canChangeScope) {
            OutlinedButton(
                onClick = { onAction(CollectTodayAction.OpenScope) },
                shape = CircleShape,
                modifier = Modifier.padding(top = 16.dp).testTag(CollectTags.CHANGE_SCOPE),
            ) { Text(stringResource(Res.string.feature_collect_change_scope)) }
        }
    }
}

@Composable
private fun SheetError(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).testTag(CollectTags.TODAY_ERROR),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(Res.string.feature_collect_sheet_error), style = MaterialTheme.typography.bodyLarge)
        OutlinedButton(onClick = onRetry, shape = CircleShape) {
            Text(stringResource(Res.string.feature_collect_retry))
        }
    }
}
