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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.base.store.submit.draft.SavedFormDraft
import kpt.core.base.ui.effects.EventsEffect
import kpt.core.base.ui.generated.resources.draft_save
import kpt.core.base.ui.generated.resources.draft_saved
import kpt.core.base.ui.generated.resources.draft_saved_offline
import kpt.core.base.ui.screen.DefaultEmptyContent
import kpt.core.base.ui.screen.ScreenContent
import kpt.core.base.ui.screen.ScreenStateCta
import kpt.core.base.ui.screen.ScreenStateEmpty
import kpt.core.base.ui.submit.FormDraftBanner
import kpt.core.designsystem.fieldofficer.component.AppScaffold
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.AppTypography
import kpt.core.designsystem.theme.DesignToken
import kpt.core.ui.components.AppProgressIndicatorOverlay
import kpt.core.ui.components.AppStatusDialog
import kpt.core.ui.components.AppTwoButtonRow
import kpt.core.ui.components.ResultStatus
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loan_application
import kpt.feature.loan.generated.resources.feature_loan_application_back_home
import kpt.feature.loan.generated.resources.feature_loan_application_created_message
import kpt.feature.loan.generated.resources.feature_loan_application_created_title
import kpt.feature.loan.generated.resources.feature_loan_application_failure_title
import kpt.feature.loan.generated.resources.feature_loan_application_no_products
import kpt.feature.loan.generated.resources.feature_loan_application_no_products_title
import kpt.feature.loan.generated.resources.feature_loan_application_saved_offline_message
import kpt.feature.loan.generated.resources.feature_loan_application_saved_offline_title
import kpt.feature.loan.generated.resources.feature_loan_back
import kpt.feature.loan.generated.resources.feature_loan_cancel
import kpt.feature.loan.generated.resources.feature_loan_dialog_continue
import kpt.feature.loan.generated.resources.feature_loan_next
import kpt.feature.loan.generated.resources.feature_loan_retry
import kpt.feature.loan.generated.resources.feature_loan_select_date
import kpt.feature.loan.generated.resources.feature_loan_step_details
import kpt.feature.loan.generated.resources.feature_loan_step_preview
import kpt.feature.loan.generated.resources.feature_loan_step_product
import kpt.feature.loan.generated.resources.feature_loan_step_schedule
import kpt.feature.loan.generated.resources.feature_loan_step_terms
import kpt.feature.loan.generated.resources.feature_loan_submit
import kpt.feature.loan.generated.resources.feature_loanapp_change_product
import kpt.feature.loan.generated.resources.feature_loanapp_change_sheet_helper
import kpt.feature.loan.generated.resources.feature_loanapp_change_sheet_title
import kpt.feature.loan.generated.resources.feature_loanapp_delete_confirm_cta
import kpt.feature.loan.generated.resources.feature_loanapp_delete_confirm_message
import kpt.feature.loan.generated.resources.feature_loanapp_delete_confirm_title
import kpt.feature.loan.generated.resources.feature_loanapp_delete_queued_message
import kpt.feature.loan.generated.resources.feature_loanapp_delete_queued_title
import kpt.feature.loan.generated.resources.feature_loanapp_deleted_message
import kpt.feature.loan.generated.resources.feature_loanapp_deleted_title
import kpt.feature.loan.generated.resources.feature_loanapp_modified_message
import kpt.feature.loan.generated.resources.feature_loanapp_modified_title
import kpt.feature.loan.generated.resources.feature_loanapp_modify_title
import kpt.feature.loan.generated.resources.feature_loanapp_new_title
import kpt.feature.loan.generated.resources.feature_loanapp_product_continue
import kpt.feature.loan.generated.resources.feature_loanapp_resume
import kpt.feature.loan.generated.resources.feature_loanapp_step_count
import kpt.feature.loan.generated.resources.feature_loanapp_switch_clear
import kpt.feature.loan.generated.resources.feature_loanapp_switch_keep
import kpt.feature.loan.generated.resources.feature_loanapp_switch_message
import kpt.feature.loan.generated.resources.feature_loanapp_switch_save
import kpt.feature.loan.generated.resources.feature_loanapp_switch_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kpt.core.base.ui.generated.resources.Res as BaseRes

