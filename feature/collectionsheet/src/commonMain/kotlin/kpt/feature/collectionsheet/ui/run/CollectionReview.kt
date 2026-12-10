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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kpt.core.designsystem.fieldofficer.component.AppBottomSheet
import kpt.core.designsystem.fieldofficer.component.AppTextFieldDropdown
import kpt.core.designsystem.icon.AppIcons
import kpt.core.ui.portfolio.InitialsAvatar
import kpt.feature.collectionsheet.generated.resources.Res
import kpt.feature.collectionsheet.generated.resources.collect_saved_hero
import kpt.feature.collectionsheet.generated.resources.feature_collect_account_number
import kpt.feature.collectionsheet.generated.resources.feature_collect_amount_error
import kpt.feature.collectionsheet.generated.resources.feature_collect_amount_step
import kpt.feature.collectionsheet.generated.resources.feature_collect_back_to_today
import kpt.feature.collectionsheet.generated.resources.feature_collect_bank_number
import kpt.feature.collectionsheet.generated.resources.feature_collect_cancel
import kpt.feature.collectionsheet.generated.resources.feature_collect_cash_in_hand
import kpt.feature.collectionsheet.generated.resources.feature_collect_cheque_number
import kpt.feature.collectionsheet.generated.resources.feature_collect_collected
import kpt.feature.collectionsheet.generated.resources.feature_collect_done
import kpt.feature.collectionsheet.generated.resources.feature_collect_loan_due
import kpt.feature.collectionsheet.generated.resources.feature_collect_loans_repaid
import kpt.feature.collectionsheet.generated.resources.feature_collect_loans_repaid_one
import kpt.feature.collectionsheet.generated.resources.feature_collect_no_permission
import kpt.feature.collectionsheet.generated.resources.feature_collect_not_collected
import kpt.feature.collectionsheet.generated.resources.feature_collect_not_collected_one
import kpt.feature.collectionsheet.generated.resources.feature_collect_not_paid
import kpt.feature.collectionsheet.generated.resources.feature_collect_not_paid_count
import kpt.feature.collectionsheet.generated.resources.feature_collect_nothing_entered
import kpt.feature.collectionsheet.generated.resources.feature_collect_open_drafts
import kpt.feature.collectionsheet.generated.resources.feature_collect_part_of
import kpt.feature.collectionsheet.generated.resources.feature_collect_payment_type
import kpt.feature.collectionsheet.generated.resources.feature_collect_people
import kpt.feature.collectionsheet.generated.resources.feature_collect_people_one
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_amount
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_client
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_date
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_loan
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_paid_by
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_place
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_reference
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_status
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_text
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_title
import kpt.feature.collectionsheet.generated.resources.feature_collect_receipt_total
import kpt.feature.collectionsheet.generated.resources.feature_collect_rejected
import kpt.feature.collectionsheet.generated.resources.feature_collect_review_title
import kpt.feature.collectionsheet.generated.resources.feature_collect_routing_code
import kpt.feature.collectionsheet.generated.resources.feature_collect_save
import kpt.feature.collectionsheet.generated.resources.feature_collect_save_hint
import kpt.feature.collectionsheet.generated.resources.feature_collect_saved_body
import kpt.feature.collectionsheet.generated.resources.feature_collect_saved_title
import kpt.feature.collectionsheet.generated.resources.feature_collect_sent
import kpt.feature.collectionsheet.generated.resources.feature_collect_sent_body
import kpt.feature.collectionsheet.generated.resources.feature_collect_sent_body_one
import kpt.feature.collectionsheet.generated.resources.feature_collect_sent_dropped
import kpt.feature.collectionsheet.generated.resources.feature_collect_sent_nothing
import kpt.feature.collectionsheet.generated.resources.feature_collect_sent_title
import kpt.feature.collectionsheet.generated.resources.feature_collect_share_receipt
import kpt.feature.collectionsheet.generated.resources.feature_collect_short_payments
import kpt.feature.collectionsheet.generated.resources.feature_collect_waiting
import kpt.feature.collectionsheet.ui.CollectTags
import kpt.feature.collectionsheet.ui.StatusPill
import kpt.feature.collectionsheet.ui.joined
import kpt.feature.collectionsheet.ui.shortDate
import kpt.feature.collectionsheet.ui.today.Amount
import kpt.feature.collectionsheet.ui.today.PersonDue
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Review (FR-COL-05): what was collected per currency, who was not, short payments, cash in hand, and Save — which
 * sends now and keeps the run on the phone only if the network fails.
 */
