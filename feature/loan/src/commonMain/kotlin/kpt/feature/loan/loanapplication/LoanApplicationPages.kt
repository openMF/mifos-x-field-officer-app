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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.common.utils.CurrencyFormatter
import kpt.core.common.utils.DateHelper
import kpt.core.designsystem.fieldofficer.component.AppDatePickerTextField
import kpt.core.designsystem.fieldofficer.component.AppOutlinedTextField
import kpt.core.designsystem.fieldofficer.component.AppSweetError
import kpt.core.designsystem.fieldofficer.component.AppTextFieldDropdown
import kpt.core.designsystem.theme.AppTypography
import kpt.core.ui.components.AppCheckBox
import kpt.core.ui.components.AppProgressIndicatorMini
import kpt.core.ui.datatable.DatatableFormFields
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loan_amortization
import kpt.feature.loan.generated.resources.feature_loan_disbursed_date
import kpt.feature.loan.generated.resources.feature_loan_equal_amortization
import kpt.feature.loan.generated.resources.feature_loan_error_pick_an_option
import kpt.feature.loan.generated.resources.feature_loan_error_positive_number
import kpt.feature.loan.generated.resources.feature_loan_external_id
import kpt.feature.loan.generated.resources.feature_loan_fund
import kpt.feature.loan.generated.resources.feature_loan_interest_calculation_period
import kpt.feature.loan.generated.resources.feature_loan_interest_type_method
import kpt.feature.loan.generated.resources.feature_loan_link_savings
import kpt.feature.loan.generated.resources.feature_loan_nominal
import kpt.feature.loan.generated.resources.feature_loan_nominal_frequency
import kpt.feature.loan.generated.resources.feature_loan_number_of_repayments
import kpt.feature.loan.generated.resources.feature_loan_officer
import kpt.feature.loan.generated.resources.feature_loan_partial_period_interest
import kpt.feature.loan.generated.resources.feature_loan_principal
import kpt.feature.loan.generated.resources.feature_loan_purpose
import kpt.feature.loan.generated.resources.feature_loan_repaid_every
import kpt.feature.loan.generated.resources.feature_loan_repayment_day_of_week
import kpt.feature.loan.generated.resources.feature_loan_repayment_frequency
import kpt.feature.loan.generated.resources.feature_loan_repayment_nth_day
import kpt.feature.loan.generated.resources.feature_loan_repayment_strategy
import kpt.feature.loan.generated.resources.feature_loan_schedule_offline
import kpt.feature.loan.generated.resources.feature_loan_schedule_rejected
import kpt.feature.loan.generated.resources.feature_loan_schedule_unavailable
import kpt.feature.loan.generated.resources.feature_loan_submission_date
import kpt.feature.loan.generated.resources.feature_loan_summary_datatable_filled
import kpt.feature.loan.generated.resources.feature_loan_summary_datatables
import kpt.feature.loan.generated.resources.feature_loan_summary_disbursement
import kpt.feature.loan.generated.resources.feature_loan_summary_installments
import kpt.feature.loan.generated.resources.feature_loan_summary_interest
import kpt.feature.loan.generated.resources.feature_loan_summary_principal
import kpt.feature.loan.generated.resources.feature_loan_summary_total
import kpt.feature.loan.generated.resources.feature_loan_template_failed
import kpt.feature.loan.generated.resources.feature_loan_term
import kpt.feature.loan.schedule.ScheduleTable
import kpt.feature.loan.schedule.toScheduleTable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The stepper's pages — adapted from [kpt.feature.loan.newloan]'s. The one structural change: the
 * product is chosen on the LANDING ([ProductLandingPage]), so [DetailsPage] starts at the reference
 * fields rather than the product dropdown. Each page is a plain scrolling Column; the step is state
 * and the content a `when` over it, so a swipe cannot skip the validation Next runs.
 */