/**
 * The loan-application lifecycle wizard — the product-centric evolution of
 * [kpt.feature.loan.newloan.NewLoanApplicationScreen]. The step is STATE and the content is a `when`
 * over it (no `HorizontalPager`), so a swipe cannot skip the validation Next runs. Each state's
 * CONTAINER follows the design SoT presentation map (ui.yaml#state_presentation,
 * RULE-SCREEN-PRESENTATION-001): the product landing + stepper + results are full-screen; change
 * product is a bottom sheet; the switch-confirm, delete-confirm and submitting progress are dialogs.
 */
@Composable
internal fun LoanApplicationScreen(
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoanApplicationViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val offeredDraft by viewModel.offeredDraft.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()

    EventsEffect(viewModel.eventFlow) { event ->
        when (event) {
            LoanApplicationEvent.NavigateBack -> onBackPressed()
        }
    }

    LoanApplicationContent(
        state = state,
        products = products,
        onAction = remember(viewModel) { { viewModel.trySendAction(it) } },
        modifier = modifier,
        offeredDraft = offeredDraft,
    )
}

/** Stateless half — rendered in tests and previews without Koin. */
@Composable
internal fun LoanApplicationContent(
    state: LoanApplicationState,
    products: ScreenState<List<LoanProductOption>>,
    onAction: (LoanApplicationAction) -> Unit,
    modifier: Modifier = Modifier,
    offeredDraft: SavedFormDraft? = null,
) {
    // A terminal result (created / modified / saved-offline / deleted) supersedes the whole wizard.
    state.result?.let { result ->
        ApplicationResultPage(result, state.mode, onAction, modifier)
        return
    }

    val title = stringResource(
        when {
            state.mode == Mode.MODIFY -> Res.string.feature_loanapp_modify_title
            state.step == LoanStep.PRODUCT -> Res.string.feature_loanapp_new_title
            else -> Res.string.feature_loan_application
        },
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AppScaffold(
            title = title,
            onBackPressed = { onAction(LoanApplicationAction.NavigateBack) },
            actions = {
                if (state.step != LoanStep.PRODUCT) {
                    // Past the landing, a saved draft is resumable from this compact top-bar icon.
                    if (offeredDraft != null) ResumeIconButton(onAction)
                    StepCountLabel(state)
                }
            },
            modifier = modifier.testTag(LoanApplicationTestTags.SCREEN),
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                // The product LANDING shows no stepper chips; the chip row (Product → … → Review)
                // appears once a product is chosen. The client-context row names whose application
                // this is — shown on every step once the product template resolves the client.
                if (state.step != LoanStep.PRODUCT) {
                    StepHeader(state, onAction)
                }
                ClientContextRow(state)

                // The resume-a-saved-draft banner belongs to the LANDING only; on a wizard step the
                // resume affordance is the compact icon in the top bar (design SoT).
                if (state.step == LoanStep.PRODUCT) {
                    offeredDraft?.let {
                        FormDraftBanner(
                            failureReason = it.errorMessage,
                            onResume = { onAction(LoanApplicationAction.ResumeDraft) },
                            onDiscard = { onAction(LoanApplicationAction.DiscardDraft) },
                            modifier = Modifier.padding(horizontal = KptTheme.spacing.md),
                            resumeOnly = it.status == SubmitOutboxStatus.DRAFT,
                        )
                    }
                }

                ScreenContent(
                    state = products,
                    onRetry = { onAction(LoanApplicationAction.OnRetryProducts) },
                    empty = {
                        DefaultEmptyContent(
                            config = ScreenStateEmpty(
                                title = stringResource(Res.string.feature_loan_application_no_products_title),
                                message = stringResource(Res.string.feature_loan_application_no_products),
                                cta = ScreenStateCta(
                                    label = stringResource(Res.string.feature_loan_retry),
                                    onClick = { onAction(LoanApplicationAction.OnRetryProducts) },
                                ),
                            ),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = KptTheme.spacing.md)
                        .testTag(LoanApplicationTestTags.CONTENT),
                ) { productOptions, _ ->
                    WizardStepContent(state, productOptions, onAction)
                }

                // The landing's sticky Continue bar enables the MOMENT a product is picked (the
                // template warms in the background — a single tap, never two); the stepper shows
                // Back/Next only (no save-as-draft button — a draft resumes from the top-bar icon).
                if (state.step == LoanStep.PRODUCT) {
                    ContinueBar(enabled = state.productChosen && !state.isSubmitting, onAction = onAction)
                } else {
                    StepFooter(state, onAction)
                }
            }
        }
        if (state.isSubmitting) {
            AppProgressIndicatorOverlay(
                modifier = Modifier.fillMaxSize().testTag(LoanApplicationTestTags.SUBMITTING),
            )
        }
    }

    LoanApplicationOverlays(state, products, onAction)
}

