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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kpt.core.designsystem.theme.LocalFinanceColors
import kpt.core.model.dashboard.PortfolioBook
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_d4_portfolio_active_loans
import kpt.feature.home.generated.resources.feature_home_d4_portfolio_at_risk
import kpt.feature.home.generated.resources.feature_home_d4_portfolio_branch
import kpt.feature.home.generated.resources.feature_home_d4_portfolio_clients
import kpt.feature.home.generated.resources.feature_home_d4_portfolio_from_device
import kpt.feature.home.generated.resources.feature_home_d4_portfolio_no_loans
import kpt.feature.home.generated.resources.feature_home_d4_portfolio_outstanding
import kpt.feature.home.generated.resources.feature_home_d4_portfolio_own
import kpt.feature.home.generated.resources.feature_home_d4_portfolio_updated
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Your portfolio / Branch portfolio (ui.yaml#portfolio, Stitch "Home — Real data" risk-bar card): per currency, the
 * outstanding principal and the share at risk over a bar split on time / at risk; then loans, clients and when it
 * was read. Opens the report when the user may run it, else it is not clickable.
 */
@Composable
internal fun PortfolioCard(
    portfolio: Portfolio,
    updatedAt: Instant?,
    onOpen: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val title = stringResource(
        if (portfolio.office) Res.string.feature_home_d4_portfolio_branch else Res.string.feature_home_d4_portfolio_own,
    )
    Column(modifier.testTag(HomeTags.PORTFOLIO), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(HomeTags.PORTFOLIO_CARD)
                .clip(RoundedLg)
                .background(colors.surfaceContainerLow)
                .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (portfolio.books.isEmpty()) {
                Text(
                    stringResource(Res.string.feature_home_d4_portfolio_no_loans),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            portfolio.books.forEachIndexed { i, book ->
                BookRow(book, labelled = i == 0, chevron = if (onOpen == null) null else i == 0)
            }
            Footer(portfolio, updatedAt)
        }
    }
}

@Composable
private fun BookRow(book: PortfolioBook, labelled: Boolean, chevron: Boolean?) {
    val colors = MaterialTheme.colorScheme
    val risk = book.par30Percent
    Column(Modifier.testTag(HomeTags.PORTFOLIO_BOOK), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                Money(book.outstanding, book.currencyCode, book.currencySymbol).format(),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (risk != null) {
                Text(
                    risk.percent(decimals = 1),
                    style = MaterialTheme.typography.titleMedium,
                    color = LocalFinanceColors.current.urgencyToday,
                )
            }
            // The first row carries the chevron; the others keep its width so the percentages line up.
            when (chevron) {
                true -> Chevron()
                false -> Spacer(Modifier.size(22.dp))
                null -> Unit
            }
        }
        // Without PAR30 (the report alone has no days-late threshold) there is nothing to split: no bar, no label.
        if (risk != null) RiskBar(onTime = 1f - (risk / HUNDRED).toFloat())
        if (labelled && risk != null) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(Res.string.feature_home_d4_portfolio_outstanding),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(Res.string.feature_home_d4_portfolio_at_risk),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** A 6dp fully rounded bar: [onTime] of it in primary, the rest in the error-container tone. */
@Composable
private fun RiskBar(onTime: Float) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(colors.errorContainer),
    ) {
        Box(
            Modifier
                .fillMaxWidth(onTime.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(colors.primary),
        )
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun Footer(portfolio: Portfolio, updatedAt: Instant?) {
    val loans = portfolio.activeLoans
    val clients = portfolio.clients
    val parts = buildList {
        if (portfolio.books.isNotEmpty()) {
            add(pluralStringResource(Res.plurals.feature_home_d4_portfolio_active_loans, loans, loans))
            add(pluralStringResource(Res.plurals.feature_home_d4_portfolio_clients, clients, clients))
        }
        if (portfolio.fromDevice) add(stringResource(Res.string.feature_home_d4_portfolio_from_device))
        updatedAt?.let { add(stringResource(Res.string.feature_home_d4_portfolio_updated, it.clockTime())) }
    }
    if (parts.isEmpty()) return
    Text(
        parts.joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** "11:45" in the device's time zone. */
@OptIn(ExperimentalTime::class)
internal fun Instant.clockTime(): String {
    val t = toLocalDateTime(TimeZone.currentSystemDefault())
    return "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
}

private const val HUNDRED = 100.0
