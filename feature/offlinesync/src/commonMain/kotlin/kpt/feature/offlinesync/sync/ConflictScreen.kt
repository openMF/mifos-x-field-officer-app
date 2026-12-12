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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.feature.offlinesync.generated.resources.Res
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_back
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_cancel
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_conflict_edited
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_conflict_gone
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_conflict_only_differ
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_conflict_title
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_keep_mine
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_no_connection
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_on_server
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_open_form
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_server_version
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_use_server
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_use_server_body
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_use_server_title
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_your_change
import kpt.feature.offlinesync.generated.resources.feature_offlinesync_d6_yours
import kpt.feature.offlinesync.ui.relative
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Clock

/** The widest the page grows (ui.yaml#layout.medium_expanded). */
private val MAX_WIDTH = 720.dp

/** From this width Yours and On the server sit side by side (ui.yaml#conflict_diff.layout). */
private val SIDE_BY_SIDE_FROM = 600.dp

/**
 * D6 · Changed on the server: the record and when it changed, only the fields that differ (Yours / On the server),
 * then Keep mine · Use server version · Open form.
 *
 * @param conflictId the conflict to show
 * @param onBack leave the screen (also after resolving)
 * @param onOpenForm open the conflict's form route
 */
@Composable
internal fun ConflictScreen(
    conflictId: String,
    onBack: () -> Unit,
    onOpenForm: (String) -> Unit,
    viewModel: ConflictViewModel = koinViewModel { parametersOf(conflictId) },
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                ConflictEvent.Back -> onBack()
                is ConflictEvent.OpenForm -> onOpenForm(event.route)
            }
        }
    }
    ConflictContent(state = state, onAction = viewModel::trySendAction)
    if (state.confirmUseServer) {
        AlertDialog(
            onDismissRequest = { viewModel.trySendAction(ConflictAction.CancelUseServer) },
            title = { Text(stringResource(Res.string.feature_offlinesync_d6_use_server_title)) },
            text = { Text(stringResource(Res.string.feature_offlinesync_d6_use_server_body)) },
            confirmButton = {
                TextButton(onClick = { viewModel.trySendAction(ConflictAction.ConfirmUseServer) }) {
                    Text(stringResource(Res.string.feature_offlinesync_d6_use_server))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.trySendAction(ConflictAction.CancelUseServer) }) {
                    Text(stringResource(Res.string.feature_offlinesync_d6_cancel))
                }
            },
        )
    }
}

/** The page body, stateless (previews and tests render it directly). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConflictContent(
    state: ConflictState,
    onAction: (ConflictAction) -> Unit,
    nowMs: Long = Clock.System.now().toEpochMilliseconds(),
) {
    Scaffold(
        modifier = Modifier.testTag(SyncTestTags.CONFLICT),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.feature_offlinesync_d6_conflict_title)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(ConflictAction.Back) }) {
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
            val entry = state.entry
            when {
                state.loading -> Unit
                entry == null -> Text(
                    stringResource(Res.string.feature_offlinesync_d6_conflict_gone),
                    modifier = column.padding(24.dp),
                )
                else -> Column(
                    column.verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RecordCard(entry.recordName(), relative(entry.recordedAtMs, nowMs))
                    state.diff?.let { DiffBody(it) }
                    ConflictButtons(state, hasForm = entry.formRoute != null, onAction = onAction)
                }
            }
        }
    }
}

@Composable
private fun RecordCard(name: String, editedAgo: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surfaceContainer).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(colors.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Person, contentDescription = null, tint = colors.onSecondaryContainer) }
        Column {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(Res.string.feature_offlinesync_d6_conflict_edited, editedAgo),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** Field cards for a field diff; two summaries otherwise (ui.yaml#conflict_diff). */
@Composable
private fun DiffBody(diff: ConflictDiff) {
    Column(Modifier.testTag(SyncTestTags.CONFLICT_DIFF), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (diff) {
            is ConflictDiff.Fields -> {
                Text(
                    stringResource(Res.string.feature_offlinesync_d6_conflict_only_differ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                diff.fields.forEach { field ->
                    FieldCard(field.label) {
                        ValuePair(
                            mine = Res.string.feature_offlinesync_d6_yours to field.mine,
                            server = Res.string.feature_offlinesync_d6_on_server to field.server,
                        )
                    }
                }
            }
            is ConflictDiff.Summary -> FieldCard(null) {
                ValuePair(
                    mine = Res.string.feature_offlinesync_d6_your_change to diff.mine,
                    server = Res.string.feature_offlinesync_d6_server_version to diff.server,
                )
            }
        }
    }
}

@Composable
private fun FieldCard(label: String?, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        label?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
        content()
    }
}

/** Yours (indigo accent) and On the server (neutral accent): stacked on phones, side by side from 600dp. */
@Composable
private fun ValuePair(mine: Pair<StringResource, String>, server: Pair<StringResource, String>) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= SIDE_BY_SIDE_FROM) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AccentValue(mine.first, mine.second, colors.primary, Modifier.weight(1f))
                AccentValue(server.first, server.second, colors.outline, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentValue(mine.first, mine.second, colors.primary)
                AccentValue(server.first, server.second, colors.outline)
            }
        }
    }
}

@Composable
private fun AccentValue(label: StringResource, value: String, accent: Color, modifier: Modifier = Modifier) {
    Row(modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(accent))
        Column(Modifier.padding(start = 12.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = accent)
            Text(value.ifEmpty { "—" }, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ConflictButtons(state: ConflictState, hasForm: Boolean, onAction: (ConflictAction) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { onAction(ConflictAction.KeepMine) },
            enabled = state.online,
            modifier = Modifier.fillMaxWidth().testTag(SyncTestTags.KEEP_MINE),
        ) { Text(stringResource(Res.string.feature_offlinesync_d6_keep_mine)) }
        if (!state.online) {
            Text(
                stringResource(Res.string.feature_offlinesync_d6_no_connection),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        OutlinedButton(
            onClick = { onAction(ConflictAction.AskUseServer) },
            modifier = Modifier.fillMaxWidth().testTag(SyncTestTags.USE_SERVER),
        ) { Text(stringResource(Res.string.feature_offlinesync_d6_use_server)) }
        if (hasForm) {
            TextButton(
                onClick = { onAction(ConflictAction.OpenForm) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(stringResource(Res.string.feature_offlinesync_d6_open_form)) }
        }
    }
}