/** The step's page body — the product landing, or one stepper page. */
@Composable
private fun WizardStepContent(
    state: LoanApplicationState,
    productOptions: List<LoanProductOption>,
    onAction: (LoanApplicationAction) -> Unit,
) {
    when (val step = state.step) {
        LoanStep.PRODUCT -> ProductLandingPage(state, productOptions, onAction)
        LoanStep.DETAILS -> DetailsPage(state, onAction)
        LoanStep.TERMS -> TermsPage(state, onAction)
        LoanStep.SCHEDULE -> SchedulePage(state, onAction)
        is DatatableStep -> DatatablePage(state, step.table, onAction)
        LoanStep.PREVIEW -> PreviewPage(state, onAction)
    }
}

/** The presentation overlays (design SoT): change-product sheet, switch/delete confirms, date picker, dialogs. */
@Composable
private fun LoanApplicationOverlays(
    state: LoanApplicationState,
    products: ScreenState<List<LoanProductOption>>,
    onAction: (LoanApplicationAction) -> Unit,
) {
    if (state.changeProductSheet) ChangeProductSheet(state, products, onAction)
    state.pendingSwitch?.let { SwitchConfirmDialog(onAction) }
    if (state.confirmDelete) DeleteConfirmDialog(onAction)
    state.activeDatePicker?.let { which -> ApplicationDatePicker(which, state, onAction) }
    ApplicationDialogs(state.dialogState, onAction)
}

/**
 * The sticky Continue bar on the product LANDING (design SoT bottom bar): a full-width filled button
 * that advances to the stepper once a product is chosen and its template has loaded.
 */
@Composable
private fun ContinueBar(enabled: Boolean, onAction: (LoanApplicationAction) -> Unit) {
    Button(
        onClick = { onAction(LoanApplicationAction.OnNext) },
        enabled = enabled,
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(
            containerColor = KptTheme.colorScheme.primary,
            contentColor = KptTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = DesignToken.spacing.dp44)
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm)
            .testTag(LoanApplicationTestTags.CONTINUE),
    ) {
        Text(stringResource(Res.string.feature_loanapp_product_continue))
    }
}

/**
 * Re-pick the product from WITHIN the stepper — a bottom sheet over the dimmed step (design SoT
 * presentation: modal_bottom_sheet). Picking a different product raises the switch-confirm when
 * input would be lost; the ViewModel owns that decision.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangeProductSheet(
    state: LoanApplicationState,
    products: ScreenState<List<LoanProductOption>>,
    onAction: (LoanApplicationAction) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onAction(LoanApplicationAction.DismissChangeProduct) },
        sheetState = sheetState,
        modifier = Modifier.testTag(LoanApplicationTestTags.CHANGE_PRODUCT_SHEET),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = KptTheme.spacing.md)) {
            Text(
                text = stringResource(Res.string.feature_loanapp_change_sheet_title),
                style = AppTypography.titleLarge,
                color = KptTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.feature_loanapp_change_sheet_helper),
                style = AppTypography.bodyMedium,
                color = KptTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = KptTheme.spacing.xs),
            )
            FieldGap()
            ProductSearchList(
                query = state.productQuery,
                products = (products as? ScreenState.Content)?.data.orEmpty(),
                selectedId = state.selectionId(LoanField.PRODUCT),
                onQueryChange = { onAction(LoanApplicationAction.OnProductQueryChanged(it)) },
                onPick = { onAction(LoanApplicationAction.OnChangeProductPicked(it)) },
                tag = LoanApplicationTestTags.CHANGE_PRODUCT_LIST,
                maxListHeight = SHEET_LIST_MAX_HEIGHT,
            )
            FieldGap()
        }
    }
}

/** "Step X of N" in the top app bar (design SoT trailing label). */
@Composable
private fun StepCountLabel(state: LoanApplicationState) {
    val steps = state.steps
    Text(
        text = stringResource(Res.string.feature_loanapp_step_count, steps.indexOf(state.step) + 1, steps.size),
        style = AppTypography.labelMedium,
        color = KptTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(end = KptTheme.spacing.sm),
    )
}