/** Step: the reference fields the product's template offers (dates, external id, the detail dropdowns). */
@Composable
internal fun DetailsPage(
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        FieldGap()

        if (state.isLoadingTemplate) {
            AppProgressIndicatorMini(modifier = Modifier.testTag(LoanApplicationTestTags.TEMPLATE_LOADING))
        }
        if (state.templateError) {
            AppSweetError(
                message = stringResource(Res.string.feature_loan_template_failed),
                onclick = { onAction(LoanApplicationAction.OnRetryTemplate) },
                modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.TEMPLATE_ERROR),
            )
        }

        // The rest exists only once the chosen product's template has landed.
        val template = state.template ?: return@Column

        DateField(
            LoanDate.SUBMITTED_ON,
            Res.string.feature_loan_submission_date,
            state,
            onAction,
            LoanApplicationTestTags.SUBMITTED_ON,
        )
        DateField(
            LoanDate.EXPECTED_DISBURSEMENT,
            Res.string.feature_loan_disbursed_date,
            state,
            onAction,
            LoanApplicationTestTags.DISBURSEMENT_DATE,
        )

        FieldGap()
        AppOutlinedTextField(
            value = state.externalId,
            onValueChange = { onAction(LoanApplicationAction.OnExternalIdChanged(it)) },
            label = stringResource(Res.string.feature_loan_external_id),
            modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.EXTERNAL_ID),
        )

        // Each drawn only when the tenant configures options for it — an unconfigured field is absent.
        Dropdown(
            LoanField.LOAN_PURPOSE,
            Res.string.feature_loan_purpose,
            template.loanPurposeOptions.options { it.id to it.name },
            state,
            onAction,
        )
        Dropdown(
            LoanField.LOAN_OFFICER,
            Res.string.feature_loan_officer,
            template.loanOfficerOptions.options { it.id to it.displayName },
            state,
            onAction,
        )
        Dropdown(
            LoanField.FUND,
            Res.string.feature_loan_fund,
            template.fundOptions.options { it.id to it.name },
            state,
            onAction,
        )
        Dropdown(
            LoanField.LINK_SAVINGS,
            Res.string.feature_loan_link_savings,
            template.accountLinkingOptions.options { it.id to it.accountNo },
            state,
            onAction,
        )

        FieldGap()
    }
}

/** Step: the terms, prefilled from the product and validated on Next. */
@Composable
internal fun TermsPage(
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    val template = state.template ?: return

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        NumberField(LoanField.PRINCIPAL, Res.string.feature_loan_principal, state, onAction)
        NumberField(LoanField.NUMBER_OF_REPAYMENTS, Res.string.feature_loan_number_of_repayments, state, onAction)
        NumberField(LoanField.REPAID_EVERY, Res.string.feature_loan_repaid_every, state, onAction)

        Dropdown(
            LoanField.REPAYMENT_FREQUENCY_TYPE,
            Res.string.feature_loan_repayment_frequency,
            template.repaymentFrequencyTypeOptions.options { it.id to it.value },
            state,
            onAction,
        )
        Dropdown(
            LoanField.TERM_FREQUENCY_TYPE,
            Res.string.feature_loan_term,
            template.termFrequencyTypeOptions.options { it.id to it.value },
            state,
            onAction,
        )
        Dropdown(
            LoanField.REPAYMENT_DAY_OF_WEEK,
            Res.string.feature_loan_repayment_day_of_week,
            template.repaymentFrequencyDaysOfWeekTypeOptions.options { it.id to it.value },
            state,
            onAction,
        )
        Dropdown(
            LoanField.REPAYMENT_NTH_DAY,
            Res.string.feature_loan_repayment_nth_day,
            template.repaymentFrequencyNthDayTypeOptions.options { it.id to it.value },
            state,
            onAction,
        )

        NumberField(LoanField.NOMINAL_INTEREST, Res.string.feature_loan_nominal, state, onAction, suffix = "%")
        Dropdown(
            LoanField.NOMINAL_FREQUENCY,
            Res.string.feature_loan_nominal_frequency,
            template.interestRateFrequencyTypeOptions.options { it.id to it.value },
            state,
            onAction,
        )
        Dropdown(
            LoanField.INTEREST_METHOD,
            Res.string.feature_loan_interest_type_method,
            template.interestTypeOptions.options { it.id to it.value },
            state,
            onAction,
        )
        Dropdown(
            LoanField.AMORTIZATION,
            Res.string.feature_loan_amortization,
            template.amortizationTypeOptions.options { it.id to it.value },
            state,
            onAction,
        )

        FieldGap()
        Toggle(LoanToggle.EQUAL_AMORTIZATION, Res.string.feature_loan_equal_amortization, state, onAction)

        Dropdown(
            LoanField.INTEREST_CALCULATION_PERIOD,
            Res.string.feature_loan_interest_calculation_period,
            template.interestCalculationPeriodTypeOptions.options { it.id to it.value },
            state,
            onAction,
        )

        FieldGap()
        Toggle(LoanToggle.INTEREST_PARTIAL_PERIOD, Res.string.feature_loan_partial_period_interest, state, onAction)

        Dropdown(
            field = LoanField.REPAYMENT_STRATEGY,
            label = Res.string.feature_loan_repayment_strategy,
            options = template.strategyOptions(),
            state = state,
            onAction = onAction,
        )

        FieldGap()
    }
}

