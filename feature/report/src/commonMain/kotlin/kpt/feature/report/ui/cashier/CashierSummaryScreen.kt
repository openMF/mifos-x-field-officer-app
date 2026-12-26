/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.report.ui.cashier

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.effects.EventsEffect
import kpt.core.base.ui.screen.ScreenContent
import kpt.core.designsystem.fieldofficer.component.AppDatePickerTextField
import kpt.core.designsystem.fieldofficer.component.AppScaffold
import kpt.core.model.teller.CashierTransaction
import kpt.core.ui.components.AppEmptyCard
import kpt.feature.report.generated.resources.Res
import kpt.feature.report.generated.resources.feature_report_cancel
import kpt.feature.report.generated.resources.feature_report_cashier_all_dates
import kpt.feature.report.generated.resources.feature_report_cashier_from_date
import kpt.feature.report.generated.resources.feature_report_cashier_last_30_days
import kpt.feature.report.generated.resources.feature_report_cashier_last_7_days
import kpt.feature.report.generated.resources.feature_report_cashier_money_in
import kpt.feature.report.generated.resources.feature_report_cashier_money_out
import kpt.feature.report.generated.resources.feature_report_cashier_net_balance
import kpt.feature.report.generated.resources.feature_report_cashier_no_transactions
import kpt.feature.report.generated.resources.feature_report_cashier_not_configured
import kpt.feature.report.generated.resources.feature_report_cashier_partial_history
import kpt.feature.report.generated.resources.feature_report_cashier_partial_totals
import kpt.feature.report.generated.resources.feature_report_cashier_summary
import kpt.feature.report.generated.resources.feature_report_cashier_to_date
import kpt.feature.report.generated.resources.feature_report_cashier_today
import kpt.feature.report.generated.resources.feature_report_cashier_transactions_heading
import kpt.feature.report.generated.resources.feature_report_cashier_unknown_type
import kpt.feature.report.generated.resources.feature_report_select
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** Cashier Transactions & Summary screen (MIFOSAC-346). */
@Composable
internal fun CashierSummaryScreen(
    onNavigateBack: () -> Unit,
    viewModel: CashierSummaryViewModel = koinViewModel(),
) {
    val uiState by viewModel.stateFlow.collectAsStateWithLifecycle()
    val contentState by viewModel.screenState.collectAsStateWithLifecycle()

    EventsEffect(viewModel.eventFlow) { event ->
        when (event) {
            CashierSummaryEvent.NavigateBack -> onNavigateBack()
        }
    }

    CashierSummaryScaffold(
        uiState = uiState,
        contentState = contentState,
        onAction = remember(viewModel) { { viewModel.trySendAction(it) } },
        onRetry = viewModel::onRetry,
    )
}

/** Stateless half — rendered in tests and previews without Koin. */
@Composable
internal fun CashierSummaryScaffold(
    uiState: CashierSummaryUiState,
    contentState: ScreenState<CashierSummaryContent>,
    onAction: (CashierSummaryAction) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
) {
    AppScaffold(
        title = stringResource(Res.string.feature_report_cashier_summary),
        onBackPressed = { onAction(CashierSummaryAction.NavigateBack) },
        modifier = modifier,
    ) { padding ->
        ScreenContent(
            state = contentState,
            onRetry = onRetry,
            modifier = Modifier.fillMaxSize().padding(padding).testTag(CashierSummaryTestTags.SCREEN),
        ) { content, _ ->
            when (content) {
                CashierSummaryContent.NotCashier -> AppEmptyCard(
                    msg = stringResource(Res.string.feature_report_cashier_not_configured),
                    modifier = Modifier
                        .padding(KptTheme.spacing.md)
                        .testTag(CashierSummaryTestTags.NOT_CASHIER),
                )
                is CashierSummaryContent.Ready -> CashierSummaryBody(
                    uiState = uiState,
                    data = content,
                    onAction = onAction,
                )
            }
        }
    }

    uiState.activeDatePicker?.let { bound ->
        val current = if (bound == DateRangeBound.FROM) uiState.fromDate else uiState.toDate
        CashierDatePickerDialog(
            bound = bound,
            initialDate = current,
            onAction = onAction,
        )
    }
}

