/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.offlinesync.sync

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.store.mutation.conflict.ConflictEntry
import kpt.core.designsystem.component.state.RowLoadingShimmer
import kpt.feature.offlinesync.generated.resources.Res
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_back
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_conflict_row
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_drafts_title
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_empty_body
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_empty_title
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_prune
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_review
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_section_attention
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_section_saved
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_section_sending
import kpt.feature.offlinesync.ui.relative
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

/** The widest the page grows; tablets and wide windows centre it (ui.yaml#layout.medium_expanded). */
private val MAX_WIDTH = 720.dp

/** Row skeletons while the outbox is first read. */
private const val SKELETON_ROWS = 3

/**
 * D6 · Sync & drafts: Needs attention (conflicts, then failed) · Sending · Saved on this phone, Clear old drafts at
 * the end; a screen-shaped shimmer while loading, "Nothing waiting" when empty.
 *
 * @param extras the app's readable title and Open for a change
 * @param onBack leave the screen
 * @param onOpenConflict open a conflict
 */
@Composable
internal fun SyncDraftsScreen(
    extras: (DraftRecord) -> ChangeRowExtras?,
    onBack: () -> Unit,
    onOpenConflict: (String) -> Unit,
    viewModel: SyncDraftsViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                SyncDraftsEvent.Back -> onBack()
                is SyncDraftsEvent.OpenConflict -> onOpenConflict(event.id)
            }
        }
    }
    SyncDraftsContent(state = state, extras = extras, onAction = viewModel::trySendAction)
    state.discardId?.let {
        DiscardDialog(
            onConfirm = { viewModel.trySendAction(SyncDraftsAction.ConfirmDiscard) },
            onCancel = { viewModel.trySendAction(SyncDraftsAction.CancelDiscard) },
        )
    }
}

/** The page body, stateless (previews and tests render it directly). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SyncDraftsContent(
    state: SyncDraftsState,
    extras: (DraftRecord) -> ChangeRowExtras?,
    onAction: (SyncDraftsAction) -> Unit,
    nowMs: Long = Clock.System.now().toEpochMilliseconds(),
) {
    Scaffold(
        modifier = Modifier.testTag(SyncTestTags.DRAFTS),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.feature_offlinesync_d6_drafts_title)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(SyncDraftsAction.Back) }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.feature_offlinesync_d6_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            val column = Modifier.widthIn(max = MAX_WIDTH).fillMaxWidth()
            when {
                state.loading -> DraftsLoading(column)
                state.empty -> DraftsEmpty(column)
                else -> LazyColumn(column.padding(horizontal = 16.dp)) {
                    draftSections(state, extras, nowMs, onAction)
                }
            }
        }
    }
}

private fun LazyListScope.draftSections(
    state: SyncDraftsState,
    extras: (DraftRecord) -> ChangeRowExtras?,
    nowMs: Long,
    onAction: (SyncDraftsAction) -> Unit,
) {
    val attention = state.conflicts.size + state.failed.size
    if (attention > 0) {
        item { SyncSectionHeader(stringResource(Res.string.feature_offlinesync_d6_section_attention, attention)) }
        items(state.conflicts, key = { "c-${it.id}" }) { conflict ->
            ConflictRow(conflict, nowMs) { onAction(SyncDraftsAction.OpenConflict(conflict.id)) }
        }
        changeRows(state.failed, state, extras, nowMs, onAction)
    }
    if (state.sending.isNotEmpty()) {
        item {
            SyncSectionHeader(stringResource(Res.string.feature_offlinesync_d6_section_sending, state.sending.size))
        }
        changeRows(state.sending, state, extras, nowMs, onAction)
    }
    if (state.saved.isNotEmpty()) {
        item { SyncSectionHeader(stringResource(Res.string.feature_offlinesync_d6_section_saved, state.saved.size)) }
        changeRows(state.saved, state, extras, nowMs, onAction)
    }
    item {
        Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
            TextButton(
                onClick = { onAction(SyncDraftsAction.ClearOld) },
                modifier = Modifier.testTag(SyncTestTags.PRUNE),
            ) { Text(stringResource(Res.string.feature_offlinesync_d6_prune)) }
        }
    }
}

private fun LazyListScope.changeRows(
    rows: List<DraftRecord>,
    state: SyncDraftsState,
    extras: (DraftRecord) -> ChangeRowExtras?,
    nowMs: Long,
    onAction: (SyncDraftsAction) -> Unit,
) {
    items(rows, key = { it.id }) { record ->
        Column {
            ChangeRow(
                record = record,
                extras = extras(record),
                online = state.online,
                nowMs = nowMs,
                onRetry = { onAction(SyncDraftsAction.Retry(record.id)) },
                onDiscard = { onAction(SyncDraftsAction.AskDiscard(record.id)) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** "<record> was also edited on the server", the time, Review (ui.yaml#conflict_row). */
@Composable
private fun ConflictRow(conflict: ConflictEntry, nowMs: Long, onReview: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(colors.tertiaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.SyncProblem, contentDescription = null, tint = colors.onTertiaryContainer)
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.feature_offlinesync_d6_conflict_row, conflict.recordName()),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                relative(conflict.recordedAtMs, nowMs),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        TextButton(onClick = onReview) { Text(stringResource(Res.string.feature_offlinesync_d6_review)) }
    }
}

/** The record a conflict is on: "Client · 42" from its entity and key. */
internal fun ConflictEntry.recordName(): String =
    "${entity.replaceFirstChar { it.uppercase() }.removeSuffix("s")} · $key"

@Composable
private fun DraftsLoading(modifier: Modifier = Modifier) {
    Column(modifier.testTag(SyncTestTags.DRAFTS_LOADING).padding(top = 8.dp)) {
        repeat(SKELETON_ROWS) { RowLoadingShimmer() }
    }
}

@Composable
private fun DraftsEmpty(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(72.dp).background(colors.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.CloudDone, contentDescription = null, tint = colors.onSecondaryContainer)
        }
        Text(stringResource(Res.string.feature_offlinesync_d6_empty_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(Res.string.feature_offlinesync_d6_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