/** Step: the schedule the SERVER calculates for terms that have not been submitted. */
@Composable
internal fun SchedulePage(
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    // NOT verticalScroll: the schedule table is a LazyColumn that takes the remaining height.
    Column(Modifier.fillMaxSize()) {
        FieldGap()

        when {
            state.isLoadingSchedule -> AppProgressIndicatorMini(
                modifier = Modifier.testTag(LoanApplicationTestTags.SCHEDULE_LOADING),
            )

            state.scheduleError != null -> AppSweetError(
                message = when (val e = state.scheduleError) {
                    ScheduleError.Offline -> stringResource(Res.string.feature_loan_schedule_offline)
                    ScheduleError.Failed -> stringResource(Res.string.feature_loan_schedule_unavailable)
                    is ScheduleError.Rejected ->
                        e.msg ?: stringResource(Res.string.feature_loan_schedule_rejected)
                },
                onclick = { onAction(LoanApplicationAction.OnRetrySchedule) },
                modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.SCHEDULE_ERROR),
            )

            state.schedule != null -> {
                val currency = state.schedule.currency
                ScheduleTable(
                    state.schedule.toScheduleTable(
                        currencyCode = currency?.code.orEmpty(),
                        maxDigits = currency?.decimalPlaces ?: DEFAULT_DECIMALS,
                    ),
                )
            }
        }

        FieldGap()
    }
}

/** Step: what will be submitted, from the schedule the server returned. */
@Composable
internal fun PreviewPage(
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val summaryMaxHeight = maxHeight * SUMMARY_MAX_FRACTION
        Column(Modifier.fillMaxSize()) {
            FieldGap()

            val schedule = state.schedule
            if (schedule == null) {
                // Reachable by walking back, changing a term and forward again: the change cleared it.
                AppSweetError(
                    message = stringResource(Res.string.feature_loan_schedule_unavailable),
                    onclick = { onAction(LoanApplicationAction.OnRetrySchedule) },
                    modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.SCHEDULE_ERROR),
                )
                return@Column
            }

            val code = schedule.currency?.code.orEmpty()
            val digits = schedule.currency?.decimalPlaces ?: DEFAULT_DECIMALS

            Column(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(max = summaryMaxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                PreviewSummary(state, code, digits)
                DatatableSummary(state)
            }

            FieldGap()
            Box(Modifier.fillMaxWidth().weight(1f).testTag(LoanApplicationTestTags.SCHEDULE_TABLE)) {
                ScheduleTable(schedule.toScheduleTable(code, digits))
            }
            FieldGap()
        }
    }
}

/** The page for one checked datatable: its name, then one input per field the officer fills in. */
@Composable
internal fun DatatablePage(
    state: LoanApplicationState,
    table: String,
    onAction: (LoanApplicationAction) -> Unit,
) {
    val form = state.form(table) ?: return

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        FieldGap()
        Text(
            text = table.humanized(),
            style = AppTypography.titleMedium,
            modifier = Modifier.testTag(LoanApplicationTestTags.datatable(table)),
        )
        FieldGap()
        DatatableFormFields(
            form = form,
            values = state.datatableValues(table),
            errors = state.datatableErrors[table].orEmpty(),
            onValueChange = { column, value ->
                onAction(LoanApplicationAction.OnDatatableValueChanged(table, column, value))
            },
            modifier = Modifier.fillMaxWidth(),
        )
        FieldGap()
    }
}

/** The loan's totals, from the schedule the server returned. */
@Composable
private fun PreviewSummary(state: LoanApplicationState, code: String, digits: Int) {
    val schedule = state.schedule ?: return
    Column(
        modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.SUMMARY),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) {
        SummaryRow(
            stringResource(Res.string.feature_loan_summary_disbursement),
            DateHelper.getDateAsStringFromLong(state.date(LoanDate.EXPECTED_DISBURSEMENT)),
        )
        SummaryRow(
            stringResource(Res.string.feature_loan_summary_installments),
            schedule.getListOfActualPeriods().size.toString(),
        )
        SummaryRow(
            stringResource(Res.string.feature_loan_summary_principal),
            amount(schedule.totalPrincipalExpected, code, digits),
        )
        SummaryRow(
            stringResource(Res.string.feature_loan_summary_interest),
            amount(schedule.totalInterestCharged, code, digits),
        )
        SummaryRow(
            stringResource(Res.string.feature_loan_summary_total),
            amount(schedule.totalRepaymentExpected, code, digits),
        )
    }
}