/** Resume a saved draft from the top app bar — the compact affordance shown past the landing. */
@Composable
private fun ResumeIconButton(onAction: (LoanApplicationAction) -> Unit) {
    IconButton(
        onClick = { onAction(LoanApplicationAction.ResumeDraft) },
        modifier = Modifier.testTag(LoanApplicationTestTags.RESUME_DRAFT),
    ) {
        Icon(
            imageVector = AppIcons.History,
            contentDescription = stringResource(Res.string.feature_loanapp_resume),
            tint = KptTheme.colorScheme.primary,
        )
    }
}

/**
 * The slim client-context row — whose application this is (design SoT). Shown once the chosen
 * product's template names the client (the wizard has no client until then).
 */
@Composable
private fun ClientContextRow(state: LoanApplicationState) {
    val name = state.template?.clientName?.takeIf { it.isNotBlank() } ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(KptTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.initials(),
                style = AppTypography.labelLarge,
                color = KptTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = AppTypography.titleSmall,
                color = KptTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            state.template?.clientAccountNo?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = AppTypography.bodySmall,
                    color = KptTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** First letters of up to two words — "Lakshmi Devi" -> "LD". */
private fun String.initials(): String =
    trim().split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

/**
 * Changing product with input already entered: Keep current / Save as draft & switch / Switch &
 * clear (design SoT presentation: dialog — a data-losing decision, PR-3). The ViewModel resolves the
 * pending switch per the chosen action.
 */
@Composable
private fun SwitchConfirmDialog(onAction: (LoanApplicationAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(LoanApplicationAction.OnSwitchKeep) },
        title = { Text(stringResource(Res.string.feature_loanapp_switch_title)) },
        text = { Text(stringResource(Res.string.feature_loanapp_switch_message)) },
        confirmButton = {
            TextButton(
                onClick = { onAction(LoanApplicationAction.OnSwitchClear) },
                modifier = Modifier.testTag(LoanApplicationTestTags.SWITCH_CLEAR),
            ) { Text(stringResource(Res.string.feature_loanapp_switch_clear)) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs)) {
                TextButton(
                    onClick = { onAction(LoanApplicationAction.OnSwitchKeep) },
                    modifier = Modifier.testTag(LoanApplicationTestTags.SWITCH_KEEP),
                ) { Text(stringResource(Res.string.feature_loanapp_switch_keep)) }
                TextButton(
                    onClick = { onAction(LoanApplicationAction.OnSwitchSaveDraft) },
                    modifier = Modifier.testTag(LoanApplicationTestTags.SWITCH_SAVE),
                ) { Text(stringResource(Res.string.feature_loanapp_switch_save)) }
            }
        },
        modifier = Modifier.testTag(LoanApplicationTestTags.SWITCH_DIALOG),
    )
}

/** Confirm deleting a pending application (design SoT presentation: dialog — destructive, PR-3). */
@Composable
private fun DeleteConfirmDialog(onAction: (LoanApplicationAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(LoanApplicationAction.OnDeleteDismissed) },
        title = { Text(stringResource(Res.string.feature_loanapp_delete_confirm_title)) },
        text = { Text(stringResource(Res.string.feature_loanapp_delete_confirm_message)) },
        confirmButton = {
            TextButton(
                onClick = { onAction(LoanApplicationAction.OnDeleteConfirmed) },
                modifier = Modifier.testTag(LoanApplicationTestTags.DELETE_CONFIRM),
            ) { Text(stringResource(Res.string.feature_loanapp_delete_confirm_cta)) }
        },
        dismissButton = {
            TextButton(onClick = { onAction(LoanApplicationAction.OnDeleteDismissed) }) {
                Text(stringResource(Res.string.feature_loan_cancel))
            }
        },
        modifier = Modifier.testTag(LoanApplicationTestTags.DELETE_DIALOG),
    )
}

