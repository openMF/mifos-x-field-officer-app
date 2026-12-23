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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kpt.core.designsystem.theme.LocalFinanceColors
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_d4_approval_detail
import kpt.feature.home.generated.resources.feature_home_d4_approval_meta
import kpt.feature.home.generated.resources.feature_home_d4_approval_savings
import kpt.feature.home.generated.resources.feature_home_d4_approve
import kpt.feature.home.generated.resources.feature_home_d4_branch_collected
import kpt.feature.home.generated.resources.feature_home_d4_branch_par30
import kpt.feature.home.generated.resources.feature_home_d4_branch_today
import kpt.feature.home.generated.resources.feature_home_d4_kyc_verified
import kpt.feature.home.generated.resources.feature_home_d4_needs_your_action
import kpt.feature.home.generated.resources.feature_home_d4_submission_client
import kpt.feature.home.generated.resources.feature_home_d4_view_all_count
import org.jetbrains.compose.resources.stringResource

/**
 * Needs your approval (ui.yaml#needs_your_action, the approved "Supervisor Home"): the first three as
 * `gap-3 min-h-[64px] px-3 py-2 rounded-lg bg-light-surface-container-low` cards with an inline Approve pill — the
 * first filled, the rest tonal — and "View all N" to the inbox.
 */
@Composable
internal fun NeedsYourApproval(
    approvals: Approvals,
    onApprove: (Approval) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.testTag(HomeTags.NEEDS_YOUR_ACTION), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = stringResource(Res.string.feature_home_d4_needs_your_action),
            link = stringResource(Res.string.feature_home_d4_view_all_count, approvals.total)
                .takeIf { approvals.total > 0 },
            onLink = onViewAll,
            linkTag = "home_view_all_approvals",
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            approvals.top.forEachIndexed { i, approval -> ApprovalCard(approval, primary = i == 0, onApprove) }
        }
    }
}

@Composable
private fun ApprovalCard(approval: Approval, primary: Boolean, onApprove: (Approval) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (icon, tint) = approval.look()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedLg)
            .background(colors.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint.first, tint.second)
        Column(Modifier.weight(1f)) {
            Text(
                approval.headline(),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                maxLines = TITLE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                approval.detail(),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        Button(
            onClick = { onApprove(approval) },
            modifier = Modifier.heightIn(min = 48.dp).testTag(HomeTags.APPROVE),
            shape = CircleShape,
            colors = if (primary) {
                ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
            } else {
                ButtonDefaults.buttonColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                )
            },
        ) {
            Text(stringResource(Res.string.feature_home_d4_approve), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** The frame's tiles: a loan on due-container, savings on money-in, a client on surface-container. */
@Composable
private fun Approval.look(): Pair<ImageVector, Pair<Color, Color>> {
    val colors = MaterialTheme.colorScheme
    val finance = LocalFinanceColors.current
    val name = entity.uppercase()
    return when {
        "LOAN" in name -> Icons.Outlined.RequestQuote to (finance.dueContainer to finance.onDueContainer)
        "SAVINGS" in name || "DEPOSIT" in name ->
            Icons.Outlined.AccountBalanceWallet to (finance.moneyPositiveContainer to finance.onMoneyPositive)
        "CLIENT" in name -> Icons.Outlined.PersonAdd to (colors.surfaceContainer to colors.onSurfaceVariant)
        else -> Icons.Outlined.TaskAlt to (colors.surfaceContainer to colors.onSurfaceVariant)
    }
}

/**
 * Branch today (ui.yaml#branch_today): `rounded-lg bg-light-surface-container-low p-4 grid grid-cols-3 gap-3`,
 * headline-sm figures over body-sm labels — collected in money-in, PAR30 in the due colour. Officers in the field
 * has no source yet (gap 6), so its column stays empty.
 */
@Composable
internal fun BranchTodayCard(branch: BranchToday, modifier: Modifier = Modifier) {
    val finance = LocalFinanceColors.current
    Column(modifier.testTag(HomeTags.BRANCH_TODAY), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.feature_home_d4_branch_today))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedLg)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // A figure Home cannot work out is left out, never drawn as "—" (device-found 2026-12-10, bank 2).
            branch.collectedPercent?.let {
                Figure(
                    value = it.percent(),
                    label = stringResource(Res.string.feature_home_d4_branch_collected),
                    color = finance.moneyPositive,
                    modifier = Modifier.weight(1f),
                )
            }
            branch.par30?.let {
                Figure(
                    value = it.percent(decimals = 1),
                    label = stringResource(Res.string.feature_home_d4_branch_par30),
                    color = finance.urgencyToday,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.weight(if (branch.collectedPercent == null || branch.par30 == null) 2f else 1f))
        }
    }
}

@Composable
private fun Figure(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 82.4 → "82%"; with one decimal, 3.14 → "3.1%". */
internal fun Double.percent(decimals: Int = 0): String {
    if (decimals == 0) return "${kotlin.math.round(this).toInt()}%"
    val scaled = kotlin.math.round(this * TEN) / TEN
    return "$scaled%"
}

private const val TEN = 10.0

/**
 * "Create loan", "Approve savings account": the checker entry's action and entity as Fineract names them — its
 * subject (client, amount) is not on the inbox list, so the card says what was done.
 */
internal fun Approval.title(): String {
    val what = entity.lowercase().replace("savingsaccount", "savings account").replace('_', ' ')
    return "${action.toNameCase()} $what"
}

/** The row's title, as the frame words it: the loan's product and amount, the new client, the savings holder. */
@Composable
private fun Approval.headline(): String = when (val s = subject) {
    is ApprovalSubject.Loan ->
        if (s.product != null && s.principal != null) "${s.product} ${listOf(s.principal).format()}" else s.client
    is ApprovalSubject.Client -> stringResource(Res.string.feature_home_d4_submission_client, s.name)
    is ApprovalSubject.Savings -> stringResource(Res.string.feature_home_d4_approval_savings, s.client)
    null -> title()
}

/** The row's second line: what it is about, then who made it ("Lakshmi Devi · By Asha"). */
@Composable
private fun Approval.detail(): String {
    val about = when (val s = subject) {
        is ApprovalSubject.Loan -> s.client.takeIf { s.product != null }
        is ApprovalSubject.Client ->
            stringResource(Res.string.feature_home_d4_kyc_verified).takeIf { s.kycVerified == true }
        is ApprovalSubject.Savings -> s.accountNo
        null -> null
    }
    return if (about == null) {
        stringResource(Res.string.feature_home_d4_approval_meta, maker)
    } else {
        stringResource(Res.string.feature_home_d4_approval_detail, about, maker)
    }
}
