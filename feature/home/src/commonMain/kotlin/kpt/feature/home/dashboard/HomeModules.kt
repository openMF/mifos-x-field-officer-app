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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kpt.core.designsystem.theme.LocalFinanceColors
import kpt.core.model.center.GeoPoint
import kpt.core.model.recent.RecentKind
import kpt.core.model.recent.RecentRecord
import kpt.core.model.search.SearchType
import kpt.core.model.utils.shortDate
import kpt.core.ui.util.rememberLastKnownLocation
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_d4_act_activate_clients
import kpt.feature.home.generated.resources.feature_home_d4_act_add_note
import kpt.feature.home.generated.resources.feature_home_d4_act_approve_loans
import kpt.feature.home.generated.resources.feature_home_d4_act_collect
import kpt.feature.home.generated.resources.feature_home_d4_act_deposit
import kpt.feature.home.generated.resources.feature_home_d4_act_disburse
import kpt.feature.home.generated.resources.feature_home_d4_act_loan_application
import kpt.feature.home.generated.resources.feature_home_d4_act_new_client
import kpt.feature.home.generated.resources.feature_home_d4_act_open_savings
import kpt.feature.home.generated.resources.feature_home_d4_act_repayment
import kpt.feature.home.generated.resources.feature_home_d4_act_reports
import kpt.feature.home.generated.resources.feature_home_d4_act_upload_document
import kpt.feature.home.generated.resources.feature_home_d4_all_caught_up
import kpt.feature.home.generated.resources.feature_home_d4_cd_directions
import kpt.feature.home.generated.resources.feature_home_d4_chip_activation
import kpt.feature.home.generated.resources.feature_home_d4_chip_pending
import kpt.feature.home.generated.resources.feature_home_d4_clients
import kpt.feature.home.generated.resources.feature_home_d4_days_waited
import kpt.feature.home.generated.resources.feature_home_d4_directions
import kpt.feature.home.generated.resources.feature_home_d4_distance_km
import kpt.feature.home.generated.resources.feature_home_d4_documents_missing
import kpt.feature.home.generated.resources.feature_home_d4_documents_missing_meta
import kpt.feature.home.generated.resources.feature_home_d4_error_body
import kpt.feature.home.generated.resources.feature_home_d4_error_title
import kpt.feature.home.generated.resources.feature_home_d4_find_a_client
import kpt.feature.home.generated.resources.feature_home_d4_loans
import kpt.feature.home.generated.resources.feature_home_d4_more
import kpt.feature.home.generated.resources.feature_home_d4_needs_attention
import kpt.feature.home.generated.resources.feature_home_d4_needs_network
import kpt.feature.home.generated.resources.feature_home_d4_next_stop
import kpt.feature.home.generated.resources.feature_home_d4_next_stop_title
import kpt.feature.home.generated.resources.feature_home_d4_no_meetings
import kpt.feature.home.generated.resources.feature_home_d4_no_meetings_soon
import kpt.feature.home.generated.resources.feature_home_d4_overdue_followups
import kpt.feature.home.generated.resources.feature_home_d4_recent_clients
import kpt.feature.home.generated.resources.feature_home_d4_repayments_due_today
import kpt.feature.home.generated.resources.feature_home_d4_retry
import kpt.feature.home.generated.resources.feature_home_d4_start_collection
import kpt.feature.home.generated.resources.feature_home_d4_submission_client
import kpt.feature.home.generated.resources.feature_home_d4_submission_client_meta
import kpt.feature.home.generated.resources.feature_home_d4_submission_loan
import kpt.feature.home.generated.resources.feature_home_d4_submission_loan_meta
import kpt.feature.home.generated.resources.feature_home_d4_waited
import kpt.feature.home.generated.resources.feature_home_d4_waited_today
import kpt.feature.home.generated.resources.feature_home_d4_waiting_for_approval
import kpt.feature.home.generated.resources.feature_home_d4_your_actions
import kpt.feature.home.generated.resources.feature_home_d4_your_reports
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** Your actions shows at most this many; More opens the rest (ui.yaml#your_actions.max_items). */
private const val MAX_ACTIONS = 8
private const val ACTION_COLUMNS = 4
private const val RECENT_COLUMNS = 5

/** Fineract loan status codes: submitted (waiting for approval) and approved (waiting for disbursal). */
internal const val LOAN_SUBMITTED = 100
internal const val LOAN_APPROVED = 200

/**
 * Next stop (ui.yaml#next_stop_card): `rounded-lg bg-light-surface-container-low p-5 gap-4` — label-md "Next stop",
 * title-md "centre · time", the amount due in the due colour · clients, and a full-width Start collection pill.
 * Distance, travel time, the map and Directions need a location source and are hidden without one (gap 2).
 */
@Composable
internal fun NextStopCard(
    stop: NextStop.Meeting,
    onStart: (() -> Unit)?,
    modifier: Modifier = Modifier,
    here: GeoPoint? = rememberLastKnownLocation(),
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val directions: (() -> Unit)? = stop.place?.let { place ->
        { runCatching { uriHandler.openUri(place.directionsUrl()) } }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedLg)
            .background(colors.surfaceContainerLow)
            .padding(20.dp)
            .testTag(HomeTags.NEXT_STOP),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(Res.string.feature_home_d4_next_stop),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                )
                Text(
                    text = stop.time?.let { stringResource(Res.string.feature_home_d4_next_stop_title, stop.name, it) }
                        ?: stop.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                // Straight-line distance from the phone's last fix; no travel time without a routing service.
                val km = stop.place?.let { place -> here?.distanceKmTo(place) }
                if (km != null) {
                    Text(
                        stringResource(Res.string.feature_home_d4_distance_km, km.oneDecimal()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            if (directions != null) RouteThumbnail(stop.name, directions)
        }
        if (stop.due.isNotEmpty()) DueLine(stop.due, stop.clients)
        if (onStart != null || directions != null) {
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onStart != null) {
                    Button(
                        onClick = onStart,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag(HomeTags.START_COLLECTION),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                    ) {
                        Text(
                            stringResource(Res.string.feature_home_d4_start_collection),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                if (directions != null) {
                    FilledTonalButton(
                        onClick = directions,
                        modifier = Modifier.heightIn(min = 48.dp).testTag(HomeTags.DIRECTIONS)
                            .then(if (onStart == null) Modifier.weight(1f) else Modifier),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer,
                        ),
                    ) {
                        Text(
                            stringResource(Res.string.feature_home_d4_directions),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The frame's small route thumbnail (`w-20 h-20 rounded-md`): a drawn street plan with the route and the centre's
 * pin — an illustration, not a map tile, so it needs no map service. Opens Directions, like the button.
 */
@Composable
private fun RouteThumbnail(centre: String, onClick: () -> Unit) {
    val route = MaterialTheme.colorScheme.primary
    val pin = LocalFinanceColors.current.urgencyToday
    val label = stringResource(Res.string.feature_home_d4_cd_directions, centre)
    Canvas(
        Modifier
            .size(80.dp)
            .clip(RoundedMd)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag(HomeTags.MAP_THUMBNAIL),
    ) {
        // The SVG's 120×120 viewBox, scaled to the tile.
        val u = size.width / 120f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        drawRect(Color(0xFFEFECE4))
        drawPath(
            Path().apply {
                moveTo(0f, 0f)
                lineTo(48 * u, 0f)
                lineTo(40 * u, 44 * u)
                lineTo(0f, 38 * u)
                close()
            },
            Color(0xFFE1EAD8),
        )
        drawPath(
            Path().apply {
                moveTo(74 * u, 64 * u)
                lineTo(120 * u, 56 * u)
                lineTo(120 * u, 120 * u)
                lineTo(68 * u, 120 * u)
                close()
            },
            Color(0xFFE1EAD8),
        )
        drawLine(Color(0xFFFAF8F5), p(0f, 62f), p(120f, 42f), strokeWidth = 5 * u)
        drawLine(Color(0xFFFAF8F5), p(48f, 0f), p(62f, 120f), strokeWidth = 4 * u)
        val casing = Path().apply {
            moveTo(12 * u, 110 * u)
            quadraticTo(48 * u, 74 * u, 86 * u, 28 * u)
        }
        drawPath(casing, Color.White, style = Stroke(width = 8 * u, cap = StrokeCap.Round))
        val line = Path().apply {
            moveTo(22 * u, 98 * u)
            quadraticTo(52 * u, 70 * u, 80 * u, 34 * u)
        }
        drawPath(line, route, style = Stroke(width = 4 * u, cap = StrokeCap.Round))
        drawCircle(route, radius = 5 * u, center = p(22f, 98f))
        drawCircle(Color.White, radius = 2.5f * u, center = p(22f, 98f))
        val marker = Path().apply {
            moveTo(80 * u, 14 * u)
            cubicTo(72.8f * u, 14 * u, 67 * u, 19.8f * u, 67 * u, 27 * u)
            cubicTo(67 * u, 36.5f * u, 80 * u, 48 * u, 80 * u, 48 * u)
            cubicTo(80 * u, 48 * u, 93 * u, 36.5f * u, 93 * u, 27 * u)
            cubicTo(93 * u, 19.8f * u, 87.2f * u, 14 * u, 80 * u, 14 * u)
            close()
        }
        drawPath(marker, pin)
        drawCircle(Color.White, radius = 4.5f * u, center = p(80f, 26.5f))
    }
}

/** 2.94 → "2.9"; never scientific, never locale-grouped. */
internal fun Double.oneDecimal(): String {
    val tenths = (this * 10).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}

@Composable
private fun DueLine(due: List<Money>, clients: Int?) {
    val dueColor = LocalFinanceColors.current.urgencyToday
    val body = MaterialTheme.typography.bodyMedium
    val variant = MaterialTheme.colorScheme.onSurfaceVariant
    val clientsText = clients?.let { pluralStringResource(Res.plurals.feature_home_d4_clients, it, it) }
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = dueColor)) { append(due.format()) }
            if (clientsText != null) {
                withStyle(SpanStyle(color = variant, fontSize = body.fontSize, fontWeight = body.fontWeight)) {
                    append(" · $clientsText")
                }
            }
        },
        style = MaterialTheme.typography.titleMedium,
    )
}

/** No meeting today (state no_meetings): `px-4 min-h-[52px] rounded-md bg-light-surface-container-low`, event icon. */
@Composable
internal fun NoMeetingsRow(nextMeeting: String?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedMd)
            .background(colors.surfaceContainerLow)
            .padding(horizontal = 16.dp)
            .testTag(HomeTags.NO_MEETINGS),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Event, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(
            text = nextMeeting?.let { stringResource(Res.string.feature_home_d4_no_meetings, shortDate(it)) }
                ?: stringResource(Res.string.feature_home_d4_no_meetings_soon),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Your actions (ui.yaml#your_actions): `grid grid-cols-4 gap-x-2 gap-y-4` of round tonal buttons, More at the end. */
@Composable
internal fun YourActions(
    actions: List<HomeQuickAction>,
    onAction: (HomeQuickAction) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.testTag(HomeTags.YOUR_ACTIONS), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = stringResource(Res.string.feature_home_d4_your_actions),
            link = stringResource(Res.string.feature_home_d4_more),
            onLink = onMore,
            linkTag = HomeTags.ACTIONS_MORE,
        )
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            actions.take(MAX_ACTIONS).chunked(ACTION_COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { action ->
                        RoundAction(
                            icon = action.icon,
                            label = stringResource(action.label),
                            highlighted = action == actions.first(),
                            onClick = { onAction(action) },
                            modifier = Modifier.weight(1f).testTag(HomeTags.action(action.name)),
                        )
                    }
                    repeat(ACTION_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

internal val HomeQuickAction.icon: ImageVector
    get() = when (this) {
        HomeQuickAction.COLLECT -> Icons.Outlined.Payments
        HomeQuickAction.REPAYMENT -> Icons.Outlined.CurrencyRupee
        HomeQuickAction.DEPOSIT -> Icons.Outlined.Savings
        HomeQuickAction.NEW_CLIENT -> Icons.Outlined.PersonAdd
        HomeQuickAction.LOAN_APPLICATION -> Icons.Outlined.RequestQuote
        HomeQuickAction.OPEN_SAVINGS -> Icons.Outlined.AccountBalanceWallet
        HomeQuickAction.ADD_NOTE -> Icons.Outlined.EditNote
        HomeQuickAction.UPLOAD_DOCUMENT -> Icons.Outlined.UploadFile
        HomeQuickAction.APPROVE_LOANS -> Icons.Outlined.FactCheck
        HomeQuickAction.ACTIVATE_CLIENTS -> Icons.Outlined.HowToReg
        HomeQuickAction.DISBURSE -> Icons.AutoMirrored.Outlined.Send
        HomeQuickAction.REPORTS -> Icons.Outlined.BarChart
    }

private val HomeQuickAction.label: StringResource
    get() = when (this) {
        HomeQuickAction.COLLECT -> Res.string.feature_home_d4_act_collect
        HomeQuickAction.REPAYMENT -> Res.string.feature_home_d4_act_repayment
        HomeQuickAction.DEPOSIT -> Res.string.feature_home_d4_act_deposit
        HomeQuickAction.NEW_CLIENT -> Res.string.feature_home_d4_act_new_client
        HomeQuickAction.LOAN_APPLICATION -> Res.string.feature_home_d4_act_loan_application
        HomeQuickAction.OPEN_SAVINGS -> Res.string.feature_home_d4_act_open_savings
        HomeQuickAction.ADD_NOTE -> Res.string.feature_home_d4_act_add_note
        HomeQuickAction.UPLOAD_DOCUMENT -> Res.string.feature_home_d4_act_upload_document
        HomeQuickAction.APPROVE_LOANS -> Res.string.feature_home_d4_act_approve_loans
        HomeQuickAction.ACTIVATE_CLIENTS -> Res.string.feature_home_d4_act_activate_clients
        HomeQuickAction.DISBURSE -> Res.string.feature_home_d4_act_disburse
        HomeQuickAction.REPORTS -> Res.string.feature_home_d4_act_reports
    }

/** Where a quick action goes: its own screen, or Search to pick the client it acts on. */
internal val HomeQuickAction.target: HomeNavigation
    get() = when (this) {
        HomeQuickAction.COLLECT -> HomeNavigation.CollectionSheet
        HomeQuickAction.NEW_CLIENT -> HomeNavigation.NewClient
        HomeQuickAction.APPROVE_LOANS -> HomeNavigation.LoanQueue(LOAN_SUBMITTED)
        HomeQuickAction.ACTIVATE_CLIENTS -> HomeNavigation.PendingClients
        HomeQuickAction.DISBURSE -> HomeNavigation.LoanQueue(LOAN_APPROVED)
        HomeQuickAction.REPORTS -> HomeNavigation.Reports
        // The Search-bound quick actions (repayment, deposit, new application, open savings, note,
        // document) all act on a client — the officer finds the borrower first — so Search opens
        // pre-filtered to clients instead of all kinds.
        else -> HomeNavigation.Search(SearchType.CLIENT)
    }

/**
 * Needs attention (ui.yaml#needs_attention): overdue follow-ups (overdue container, amount in the overdue colour) and
 * repayments due today (due container, amount in the due colour); every row zero is the one line "All caught up".
 */
@Composable
internal fun NeedsAttention(
    attention: Attention,
    // Null when the user lacks COLLECT: the overdue / due-today rows then open nothing (they route to
    // the collection sheet, which needs that permission — device 2026-12-12, a non-collect user was
    // taken into the collection sheet). The counts still show; the rows are just not tappable.
    onOpen: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onOpenMissingKyc: () -> Unit = {},
) {
    val finance = LocalFinanceColors.current
    Column(modifier.testTag(HomeTags.NEEDS_ATTENTION), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.feature_home_d4_needs_attention))
        if (attention.allCaughtUp) {
            AllCaughtUp()
            return@Column
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            attention.overdue?.takeIf { it.count > 0 }?.let { o ->
                AttentionRow(
                    icon = Icons.Outlined.WarningAmber,
                    container = finance.moneyNegativeContainer,
                    content = finance.onMoneyNegative,
                    title = stringResource(Res.string.feature_home_d4_overdue_followups),
                    meta = pluralStringResource(Res.plurals.feature_home_d4_loans, o.count, o.count),
                    amount = o.amounts,
                    amountColor = finance.moneyNegative,
                    onClick = onOpen,
                )
            }
            attention.dueToday?.takeIf { it.count > 0 }?.let { d ->
                AttentionRow(
                    icon = Icons.Outlined.Schedule,
                    container = finance.dueContainer,
                    content = finance.onDueContainer,
                    title = stringResource(Res.string.feature_home_d4_repayments_due_today),
                    meta = pluralStringResource(Res.plurals.feature_home_d4_clients, d.count, d.count),
                    amount = d.amounts,
                    amountColor = finance.urgencyToday,
                    onClick = onOpen,
                )
            }
            attention.missingKyc?.takeIf { it > 0 }?.let { n ->
                AttentionRow(
                    icon = Icons.Outlined.Badge,
                    container = MaterialTheme.colorScheme.surfaceContainer,
                    content = MaterialTheme.colorScheme.onSurfaceVariant,
                    title = stringResource(Res.string.feature_home_d4_documents_missing),
                    meta = stringResource(
                        Res.string.feature_home_d4_documents_missing_meta,
                        pluralStringResource(Res.plurals.feature_home_d4_clients, n, n),
                    ),
                    amount = emptyList(),
                    amountColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenMissingKyc,
                )
            }
        }
    }
}

@Composable
private fun AttentionRow(
    icon: ImageVector,
    container: Color,
    content: Color,
    title: String,
    meta: String,
    amount: List<Money>,
    amountColor: Color,
    onClick: (() -> Unit)?,
) {
    ListRow(
        icon = { IconTile(icon, container, content) },
        title = title,
        meta = meta,
        onClick = onClick,
    ) {
        if (amount.isNotEmpty()) {
            // One currency per line, end-aligned: two currencies side by side squeezed the title to a few letters.
            Column(horizontalAlignment = Alignment.End) {
                amount.forEach { Text(it.format(), style = MaterialTheme.typography.titleMedium, color = amountColor) }
            }
        } else {
            Chevron()
        }
    }
}

/** `flex items-center gap-4 min-h-[56px] px-2 py-2`, a 40dp money-in check (icon 22) and title-md text. */
@Composable
private fun AllCaughtUp() {
    val finance = LocalFinanceColors.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(8.dp).testTag(HomeTags.ALL_CAUGHT_UP),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Icons.Outlined.CheckCircle, finance.moneyPositiveContainer, finance.onMoneyPositive, iconSize = 22.dp)
        Text(
            stringResource(Res.string.feature_home_d4_all_caught_up),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Waiting for approval (ui.yaml#waiting_for_approval): what this user submitted, who acts next, and a status chip —
 * Pending (due container) for a loan, Activation (surface-container-high) for a client. Hidden when empty (IA rule 2).
 */
@Composable
internal fun WaitingForApproval(
    items: List<Submission>,
    onOpen: (HomeNavigation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val finance = LocalFinanceColors.current
    Column(modifier.testTag(HomeTags.WAITING_FOR_APPROVAL), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.feature_home_d4_waiting_for_approval))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items.forEach { item ->
                when (item) {
                    is Submission.Loan -> ListRow(
                        icon = {
                            IconTile(Icons.Outlined.HourglassTop, colors.surfaceContainer, colors.onSurfaceVariant)
                        },
                        title = stringResource(
                            Res.string.feature_home_d4_submission_loan,
                            item.product,
                            item.principal.format(),
                            item.client,
                        ),
                        meta = waited(stringResource(Res.string.feature_home_d4_submission_loan_meta), item.waitedDays),
                        onClick = { onOpen(HomeNavigation.Record(RecentKind.LOAN, item.loanId)) },
                    ) {
                        StatusChip(
                            stringResource(Res.string.feature_home_d4_chip_pending),
                            finance.dueContainer,
                            finance.onDueContainer,
                        )
                    }
                    is Submission.Client -> ListRow(
                        icon = { IconTile(Icons.Outlined.HowToReg, colors.surfaceContainer, colors.onSurfaceVariant) },
                        title = stringResource(Res.string.feature_home_d4_submission_client, item.name),
                        meta = waited(
                            stringResource(Res.string.feature_home_d4_submission_client_meta),
                            item.waitedDays,
                        ),
                        onClick = { onOpen(HomeNavigation.Record(RecentKind.CLIENT, item.clientId)) },
                    ) {
                        StatusChip(
                            stringResource(Res.string.feature_home_d4_chip_activation),
                            colors.surfaceContainerHigh,
                            colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Recent clients (ui.yaml#recent_clients): `grid grid-cols-5 gap-2` of 48dp initials circles with first names
 * (body-sm). The recently-opened list carries no photo, so initials always (their tints rotate as in the frame).
 */
@Composable
internal fun RecentClients(recent: List<RecentRecord>, onOpen: (RecentRecord) -> Unit, modifier: Modifier = Modifier) {
    val tints = recentTints()
    Column(modifier.testTag(HomeTags.RECENT_CLIENTS), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(stringResource(Res.string.feature_home_d4_recent_clients))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            recent.take(RECENT_COLUMNS).forEachIndexed { i, record ->
                val (container, content) = tints[i % tints.size]
                Column(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedMd).clickable { onOpen(record) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(container),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(record.title.initials(), style = MaterialTheme.typography.titleMedium, color = content)
                    }
                    Text(
                        record.title.substringBefore(' ').toNameCase(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
            repeat(RECENT_COLUMNS - recent.size.coerceAtMost(RECENT_COLUMNS)) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun recentTints(): List<Pair<Color, Color>> {
    val colors = MaterialTheme.colorScheme
    val finance = LocalFinanceColors.current
    return listOf(
        colors.primaryContainer to colors.onPrimaryContainer,
        finance.dueContainer to finance.onDueContainer,
        finance.moneyPositiveContainer to finance.onMoneyPositive,
        colors.secondaryContainer to colors.onSecondaryContainer,
        colors.tertiaryContainer to colors.onTertiaryContainer,
    )
}

/** "Lakshmi Devi" → "LD". */
internal fun String.initials(): String =
    split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

/**
 * Your reports (ui.yaml#your_reports): up to three reports as rows. A report runs on the server only, so while
 * [online] is false every row says "Needs network"; none is ever marked "Works offline".
 */
@Composable
internal fun YourReports(
    title: String,
    reports: List<HomeReport>,
    onOpen: (HomeReport) -> Unit,
    modifier: Modifier = Modifier,
    online: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.testTag(HomeTags.YOUR_REPORTS), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(title)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            reports.forEach { report ->
                ListRow(
                    icon = { IconTile(Icons.Outlined.Summarize, colors.surfaceContainer, colors.onSurfaceVariant) },
                    title = report.name,
                    meta = if (online) null else stringResource(Res.string.feature_home_d4_needs_network),
                    onClick = { onOpen(report) },
                ) { Chevron() }
            }
        }
    }
}

/** The read-only viewer's Find a client (ui.yaml#find_a_client): recently opened clients as rows. */
@Composable
internal fun FindAClient(recent: List<RecentRecord>, onOpen: (RecentRecord) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.testTag(HomeTags.FIND_A_CLIENT), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.feature_home_d4_find_a_client))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            recent.forEach { record ->
                ListRow(
                    icon = { Initials(record.title.initials(), Modifier.size(40.dp)) },
                    title = record.title,
                    meta = record.detail,
                    onClick = { onOpen(record) },
                ) { Chevron() }
            }
        }
    }
}

/**
 * Nothing cached and every remote module failed (state error): a 64dp error-container circle, headline-sm title,
 * body-md text (max 300dp) and a filled Retry.
 */
@Composable
internal fun ColumnScope.HomeError(onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp)
            .testTag(HomeTags.SCREEN_ERROR),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconTile(
            Icons.Outlined.CloudOff,
            colors.errorContainer,
            colors.onErrorContainer,
            size = 64.dp,
            iconSize = 32.dp,
        )
        Spacer(Modifier.size(16.dp))
        Text(
            stringResource(Res.string.feature_home_d4_error_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
        )
        Spacer(Modifier.size(8.dp))
        Text(
            stringResource(Res.string.feature_home_d4_error_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp),
        )
        Spacer(Modifier.size(24.dp))
        Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(
                stringResource(Res.string.feature_home_d4_retry),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

/** Your reports' default title. */
@Composable
internal fun yourReportsTitle(): String = stringResource(Res.string.feature_home_d4_your_reports)

/** "[meta] · N days" — how long it has waited; just [meta] when the server gave no date. */
@Composable
private fun waited(meta: String, days: Int?): String = when (days) {
    null -> meta
    0 -> stringResource(
        Res.string.feature_home_d4_waited,
        meta,
        stringResource(Res.string.feature_home_d4_waited_today),
    )
    // "45 days" stays on one line (device-found 2026-12-10: "45" ended a line and "days" began the next).
    else -> stringResource(
        Res.string.feature_home_d4_waited,
        meta,
        pluralStringResource(Res.plurals.feature_home_d4_days_waited, days, days).replace(' ', ' '),
    )
}
