/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.loanapplication

import androidx.compose.runtime.Composable
import kpt.core.common.utils.DateHelper
import kpt.core.model.datatable.DatatableFieldType
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loan_disbursed_date
import kpt.feature.loan.generated.resources.feature_loan_external_id
import kpt.feature.loan.generated.resources.feature_loan_fund
import kpt.feature.loan.generated.resources.feature_loan_link_savings
import kpt.feature.loan.generated.resources.feature_loan_officer
import kpt.feature.loan.generated.resources.feature_loan_purpose
import kpt.feature.loan.generated.resources.feature_loan_step_details
import kpt.feature.loan.generated.resources.feature_loan_submission_date
import kpt.feature.loan.generated.resources.feature_loanapp_datatable_no
import kpt.feature.loan.generated.resources.feature_loanapp_datatable_yes
import org.jetbrains.compose.resources.stringResource

/**
 * The Review's Details card (design SoT: review frame) — the values the officer set on the Details
 * step: the two dates always, then external id / purpose / officer / fund / linked savings only when
 * they were filled. Previously the whole Details step was missing from the preview.
 */
@Composable
internal fun DetailsReviewCard(state: LoanApplicationState, onEdit: () -> Unit) {
    val submitted = stringResource(Res.string.feature_loan_submission_date)
    val disbursed = stringResource(Res.string.feature_loan_disbursed_date)
    val externalIdLabel = stringResource(Res.string.feature_loan_external_id)
    val purposeLabel = stringResource(Res.string.feature_loan_purpose)
    val officerLabel = stringResource(Res.string.feature_loan_officer)
    val fundLabel = stringResource(Res.string.feature_loan_fund)
    val linkSavingsLabel = stringResource(Res.string.feature_loan_link_savings)
    val submittedDate = DateHelper.getDateAsStringFromLong(state.date(LoanDate.SUBMITTED_ON))
    val disbursedDate = DateHelper.getDateAsStringFromLong(state.date(LoanDate.EXPECTED_DISBURSEMENT))
    ReviewCard(stringResource(Res.string.feature_loan_step_details), onEdit = onEdit) {
        ReviewRows(
            buildList {
                add { SummaryRow(submitted, submittedDate) }
                add { SummaryRow(disbursed, disbursedDate) }
                state.externalId.takeIf { it.isNotBlank() }?.let { v -> add { SummaryRow(externalIdLabel, v) } }
                state.selections[LoanField.LOAN_PURPOSE]?.label?.let { v -> add { SummaryRow(purposeLabel, v) } }
                state.selections[LoanField.LOAN_OFFICER]?.label?.let { v -> add { SummaryRow(officerLabel, v) } }
                state.selections[LoanField.FUND]?.label?.let { v -> add { SummaryRow(fundLabel, v) } }
                state.selections[LoanField.LINK_SAVINGS]?.label?.let { v -> add { SummaryRow(linkSavingsLabel, v) } }
            },
        )
    }
}

/**
 * One Review card per filled datatable (design SoT: the Contact-details cards). Each stored value is
 * shown the way the officer picked it — a CODE field as its option LABEL (not the raw code id like
 * "155"), a yes/no field as Yes/No, a date as the formatted day; text and numbers pass through.
 */
@Composable
internal fun DatatableReviewCards(
    state: LoanApplicationState,
    steps: List<WizardStep>,
    onAction: (LoanApplicationAction) -> Unit,
) {
    val yes = stringResource(Res.string.feature_loanapp_datatable_yes)
    val no = stringResource(Res.string.feature_loanapp_datatable_no)
    state.datatables.filter { it.fields.isNotEmpty() }.forEach { form ->
        val stepIndex = steps.indexOfFirst { it is DatatableStep && it.table == form.name }
        val filled = form.fields.mapNotNull { field ->
            state.datatableValues(form.name)[field.name]?.takeIf { it.isNotBlank() }?.let { field to it }
        }
        if (filled.isNotEmpty()) {
            ReviewCard(
                title = form.name.humanized(),
                onEdit = { onAction(LoanApplicationAction.OnStepSelected(stepIndex)) },
            ) {
                ReviewRows(
                    filled.map { (field, raw) ->
                        val label = field.name.humanized()
                        val value = when (field.type) {
                            DatatableFieldType.CODE ->
                                field.options.firstOrNull { it.id.toString() == raw }?.label ?: raw
                            DatatableFieldType.BOOLEAN -> if (raw.toBoolean()) yes else no
                            DatatableFieldType.DATE ->
                                raw.toLongOrNull()?.let { DateHelper.getDateAsStringFromLong(it) } ?: raw
                            else -> raw
                        }
                        { SummaryRow(label, value) }
                    },
                )
            }
        }
    }
}