/** One row per datatable that has fields: its name and how many of them are filled in. */
@Composable
private fun DatatableSummary(state: LoanApplicationState) {
    val forms = state.datatables.filter { it.fields.isNotEmpty() }
    if (forms.isEmpty()) return

    FieldGap()
    Column(
        modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.DATATABLE_SUMMARY),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) {
        Text(text = stringResource(Res.string.feature_loan_summary_datatables), style = AppTypography.titleSmall)
        forms.forEach { form ->
            val filled = form.fields.count { state.datatableValues(form.name)[it.name].orEmpty().isNotBlank() }
            SummaryRow(
                form.name.humanized(),
                stringResource(Res.string.feature_loan_summary_datatable_filled, filled, form.fields.size),
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = AppTypography.bodyMedium)
        Text(text = value, style = AppTypography.labelLarge)
    }
}

/** A null total renders EMPTY, not "0.00" — the same distinction the schedule table makes. */
private fun amount(value: Double?, code: String, digits: Int): String {
    value ?: return ""
    return CurrencyFormatter.format(value, code, digits)
}

/** Projects a template option list to (id, label), dropping entries with no id (unsendable). */
private inline fun <T> List<T>.options(select: (T) -> Pair<Int?, String?>): List<LoanOption> =
    mapNotNull { item ->
        val (id, label) = select(item)
        LoanOption(id = id ?: return@mapNotNull null, label = label.orEmpty())
    }

@Composable
private fun Dropdown(
    field: LoanField,
    label: StringResource,
    options: List<LoanOption>,
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    if (options.isEmpty()) return

    FieldGap()
    // Title-case for DISPLAY only (Fineract codelist values like "CAPITAL DE TRABAJO" read harshly in
    // ALL-CAPS); the option's id/code — not its label — is what the payload sends.
    AppTextFieldDropdown(
        value = state.selections[field]?.label?.toDisplayCase().orEmpty(),
        onOptionSelected = { index, _ ->
            options.getOrNull(index)
                ?.let { onAction(LoanApplicationAction.OnOptionSelected(field, it)) }
        },
        options = options.map { it.label.toDisplayCase() },
        label = stringResource(label),
        readOnly = true,
        errorMessage = state.errorFor(field),
        modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.dropdown(field)),
    )
}

@Composable
private fun NumberField(
    field: LoanField,
    label: StringResource,
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
    suffix: String? = null,
) {
    FieldGap()
    AppOutlinedTextField(
        value = state.number(field),
        onValueChange = { onAction(LoanApplicationAction.OnNumberChanged(field, it)) },
        label = stringResource(label),
        keyboardType = KeyboardType.Number,
        isError = field in state.errors,
        errorText = state.errorFor(field),
        // The unit sits inside the field, right-aligned (design SoT: "%"/currency affix).
        trailingIcon = suffix?.let { unit ->
            { Text(text = unit, style = AppTypography.bodyMedium, color = KptTheme.colorScheme.onSurfaceVariant) }
        },
        modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.number(field)),
    )
}

@Composable
private fun Toggle(
    toggle: LoanToggle,
    label: StringResource,
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    AppCheckBox(
        text = stringResource(label),
        checked = state.toggle(toggle),
        onCheckChanged = { onAction(LoanApplicationAction.OnToggled(toggle, it)) },
        modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.toggle(toggle)),
    )
}

@Composable
private fun DateField(
    field: LoanDate,
    label: StringResource,
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
    tag: String,
) {
    FieldGap()
    AppDatePickerTextField(
        value = DateHelper.getDateAsStringFromLong(state.date(field)),
        label = stringResource(label),
        openDatePicker = { onAction(LoanApplicationAction.OpenDatePicker(field)) },
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

/** The error message for one field, or null. The ViewModel names WHICH field; the page owns how it reads. */
@Composable
internal fun LoanApplicationState.errorFor(field: LoanField): String? = when {
    field !in errors -> null
    field in LoanField.requiredPositive || field in LoanField.requiredNonNegative ->
        stringResource(Res.string.feature_loan_error_positive_number)
    else -> stringResource(Res.string.feature_loan_error_pick_an_option)
}

/** `DATOS_DE_LA_PERSONA` becomes `DATOS DE LA PERSONA`; datatable names are snake_case identifiers. */
internal fun String.humanized(): String = replace('_', ' ').trim().toDisplayCase()

/** Fineract's own default when a currency declares no precision. */
private const val DEFAULT_DECIMALS = 2

/** The largest share of the Preview page the summary takes before it scrolls. */
private const val SUMMARY_MAX_FRACTION = 0.5f