@Composable
private fun CashierSummaryBody(
    uiState: CashierSummaryUiState,
    data: CashierSummaryContent.Ready,
    onAction: (CashierSummaryAction) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(CashierSummaryTestTags.LIST),
        contentPadding = PaddingValues(KptTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
    ) {
        val subtitle = listOfNotNull(data.tellerName, data.cashierName, data.officeName)
            .filter(String::isNotBlank)
            .joinToString(" · ")
        if (subtitle.isNotEmpty()) {
            item(key = "header") {
                Text(
                    text = subtitle,
                    style = KptTheme.typography.labelLarge,
                    color = KptTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "date-range") {
            DateRangeSection(uiState = uiState, onAction = onAction)
        }

        item(key = "totals") {
            SummaryTotalsSection(data = data)
        }

        item(key = "txn-heading") {
            Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs)) {
                Text(
                    text = stringResource(
                        Res.string.feature_report_cashier_transactions_heading,
                        data.transactions.size,
                    ),
                    style = KptTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (data.isPartial) {
                    Text(
                        text = stringResource(Res.string.feature_report_cashier_partial_history),
                        style = KptTheme.typography.bodySmall,
                        color = KptTheme.colorScheme.error,
                    )
                }
            }
        }

        if (data.transactions.isEmpty()) {
            item(key = "empty-txns") {
                AppEmptyCard(
                    msg = stringResource(Res.string.feature_report_cashier_no_transactions),
                    modifier = Modifier.testTag(CashierSummaryTestTags.EMPTY_TRANSACTIONS),
                )
            }
        } else {
            items(
                items = data.transactions,
                key = { txn -> txn.uiRowKey() },
            ) { txn ->
                TransactionRow(txn = txn, fallbackCurrency = data.currencyCode)
            }
        }
    }
}

@Composable
private fun DateRangeSection(
    uiState: CashierSummaryUiState,
    onAction: (CashierSummaryAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
        ) {
            listOf(
                CashierDatePreset.TODAY to Res.string.feature_report_cashier_today,
                CashierDatePreset.LAST_7_DAYS to Res.string.feature_report_cashier_last_7_days,
                CashierDatePreset.LAST_30_DAYS to Res.string.feature_report_cashier_last_30_days,
                CashierDatePreset.ALL to Res.string.feature_report_cashier_all_dates,
            ).forEach { (preset, labelRes) ->
                FilterChip(
                    selected = uiState.preset == preset,
                    onClick = { onAction(CashierSummaryAction.PresetSelected(preset)) },
                    label = { Text(stringResource(labelRes)) },
                    modifier = Modifier.testTag(CashierSummaryTestTags.preset(preset)),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
        ) {
            AppDatePickerTextField(
                value = uiState.fromDate?.toString().orEmpty(),
                label = stringResource(Res.string.feature_report_cashier_from_date),
                openDatePicker = { onAction(CashierSummaryAction.OpenDatePicker(DateRangeBound.FROM)) },
                modifier = Modifier.weight(1f).testTag(CashierSummaryTestTags.FROM_DATE),
            )
            AppDatePickerTextField(
                value = uiState.toDate?.toString().orEmpty(),
                label = stringResource(Res.string.feature_report_cashier_to_date),
                openDatePicker = { onAction(CashierSummaryAction.OpenDatePicker(DateRangeBound.TO)) },
                modifier = Modifier.weight(1f).testTag(CashierSummaryTestTags.TO_DATE),
            )
        }
    }
}

@Composable
private fun SummaryTotalsSection(data: CashierSummaryContent.Ready) {
    Column(verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
        ) {
            SummaryMetricCard(
                label = stringResource(Res.string.feature_report_cashier_money_in),
                value = formatCashAmount(data.moneyIn, data.currencyCode),
                valueColor = KptTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag(CashierSummaryTestTags.MONEY_IN),
            )
            SummaryMetricCard(
                label = stringResource(Res.string.feature_report_cashier_money_out),
                value = formatCashAmount(data.moneyOut, data.currencyCode),
                valueColor = KptTheme.colorScheme.error,
                modifier = Modifier.weight(1f).testTag(CashierSummaryTestTags.MONEY_OUT),
            )
        }
        ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = KptTheme.colorScheme.primaryContainer,
            ),
            modifier = Modifier.fillMaxWidth().testTag(CashierSummaryTestTags.NET_BALANCE),
        ) {
            Column(
                modifier = Modifier.padding(KptTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
            ) {
                Text(
                    text = stringResource(Res.string.feature_report_cashier_net_balance),
                    style = KptTheme.typography.labelMedium,
                    color = KptTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = formatCashAmount(data.netBalance, data.currencyCode),
                    style = KptTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = KptTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        if (data.areTotalsPartial) {
            Text(
                text = stringResource(Res.string.feature_report_cashier_partial_totals),
                style = KptTheme.typography.bodySmall,
                color = KptTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
        ) {
            Text(
                text = label,
                style = KptTheme.typography.labelMedium,
                color = KptTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = KptTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
            )
        }
    }
}

@Composable
private fun TransactionRow(
    txn: CashierTransaction,
    fallbackCurrency: String?,
) {
    val isOutflow = txn.txnType?.isOutflow == true
    val prefix = if (isOutflow) "-" else "+"
    val amountColor = if (isOutflow) KptTheme.colorScheme.error else KptTheme.colorScheme.primary
    val currency = txn.currencyCode?.takeIf(String::isNotBlank) ?: fallbackCurrency
    val supporting = listOfNotNull(
        txn.txnDate ?: txn.createdDate,
        txn.txnNote?.takeIf(String::isNotBlank),
    ).joinToString(" · ")

    OutlinedCard(
        modifier = Modifier.fillMaxWidth().testTag(CashierSummaryTestTags.TRANSACTION_ROW),
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = txn.txnType?.value?.takeIf(String::isNotBlank)
                        ?: stringResource(Res.string.feature_report_cashier_unknown_type),
                    fontWeight = FontWeight.Medium,
                )
            },
            supportingContent = if (supporting.isNotEmpty()) {
                { Text(supporting) }
            } else {
                null
            },
            trailingContent = {
                Text(
                    text = "$prefix${formatCashAmount(txn.txnAmount, currency)}",
                    style = KptTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = amountColor,
                )
            },
        )
        HorizontalDivider(color = KptTheme.colorScheme.outlineVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
private fun CashierDatePickerDialog(
    bound: DateRangeBound,
    initialDate: LocalDate?,
    onAction: (CashierSummaryAction) -> Unit,
) {
    val initialMillis = initialDate?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds()
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = { onAction(CashierSummaryAction.CloseDatePicker) },
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let { millis ->
                    val picked = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
                    onAction(CashierSummaryAction.DateSelected(bound, picked))
                } ?: onAction(CashierSummaryAction.CloseDatePicker)
            }) {
                Text(stringResource(Res.string.feature_report_select))
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(CashierSummaryAction.CloseDatePicker) }) {
                Text(stringResource(Res.string.feature_report_cancel))
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

internal object CashierSummaryTestTags {
    const val SCREEN = "cashierSummary:screen"
    const val LIST = "cashierSummary:list"
    const val NOT_CASHIER = "cashierSummary:notCashier"
    const val EMPTY_TRANSACTIONS = "cashierSummary:emptyTransactions"
    const val FROM_DATE = "cashierSummary:fromDate"
    const val TO_DATE = "cashierSummary:toDate"
    const val MONEY_IN = "cashierSummary:moneyIn"
    const val MONEY_OUT = "cashierSummary:moneyOut"
    const val NET_BALANCE = "cashierSummary:netBalance"
    const val TRANSACTION_ROW = "cashierSummary:transactionRow"

    fun preset(preset: CashierDatePreset) = "cashierSummary:preset:${preset.name.lowercase()}"
}

private fun CashierTransaction.uiRowKey(): String =
    "${entityType.orEmpty()}:${entityId ?: -1L}:${txnType?.id ?: -1}:$id:${txnDate.orEmpty()}:$txnAmount"