/**
 * The terminal, full-screen result: created / modified / saved-offline / deleted / delete-queued.
 * All are SUCCESS — the officer's work is safely captured either way.
 */
@Composable
private fun ApplicationResultPage(
    result: ApplicationResult,
    mode: Mode,
    onAction: (LoanApplicationAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (titleRes, messageRes) = when (result) {
        ApplicationResult.Submitted -> if (mode == Mode.MODIFY) {
            Res.string.feature_loanapp_modified_title to Res.string.feature_loanapp_modified_message
        } else {
            Res.string.feature_loan_application_created_title to Res.string.feature_loan_application_created_message
        }
        ApplicationResult.SavedOffline ->
            Res.string.feature_loan_application_saved_offline_title to
                Res.string.feature_loan_application_saved_offline_message
        ApplicationResult.Deleted ->
            Res.string.feature_loanapp_deleted_title to Res.string.feature_loanapp_deleted_message
        ApplicationResult.DeleteQueued ->
            Res.string.feature_loanapp_delete_queued_title to Res.string.feature_loanapp_delete_queued_message
    }
    AppStatusDialog(
        status = ResultStatus.SUCCESS,
        btnText = stringResource(Res.string.feature_loan_application_back_home),
        onConfirm = { onAction(LoanApplicationAction.NavigateBack) },
        onDismissRequest = { onAction(LoanApplicationAction.NavigateBack) },
        successTitle = stringResource(titleRes),
        successMessage = stringResource(messageRes),
        failureTitle = stringResource(Res.string.feature_loan_application_failure_title),
        failureMessage = "",
        modifier = modifier.fillMaxSize().testTag(LoanApplicationTestTags.result(result)),
    )
}

/** The server-rejection dialog shown OVER the wizard — the form is kept so pages are not lost. */
@Composable
private fun ApplicationDialogs(
    dialog: LoanApplicationState.DialogState?,
    onAction: (LoanApplicationAction) -> Unit,
) {
    when (dialog) {
        null -> Unit
        is LoanApplicationState.DialogState.Failed -> AppStatusDialog(
            status = ResultStatus.FAILURE,
            btnText = stringResource(Res.string.feature_loan_dialog_continue),
            onConfirm = { onAction(LoanApplicationAction.CloseDialog) },
            onDismissRequest = { onAction(LoanApplicationAction.CloseDialog) },
            successTitle = stringResource(Res.string.feature_loan_application_created_title),
            successMessage = stringResource(Res.string.feature_loan_application_created_message),
            failureTitle = stringResource(Res.string.feature_loan_application_failure_title),
            failureMessage = dialog.msg,
            modifier = Modifier.fillMaxSize().testTag(LoanApplicationTestTags.STATUS_DIALOG),
            secondaryBtnText = stringResource(BaseRes.string.draft_save).takeIf { !dialog.draftSaved },
            onSecondary = { onAction(LoanApplicationAction.SaveDraft) },
            note = when {
                !dialog.draftSaved -> null
                dialog.offline -> stringResource(BaseRes.string.draft_saved_offline)
                else -> stringResource(BaseRes.string.draft_saved)
            },
        )
    }
}

/**
 * The stepper (design SoT: terms/datatable/schedule/review frames) — a horizontally scrollable chip
 * row that AUTO-CENTERS the current step, with "Change product" pinned to the right. A DONE chip
 * (completed, check + indigo) or a STALE chip (visited but now ahead of a jumped-back current, amber)
 * is tappable to jump to that step; CURRENT is filled indigo; UPCOMING is a plain muted outline.
 */
@Composable
private fun StepHeader(state: LoanApplicationState, onAction: (LoanApplicationAction) -> Unit) {
    val steps = state.stepperChips
    val current = steps.indexOf(state.step)
    val listState = rememberLazyListState()
    LaunchedEffect(current, steps.size) {
        if (current < 0) return@LaunchedEffect
        listState.animateScrollToItem(current)
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == current } ?: return@LaunchedEffect
        val viewport = info.viewportEndOffset - info.viewportStartOffset
        listState.animateScrollBy((item.offset - (viewport - item.size) / 2).toFloat())
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f).testTag(LoanApplicationTestTags.STEP_HEADER),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(steps) { index, wizardStep ->
                val label = when (wizardStep) {
                    is LoanStep -> stringResource(wizardStep.label)
                    is DatatableStep -> wizardStep.table.humanized()
                }
                val status = when {
                    index == current -> StepStatus.CURRENT
                    index < current -> StepStatus.DONE
                    index <= state.furthestStepIndex -> StepStatus.STALE
                    else -> StepStatus.UPCOMING
                }
                StepChip(
                    label = label,
                    status = status,
                    onClick = { onAction(LoanApplicationAction.OnStepSelected(index)) }
                        .takeIf { status == StepStatus.DONE || status == StepStatus.STALE },
                )
            }
        }
        TextButton(
            onClick = { onAction(LoanApplicationAction.OpenChangeProduct) },
            modifier = Modifier.testTag(LoanApplicationTestTags.CHANGE_PRODUCT),
        ) {
            Text(
                text = stringResource(Res.string.feature_loanapp_change_product),
                style = AppTypography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

private enum class StepStatus { DONE, CURRENT, STALE, UPCOMING }

@Composable
private fun StepChip(label: String, status: StepStatus, onClick: (() -> Unit)?) {
    val scheme = KptTheme.colorScheme
    val container = if (status == StepStatus.CURRENT) scheme.primary else scheme.surface
    val content = when (status) {
        StepStatus.CURRENT -> scheme.onPrimary
        StepStatus.DONE -> scheme.primary
        StepStatus.STALE -> scheme.tertiary
        StepStatus.UPCOMING -> scheme.onSurfaceVariant
    }
    val border = when (status) {
        StepStatus.CURRENT -> null
        StepStatus.STALE -> BorderStroke(1.dp, scheme.tertiary)
        else -> BorderStroke(1.dp, scheme.outlineVariant)
    }
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = container,
        contentColor = content,
        border = border,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    ) {
        Row(
            modifier = Modifier.heightIn(min = 36.dp).padding(horizontal = KptTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
        ) {
            if (status == StepStatus.DONE) {
                Icon(imageVector = AppIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Text(text = label, style = AppTypography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun StepFooter(
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    val isLast = state.step == state.steps.last()

    AppTwoButtonRow(
        firstBtnText = stringResource(Res.string.feature_loan_back),
        secondBtnText = stringResource(
            if (isLast) Res.string.feature_loan_submit else Res.string.feature_loan_next,
        ),
        onFirstBtnClick = { onAction(LoanApplicationAction.OnBack) },
        onSecondBtnClick = {
            onAction(if (isLast) LoanApplicationAction.OnSubmit else LoanApplicationAction.OnNext)
        },
        isButtonIconVisible = false,
        isSecondButtonEnabled = state.canAdvance,
        firstBtnTestTag = LoanApplicationTestTags.BACK,
        secondBtnTestTag = LoanApplicationTestTags.NEXT,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(DesignToken.spacing.dp44)
            .padding(KptTheme.spacing.md),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApplicationDatePicker(
    which: LoanDate,
    state: LoanApplicationState,
    onAction: (LoanApplicationAction) -> Unit,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = state.date(which),
        selectableDates = remember(which) {
            when (which) {
                LoanDate.SUBMITTED_ON -> NotInTheFuture
                LoanDate.EXPECTED_DISBURSEMENT -> AnyDate
            }
        },
    )

    DatePickerDialog(
        onDismissRequest = { onAction(LoanApplicationAction.CloseDatePicker) },
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis
                        ?.let { onAction(LoanApplicationAction.OnDateChanged(which, it)) }
                    onAction(LoanApplicationAction.CloseDatePicker)
                },
            ) { Text(stringResource(Res.string.feature_loan_select_date)) }
        },
        dismissButton = {
            TextButton(onClick = { onAction(LoanApplicationAction.CloseDatePicker) }) {
                Text(stringResource(Res.string.feature_loan_cancel))
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
private object NotInTheFuture : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) =
        utcTimeMillis <= Clock.System.now().toEpochMilliseconds()
}

@OptIn(ExperimentalMaterial3Api::class)
private object AnyDate : SelectableDates

/** Each stepper step's own heading (the product landing has no chip). */
private val LoanStep.label
    get() = when (this) {
        LoanStep.PRODUCT -> Res.string.feature_loan_step_product
        LoanStep.DETAILS -> Res.string.feature_loan_step_details
        LoanStep.TERMS -> Res.string.feature_loan_step_terms
        LoanStep.SCHEDULE -> Res.string.feature_loan_step_schedule
        LoanStep.PREVIEW -> Res.string.feature_loan_step_preview
    }

/** Stable handles for UI tests and Maestro flows — see RULE-KMP-COMPOSE-UITEST-001. */
internal object LoanApplicationTestTags {
    const val SCREEN = "loanApp:screen"
    const val CONTENT = "loanApp:content"
    const val PRODUCT_LANDING = "loanApp:productLanding"
    const val PRODUCT_LIST = "loanApp:productList"
    const val PRODUCT_SEARCH = "loanApp:productSearch"
    const val CONTINUE = "loanApp:continue"
    const val CHANGE_PRODUCT = "loanApp:changeProduct"
    const val RESUME_DRAFT = "loanApp:resumeDraft"
    const val CHANGE_PRODUCT_SHEET = "loanApp:changeProductSheet"
    const val CHANGE_PRODUCT_LIST = "loanApp:changeProductList"
    const val SWITCH_DIALOG = "loanApp:switchDialog"
    const val SWITCH_KEEP = "loanApp:switchKeep"
    const val SWITCH_SAVE = "loanApp:switchSave"
    const val SWITCH_CLEAR = "loanApp:switchClear"
    const val DELETE_DIALOG = "loanApp:deleteDialog"
    const val DELETE_CONFIRM = "loanApp:deleteConfirm"
    const val SAVE_AND_EXIT = "loanApp:saveAndExit"
    const val STEP_HEADER = "loanApp:stepHeader"
    const val BACK = "loanApp:back"
    const val NEXT = "loanApp:next"
    const val STATUS_DIALOG = "loanApp:statusDialog"
    const val SUBMITTING = "loanApp:submitting"
    const val EXTERNAL_ID = "loanApp:externalId"
    const val SUBMITTED_ON = "loanApp:submittedOn"
    const val DISBURSEMENT_DATE = "loanApp:disbursementDate"
    const val TEMPLATE_LOADING = "loanApp:templateLoading"
    const val TEMPLATE_ERROR = "loanApp:templateError"
    const val SCHEDULE_LOADING = "loanApp:scheduleLoading"
    const val SCHEDULE_ERROR = "loanApp:scheduleError"
    const val SCHEDULE_TABLE = "loanApp:scheduleTable"
    const val SUMMARY = "loanApp:summary"
    const val DATATABLE_SUMMARY = "loanApp:datatableSummary"
    fun productRow(id: Int): String = "loanApp:product:$id"
    fun result(result: ApplicationResult): String = "loanApp:result:${result::class.simpleName}"
    fun datatable(table: String): String = "loanApp:datatable:$table"
    fun dropdown(field: LoanField): String = "loanApp:dropdown:${field.name}"
    fun number(field: LoanField): String = "loanApp:number:${field.name}"
    fun toggle(toggle: LoanToggle): String = "loanApp:toggle:${toggle.name}"
}

/** The largest height the change-product sheet's list takes before it scrolls within the sheet. */
private const val SHEET_LIST_MAX_HEIGHT = 420

/** Spacer the pages share, so every field sits on the same rhythm. */
@Composable
internal fun FieldGap() = Spacer(Modifier.height(KptTheme.spacing.md))
