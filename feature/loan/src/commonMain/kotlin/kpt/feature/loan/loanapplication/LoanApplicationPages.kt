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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.common.utils.CurrencyFormatter
import kpt.core.common.utils.DateHelper
import kpt.core.designsystem.fieldofficer.component.AppDatePickerTextField
import kpt.core.designsystem.fieldofficer.component.AppOutlinedTextField
import kpt.core.designsystem.fieldofficer.component.AppSweetError
import kpt.core.designsystem.fieldofficer.component.AppTextFieldDropdown
import kpt.core.designsystem.theme.AppTypography
import kpt.core.designsystem.theme.DesignToken
import kpt.core.ui.components.AppFormShimmer
import kpt.core.ui.components.AppTableShimmer
import kpt.core.ui.datatable.DatatableFormFields
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loan_disbursed_date
import kpt.feature.loan.generated.resources.feature_loan_error_pick_an_option
import kpt.feature.loan.generated.resources.feature_loan_error_positive_number
import kpt.feature.loan.generated.resources.feature_loan_external_id
import kpt.feature.loan.generated.resources.feature_loan_fund
import kpt.feature.loan.generated.resources.feature_loan_interest_calculation_period
import kpt.feature.loan.generated.resources.feature_loan_interest_type_method
import kpt.feature.loan.generated.resources.feature_loan_link_savings
import kpt.feature.loan.generated.resources.feature_loan_nominal
import kpt.feature.loan.generated.resources.feature_loan_number_of_repayments
import kpt.feature.loan.generated.resources.feature_loan_officer
import kpt.feature.loan.generated.resources.feature_loan_principal
import kpt.feature.loan.generated.resources.feature_loan_purpose
import kpt.feature.loan.generated.resources.feature_loan_repaid_every
import kpt.feature.loan.generated.resources.feature_loan_schedule_offline
import kpt.feature.loan.generated.resources.feature_loan_schedule_rejected
import kpt.feature.loan.generated.resources.feature_loan_schedule_unavailable
import kpt.feature.loan.generated.resources.feature_loan_step_product
import kpt.feature.loan.generated.resources.feature_loan_step_schedule
import kpt.feature.loan.generated.resources.feature_loan_step_terms
import kpt.feature.loan.generated.resources.feature_loan_submission_date
import kpt.feature.loan.generated.resources.feature_loan_summary_installments
import kpt.feature.loan.generated.resources.feature_loan_summary_interest
import kpt.feature.loan.generated.resources.feature_loan_summary_principal
import kpt.feature.loan.generated.resources.feature_loan_summary_product
import kpt.feature.loan.generated.resources.feature_loan_summary_repayments
import kpt.feature.loan.generated.resources.feature_loan_summary_total
import kpt.feature.loan.generated.resources.feature_loan_template_failed
import kpt.feature.loan.generated.resources.feature_loan_term
import kpt.feature.loan.generated.resources.feature_loanapp_edit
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
            AppFormShimmer(
                fieldCount = 7,
                modifier = Modifier.testTag(LoanApplicationTestTags.TEMPLATE_LOADING),
            )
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
    val template = state.template
    if (template == null) {
        WizardTemplateLoading(state, onAction)
        return
    }

    // The design SoT (terms frame) shows exactly SIX fields; the remaining Fineract term options
    // default from the product template and ship in the payload without a field of their own.
    val currency = template.currency?.displaySymbol ?: template.currency?.code
    val ratePeriod = template.interestRateFrequencyType?.value?.lowercase()?.let { "% $it" } ?: "%"
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = KptTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
    ) {
        TermsNumberField(
            LoanField.PRINCIPAL,
            Res.string.feature_loan_principal,
            state,
            onAction,
            modifier = Modifier.fillMaxWidth(),
            prefix = currency,
        )
        TermsNumberField(
            LoanField.NUMBER_OF_REPAYMENTS,
            Res.string.feature_loan_number_of_repayments,
            state,
            onAction,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
        ) {
            Box(Modifier.weight(1f)) {
                TermsNumberField(
                    LoanField.REPAID_EVERY,
                    Res.string.feature_loan_repaid_every,
                    state,
                    onAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(Modifier.weight(1f)) {
                TermsDropdownField(
                    LoanField.REPAYMENT_FREQUENCY_TYPE,
                    Res.string.feature_loan_term,
                    template.repaymentFrequencyTypeOptions.options { it.id to it.value },
                    state,
                    onAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        TermsNumberField(
            LoanField.NOMINAL_INTEREST,
            Res.string.feature_loan_nominal,
            state,
            onAction,
            modifier = Modifier.fillMaxWidth(),
            suffix = ratePeriod,
        )
        TermsDropdownField(
            LoanField.INTEREST_METHOD,
            Res.string.feature_loan_interest_type_method,
            template.interestTypeOptions.options { it.id to it.value },
            state,
            onAction,
            modifier = Modifier.fillMaxWidth(),
        )
        TermsDropdownField(
            LoanField.INTEREST_CALCULATION_PERIOD,
            Res.string.feature_loan_interest_calculation_period,
            template.interestCalculationPeriodTypeOptions.options { it.id to it.value },
            state,
            onAction,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** While the chosen product's template loads, a wizard form page shows a form shimmer (or a retry). */
@Composable
private fun WizardTemplateLoading(
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = KptTheme.spacing.md),
    ) {
        if (state.templateError) {
            AppSweetError(
                message = stringResource(Res.string.feature_loan_template_failed),
                onclick = { onAction(LoanApplicationAction.OnRetryTemplate) },
                modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.TEMPLATE_ERROR),
            )
        } else {
            AppFormShimmer(
                fieldCount = 6,
                modifier = Modifier.testTag(LoanApplicationTestTags.TEMPLATE_LOADING),
            )
        }
    }
}

/** A Terms outlined number field (design SoT): optional currency prefix / rate suffix, rounded-sm. */
@Composable
private fun TermsNumberField(
    field: LoanField,
    label: StringResource,
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    suffix: String? = null,
    helper: String? = null,
) {
    AppOutlinedTextField(
        value = state.number(field),
        onValueChange = { onAction(LoanApplicationAction.OnNumberChanged(field, it)) },
        label = stringResource(label),
        error = state.errorFor(field),
        helper = helper,
        prefix = prefix?.takeIf { it.isNotBlank() },
        suffix = suffix?.takeIf { it.isNotBlank() },
        keyboardType = KeyboardType.Number,
        modifier = modifier.testTag(LoanApplicationTestTags.number(field)),
    )
}

/** A Terms dropdown field (design SoT): read-only outlined select, placeable in a 2-column row. */
@Composable
private fun TermsDropdownField(
    field: LoanField,
    label: StringResource,
    options: List<LoanOption>,
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    AppTextFieldDropdown(
        value = state.selections[field]?.label?.toDisplayCase().orEmpty(),
        onOptionSelected = { index, _ ->
            options.getOrNull(index)?.let { onAction(LoanApplicationAction.OnOptionSelected(field, it)) }
        },
        options = options.map { it.label.toDisplayCase() },
        label = stringResource(label),
        readOnly = true,
        errorMessage = state.errorFor(field),
        modifier = modifier.testTag(LoanApplicationTestTags.dropdown(field)),
    )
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
            state.isLoadingSchedule -> AppTableShimmer(
                rowCount = 10,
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

/**
 * The Review step (design SoT: review frame) — the client row (shared scaffold) above a stack of
 * section summary cards, each with an Edit link to its step: Product, Terms, one card per filled
 * datatable, and Schedule. No schedule table here; the Schedule card summarises it.
 */
@Composable
internal fun PreviewPage(
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    val schedule = state.schedule
    if (schedule == null) {
        // Reachable by walking back, changing a term and forward again: the change cleared it.
        Column(Modifier.fillMaxSize().padding(KptTheme.spacing.md)) {
            AppSweetError(
                message = stringResource(Res.string.feature_loan_schedule_unavailable),
                onclick = { onAction(LoanApplicationAction.OnRetrySchedule) },
                modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.SCHEDULE_ERROR),
            )
        }
        return
    }

    val code = schedule.currency?.code.orEmpty()
    val digits = schedule.currency?.decimalPlaces ?: DEFAULT_DECIMALS
    val steps = state.steps
    val jump: (LoanStep) -> () -> Unit = { step ->
        { onAction(LoanApplicationAction.OnStepSelected(steps.indexOf(step))) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.md)
            .testTag(LoanApplicationTestTags.SUMMARY),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
    ) {
        state.selections[LoanField.PRODUCT]?.label?.toDisplayCase()?.let { productName ->
            val product = stringResource(Res.string.feature_loan_summary_product)
            ReviewCard(stringResource(Res.string.feature_loan_step_product), onEdit = jump(LoanStep.PRODUCT)) {
                ReviewRows(listOf { SummaryRow(product, productName) })
            }
        }
        DetailsReviewCard(state, onEdit = jump(LoanStep.DETAILS))
        val principal = stringResource(Res.string.feature_loan_summary_principal)
        val repaymentsLabel = stringResource(Res.string.feature_loan_summary_repayments)
        val interestLabel = stringResource(Res.string.feature_loan_summary_interest)
        ReviewCard(stringResource(Res.string.feature_loan_step_terms), onEdit = jump(LoanStep.TERMS)) {
            ReviewRows(
                buildList {
                    state.double(LoanField.PRINCIPAL)?.let {
                        add { SummaryRow(principal, amount(it, code, digits)) }
                    }
                    reviewRepayments(state).takeIf { it.isNotBlank() }?.let {
                        add { SummaryRow(repaymentsLabel, it) }
                    }
                    reviewInterest(state).takeIf { it.isNotBlank() }?.let {
                        add { SummaryRow(interestLabel, it) }
                    }
                },
            )
        }
        DatatableReviewCards(state, steps, onAction)
        val totalLabel = stringResource(Res.string.feature_loan_summary_total)
        val installmentsLabel = stringResource(Res.string.feature_loan_summary_installments)
        ReviewCard(stringResource(Res.string.feature_loan_step_schedule), onEdit = jump(LoanStep.SCHEDULE)) {
            ReviewRows(
                listOf(
                    { SummaryRow(totalLabel, amount(schedule.totalRepaymentExpected, code, digits)) },
                    { SummaryRow(installmentsLabel, schedule.getListOfActualPeriods().size.toString()) },
                ),
            )
        }
    }
}

/** "<n> <frequency>" from the entered term — e.g. "12 Months" — or "" when the count is unset. */
private fun reviewRepayments(state: LoanApplicationState): String {
    val count = state.int(LoanField.NUMBER_OF_REPAYMENTS) ?: return ""
    val frequency = state.selections[LoanField.REPAYMENT_FREQUENCY_TYPE]?.label?.toDisplayCase().orEmpty()
    return if (frequency.isBlank()) count.toString() else "$count $frequency"
}

/** "<rate>% <method>" from the entered term — e.g. "8.5% Declining Balance" — or "" when unset. */
private fun reviewInterest(state: LoanApplicationState): String {
    val rate = state.number(LoanField.NOMINAL_INTEREST).trim()
    if (rate.isBlank()) return ""
    val method = state.selections[LoanField.INTEREST_METHOD]?.label?.toDisplayCase().orEmpty()
    val percent = "$rate%"
    return if (method.isBlank()) percent else "$percent $method"
}

/**
 * A review section card (design SoT: the review frame's summary cards): a titled tonal
 * `surfaceContainerHigh` card with an Edit link that jumps to its step. Its rows are laid out with
 * [ReviewRows] so a hairline divider sits between each field.
 */
@Composable
internal fun ReviewCard(
    title: String,
    onEdit: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KptTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = KptTheme.spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = title, style = AppTypography.titleMedium, color = KptTheme.colorScheme.onSurface)
            Text(
                text = stringResource(Res.string.feature_loanapp_edit),
                style = AppTypography.labelLarge,
                color = KptTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onEdit),
            )
        }
        content()
    }
}

/**
 * Stacks a card's field rows with a hairline divider between each — the design SoT's `divide-y`:
 * a faint outline-variant line that separates every field from the next, with none above the first
 * row or below the last. Each [SummaryRow] already pads itself vertically, so the dividers breathe.
 */
@Composable
internal fun ReviewRows(rows: List<@Composable () -> Unit>) {
    rows.forEachIndexed { index, row ->
        if (index > 0) {
            HorizontalDivider(
                thickness = DesignToken.padding.dp1,
                color = KptTheme.colorScheme.outlineVariant.copy(alpha = ROW_DIVIDER_ALPHA),
            )
        }
        row()
    }
}

/** The design SoT draws the row dividers at 60% of outline-variant — present but quiet. */
private const val ROW_DIVIDER_ALPHA = 0.6f

/**
 * The page for one checked datatable: one input per field the officer fills in. The step chip in the
 * header already names the datatable, so this page does not repeat the name as a heading.
 */
@Composable
internal fun DatatablePage(
    state: LoanApplicationState,
    table: String,
    onAction: (LoanApplicationAction) -> Unit,
) {
    val form = state.form(table) ?: return

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag(LoanApplicationTestTags.datatable(table)),
    ) {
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

/**
 * A summary row (design SoT: review frame): a MUTED label and a stronger (semibold) value, so the
 * two read as distinct. A short value sits on the right of the same row (the mockup look); a LONG
 * value stacks under the label and takes the FULL card width — a horizontal split squeezed a long
 * value into half the row, so it wrapped into a tall sliver. The length switch keeps short rows tidy
 * and lets a paragraph-length answer read like a paragraph.
 */
@Composable
internal fun SummaryRow(label: String, value: String) {
    if (value.length > LONG_VALUE_CHARS) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = KptTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
        ) {
            Text(
                text = label,
                style = AppTypography.bodyMedium,
                color = KptTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = AppTypography.bodyMedium,
                color = KptTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = KptTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = label,
                style = AppTypography.bodyMedium,
                color = KptTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = AppTypography.bodyMedium,
                color = KptTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.3f),
            )
        }
    }
}

/** A value longer than this stacks under its label and uses the full card width instead of half. */
private const val LONG_VALUE_CHARS = 28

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