@Composable
internal fun ColumnScope.CollectionReview(state: CollectionRunState, onAction: (CollectionRunAction) -> Unit) {
    RunTitle(
        state,
        onBack = { onAction(CollectionRunAction.BackToRun) },
        title = stringResource(Res.string.feature_collect_review_title),
    )
    Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)
            .testTag(CollectTags.REVIEW_SCREEN),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(20.dp),
        ) {
            Text(
                stringResource(Res.string.feature_collect_collected),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            state.collected.forEach { a ->
                Text(
                    a.formatted(),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                if (state.loansRepaid == 1) {
                    stringResource(Res.string.feature_collect_loans_repaid_one)
                } else {
                    stringResource(Res.string.feature_collect_loans_repaid, state.loansRepaid)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.shortPayments.isNotEmpty()) {
            Text(stringResource(Res.string.feature_collect_short_payments), style = MaterialTheme.typography.titleSmall)
            state.shortPayments.forEach { p ->
                val m = state.marks[p.clientId] as Mark.Part
                val got = p.loans.mapNotNull { l -> m.amounts[l.loanId]?.let { Amount(it, l.code) } }
                    .groupBy { it.code }.map { (code, a) -> Amount(a.sumOf { it.value }, code) }
                ReviewPerson(
                    p,
                    stringResource(Res.string.feature_collect_part_of, got.joined(), p.due.joined()),
                    highlight = true,
                )
            }
        }
        if (state.notCollected.isNotEmpty()) NotCollected(state.notCollected)
        if (state.collected.isNotEmpty()) {
            Text(
                stringResource(Res.string.feature_collect_cash_in_hand, state.collected.joined()),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        state.rejection?.let {
            Text(
                stringResource(Res.string.feature_collect_rejected, it),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag(CollectTags.REJECTION),
            )
        }
    }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(
                if (state.canSave) Res.string.feature_collect_save_hint else Res.string.feature_collect_no_permission,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = { onAction(CollectionRunAction.Save) },
            enabled = state.canSave && !state.saving,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(CollectTags.SAVE),
        ) { Text(stringResource(Res.string.feature_collect_save)) }
    }
}

/** "Not collected · N people", one row that opens to the list — a long list must not bury short payments. */
@Composable
private fun NotCollected(people: List<PersonDue>) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { open = !open }
            .heightIn(min = 48.dp)
            .padding(vertical = 8.dp)
            .testTag(CollectTags.NOT_COLLECTED),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (people.size == 1) {
                stringResource(Res.string.feature_collect_not_collected_one)
            } else {
                stringResource(Res.string.feature_collect_not_collected, people.size)
            },
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (open) AppIcons.ExpandLess else AppIcons.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (open) people.forEach { ReviewPerson(it, it.due.joined()) }
}

@Composable
private fun ReviewPerson(person: PersonDue, detail: String, highlight: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        InitialsAvatar(person.initials)
        Text(
            "${person.name} · $detail",
            style = MaterialTheme.typography.bodyLarge,
            color = if (highlight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Sent, or kept on this phone (FR-COL-06/07). */
@Composable
internal fun ColumnScope.CollectionDone(
    state: CollectionRunState,
    onBack: () -> Unit,
    onOpenDrafts: () -> Unit,
    onShareReceipt: (ReceiptShare) -> Unit,
) {
    val outcome = state.outcome ?: return
    val sent = outcome as? RunOutcome.Sent
    Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp)
            .testTag(if (sent != null) CollectTags.SENT else CollectTags.SAVED),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            painter = painterResource(Res.drawable.collect_saved_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.widthIn(max = HERO_MAX).fillMaxWidth(HERO_WIDTH).aspectRatio(1f)
                .clip(RoundedCornerShape(32.dp)),
        )
        Text(
            stringResource(
                if (sent != null) Res.string.feature_collect_sent_title else Res.string.feature_collect_saved_title,
            ),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            doneBody(sent),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (sent != null && sent.result.dropped.isNotEmpty()) {
            Text(
                stringResource(Res.string.feature_collect_sent_dropped, sent.result.dropped.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center,
            )
        }
        // The place and day take the card's full width; the status sits beside the amount, so a long place
        // ("Individual clients · Thu 10 Dec") never wraps around the pill.
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp),
        ) {
            Text(
                "${place(state)} · ${shortDate(state.request.date)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(doneSummary(state), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                DoneStatus(sent)
            }
        }
    }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (sent == null) {
            OutlinedButton(
                onClick = onOpenDrafts,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(CollectTags.OPEN_DRAFTS),
            ) { Text(stringResource(Res.string.feature_collect_open_drafts)) }
        } else if (state.collected.isNotEmpty()) {
            ShareReceipt(state, sent, onShareReceipt)
        }
        Button(
            onClick = onBack,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(CollectTags.BACK_TO_TODAY),
        ) { Text(stringResource(Res.string.feature_collect_back_to_today)) }
    }
}

/** Why a part amount is refused: off its currency's [step] ("in steps of MX$10"), else unreadable or over the due. */
@Composable
private fun amountError(step: Int?, code: String): String = if (step != null) {
    stringResource(Res.string.feature_collect_amount_step, Amount(step.toDouble(), code).formatted())
} else {
    stringResource(Res.string.feature_collect_amount_error)
}

/** Sent, or waiting on this phone to send. */
@Composable
private fun DoneStatus(sent: RunOutcome.Sent?) {
    if (sent != null) {
        StatusPill(
            stringResource(Res.string.feature_collect_sent),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
    } else {
        StatusPill(
            stringResource(Res.string.feature_collect_waiting),
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

/** "N repayments recorded." — or, when only Not paid was marked, that the visit is recorded with nothing to send. */
@Composable
private fun doneBody(sent: RunOutcome.Sent?): String = when (sent?.result?.posted) {
    null -> stringResource(Res.string.feature_collect_saved_body)
    0 -> stringResource(Res.string.feature_collect_sent_nothing)
    1 -> stringResource(Res.string.feature_collect_sent_body_one)
    else -> stringResource(Res.string.feature_collect_sent_body, sent.result.posted)
}

/** "MX$4,500 · 3 people" — or "2 not paid" when nothing was collected. */
@Composable
private fun doneSummary(state: CollectionRunState): String = when (state.collectedCount) {
    0 -> stringResource(Res.string.feature_collect_not_paid_count, state.marks.values.count { it == Mark.NotPaid })
    1 -> stringResource(Res.string.feature_collect_people_one, state.collected.joined())
    else -> stringResource(Res.string.feature_collect_people, state.collected.joined(), state.collectedCount)
}

/**
 * Share receipt: hands [onShare] the receipt — the organisation (app-profile), the run, what was taken from whom,
 * totals per currency — with its words in the device's language and a text version for when no PDF can be made.
 */
@Composable
private fun ShareReceipt(state: CollectionRunState, sent: RunOutcome.Sent, onShare: (ReceiptShare) -> Unit) {
    val place = place(state)
    val day = "${shortDate(state.request.date)} ${state.request.date.take(YEAR)}"
    val text = stringResource(
        Res.string.feature_collect_receipt_text,
        place,
        shortDate(state.request.date),
        state.collected.joined(),
        sent.result.posted,
    )
    val labels = ReceiptLabels(
        title = stringResource(Res.string.feature_collect_receipt_title),
        place = stringResource(Res.string.feature_collect_receipt_place),
        date = stringResource(Res.string.feature_collect_receipt_date),
        reference = stringResource(Res.string.feature_collect_receipt_reference),
        status = stringResource(Res.string.feature_collect_receipt_status),
        sent = stringResource(Res.string.feature_collect_sent),
        client = stringResource(Res.string.feature_collect_receipt_client),
        loan = stringResource(Res.string.feature_collect_receipt_loan),
        paidBy = stringResource(Res.string.feature_collect_receipt_paid_by),
        amount = stringResource(Res.string.feature_collect_receipt_amount),
        total = stringResource(Res.string.feature_collect_receipt_total),
        notPaid = stringResource(Res.string.feature_collect_not_paid),
    )
    OutlinedButton(
        onClick = {
            onShare(ReceiptShare(state.receipt(ReceiptIssuer.fromProfile(), place, day, sent.reference), labels, text))
        },
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(CollectTags.SHARE_RECEIPT),
    ) {
        Icon(AppIcons.Share, contentDescription = null, Modifier.padding(end = 8.dp))
        Text(stringResource(Res.string.feature_collect_share_receipt))
    }
}

private const val YEAR = 4

private const val HERO_WIDTH = 0.7f
private val HERO_MAX = 240.dp

/**
 * The part-payment sheet (FR-COL-03): an amount per loan, payment type (the sheet's first, normally cash), receipt.
 * An amount that does not parse or is over the due is shown as an error, never saved as 0.
 */
@Composable
internal fun PartPaymentSheet(
    state: CollectionRunState,
    person: PersonDue,
    sheet: RunSheet,
    editor: PartEditor,
    onAction: (CollectionRunAction) -> Unit,
) {
    AppBottomSheet(
        onDismiss = { onAction(CollectionRunAction.ClosePart) },
        modifier = Modifier.testTag(CollectTags.PART_SHEET),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(person.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${place(state)} · ${shortDate(state.request.date)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            person.loans.forEach { l ->
                val error = l.loanId in editor.errors
                OutlinedTextField(
                    value = editor.amounts[l.loanId].orEmpty(),
                    onValueChange = { v ->
                        onAction(CollectionRunAction.EditPart { it.copy(amounts = it.amounts + (l.loanId to v)) })
                    },
                    label = {
                        Text(
                            stringResource(
                                Res.string.feature_collect_loan_due,
                                "${l.product} #${l.accountNo}",
                                Amount(l.due, l.code).formatted(),
                            ),
                        )
                    },
                    isError = error,
                    supportingText = if (error) {
                        { Text(amountError(editor.offStep[l.loanId], l.code)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag(CollectTags.PART_AMOUNT_PREFIX + l.loanId),
                )
            }
            if (sheet.paymentTypes.isNotEmpty()) {
                PaymentTypeField(sheet.paymentTypes, sheet.cashTypeId, editor, onAction)
            }
            // The other details only for a type other than cash (FR-COL-03).
            val chosen = editor.paymentTypeId
            if (chosen != null && chosen != sheet.cashTypeId) PaymentDetailFields(editor.details, onAction)
            OutlinedTextField(
                value = editor.receiptNumber,
                onValueChange = { v -> onAction(CollectionRunAction.EditPart { it.copy(receiptNumber = v) }) },
                label = { Text(stringResource(Res.string.feature_collect_receipt)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (editor.nothingEntered) {
                Text(
                    stringResource(Res.string.feature_collect_nothing_entered),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onAction(CollectionRunAction.ClosePart) }) {
                    Text(stringResource(Res.string.feature_collect_cancel))
                }
                Spacer(Modifier.padding(4.dp))
                Button(
                    onClick = { onAction(CollectionRunAction.SavePart) },
                    shape = CircleShape,
                    modifier = Modifier.testTag(CollectTags.PART_DONE),
                ) { Text(stringResource(Res.string.feature_collect_done)) }
            }
        }
    }
}

@Composable
private fun PaymentTypeField(
    types: List<PaymentType>,
    cashTypeId: Int?,
    editor: PartEditor,
    onAction: (CollectionRunAction) -> Unit,
) {
    // What will be posted: the choice, else cash; with no cash type on the server, nothing until chosen.
    val chosen = types.firstOrNull { it.id == editor.paymentTypeId } ?: types.firstOrNull { it.id == cashTypeId }
    AppTextFieldDropdown(
        value = chosen?.name.orEmpty(),
        onOptionSelected = { index, _ ->
            onAction(CollectionRunAction.EditPart { it.copy(paymentTypeId = types[index].id) })
        },
        options = types.map { it.name },
        label = stringResource(Res.string.feature_collect_payment_type),
    )
}

@Composable
private fun PaymentDetailFields(details: PaymentDetails, onAction: (CollectionRunAction) -> Unit) {
    val edit = { change: (PaymentDetails) -> PaymentDetails ->
        onAction(CollectionRunAction.EditPart { it.copy(details = change(it.details)) })
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DetailField(Res.string.feature_collect_account_number, details.accountNumber) { v ->
            edit { it.copy(accountNumber = v) }
        }
        DetailField(Res.string.feature_collect_cheque_number, details.checkNumber) { v ->
            edit { it.copy(checkNumber = v) }
        }
        DetailField(Res.string.feature_collect_routing_code, details.routingCode) { v ->
            edit { it.copy(routingCode = v) }
        }
        DetailField(Res.string.feature_collect_bank_number, details.bankNumber) { v ->
            edit { it.copy(bankNumber = v) }
        }
    }
}

@Composable
private fun DetailField(label: StringResource, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
