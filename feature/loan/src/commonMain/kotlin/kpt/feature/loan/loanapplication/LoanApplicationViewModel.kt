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

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.emptyIfContent
import kpt.core.base.store.screen.mapContent
import kpt.core.base.store.submit.draft.FormDraftRepository
import kpt.core.base.store.submit.draft.FormDraftSlot
import kpt.core.base.store.submit.draft.SavedFormDraft
import kpt.core.base.store.submit.draft.isOffline
import kpt.core.base.store.submit.draft.offlineWhenUnsent
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.data.datatable.toEntry
import kpt.core.data.datatable.validate
import kpt.core.data.loan.LoanCommandRepository
import kpt.core.data.loan.LoanRepository
import kpt.core.data.loan.requiredDatatables
import kpt.core.model.datatable.DatatableFieldError
import kpt.core.model.datatable.DatatableForm
import kpt.core.model.draft.CreateForm
import kpt.core.model.loan.LoanTemplate
import kpt.core.model.objects.account.loan.LoanApplicationInput
import kpt.core.model.objects.account.loan.RepaymentSchedule
import kpt.core.model.objects.error.serverErrorMessage
import kpt.core.model.utils.ApiDateFormatter
import kpt.core.model.utils.apiDateMillis
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * The INDIVIDUAL loan-application LIFECYCLE — the product-centric loan-application wizard. One safe
 * [payload] builder, the keyed [selections] map rather than parallel `-1` indices, per-step
 * validation, the offline draft slot — plus the three things that make it the whole lifecycle rather
 * than only create:
 *
 *  1. **Product-first landing.** The FIRST screen is the product picker ([LoanStep.PRODUCT]),
 *     searchable, with NO stepper chips — the stepper is BUILT from the chosen product. The officer
 *     chooses a product, then the stepper (Details → Terms → datatables → Schedule → Review) appears.
 *
 *  2. **Change product by stepping back to the landing.** The product is step 1, so re-choosing it
 *     is just a back-step to [LoanStep.PRODUCT]; picking a DIFFERENT product with entries already
 *     made raises the [LoanApplicationState.pendingSwitch] confirm (Keep / Save draft & switch /
 *     Switch & clear) so the officer never silently loses product-specific input.
 *
 *  3. **Modify + Delete of a pending application.** Opened with a non-null `loanId` the wizard is in
 *     [Mode.MODIFY]: it pre-fills from that loan's draft-equivalent input and submits
 *     [LoanCommandRepository.modifyApplication] (UPDATE_LOAN) rather than create. [deleteApplication]
 *     deletes a pending application (DELETE_LOAN) behind a confirm. Both are only ever REACHED through
 *     a permission-gated GatedLink on the loan-detail, so the lifecycle gate (Submitted-&-pending) is
 *     enforced by the shell, not re-checked here.
 */
@OptIn(ExperimentalTime::class)
internal class LoanApplicationViewModel(
    private val repository: LoanRepository,
    private val commands: LoanCommandRepository,
    savedStateHandle: SavedStateHandle,
    drafts: FormDraftRepository,
    dashboard: DashboardRepository,
) : BaseViewModel<LoanApplicationState, LoanApplicationEvent, LoanApplicationAction>(
    LoanApplicationState(
        clientId = savedStateHandle.get<Int>(CLIENT_ID_KEY) ?: -1,
        // A non-null loanId means "modify this pending application"; null means "create a new one".
        loanId = savedStateHandle.get<Int>(LOAN_ID_KEY)?.takeIf { it > 0 },
        // The loan-detail "Delete application" trigger opens straight on the delete confirm.
        confirmDelete = savedStateHandle.get<Boolean>(START_DELETE_KEY) == true,
    ),
) {

    /**
     * This client's application that did not land. The draft keeps the officer's INPUT only; the
     * product template is fetched again on resume (it is the server's, and may have changed).
     */
    private val draft = FormDraftSlot(
        drafts,
        viewModelScope,
        CreateForm.LOAN.key,
        ownerId = state.clientId.toLong(),
        LoanFormSnapshot.serializer(),
        LoanApplicationInput.serializer(),
    )

    val offeredDraft: StateFlow<SavedFormDraft?> = draft.offered

    private var lastPayload: LoanApplicationInput? = null

    /** A resumed draft's input, kept until a template load succeeds; null when nothing is pending. */
    private var pendingRestore: LoanFormSnapshot? = null

    init {
        // Seed the date defaults from the SERVER business date, not the device clock: the device can run
        // ahead of the server (demo clocks, a frozen Fineract business date), and Fineract rejects a
        // submittedOnDate in its future — which is what made the Schedule step fail to load.
        loadBusinessDate(dashboard)
        // MODIFY opens straight into the pre-filled wizard: read the pending loan, resolve its client
        // and product, pre-fill the editable terms, then load that product's template. CREATE opens on
        // the product landing, which warms every product's template as its [products] stream loads.
        if (state.mode == Mode.MODIFY) prefillFromExistingLoan()
    }

    /**
     * Loads the server business date once and keeps it as the default for the date fields (via
     * [LoanApplicationState.businessDateMillis]), converted through the date SoT ([apiDateMillis]).
     * A date the officer picks still wins; this only replaces the device-clock fallback.
     */
    private fun loadBusinessDate(dashboard: DashboardRepository) {
        viewModelScope.launch {
            val iso = dashboard.businessDateStream(viewModelScope).state
                .firstOrNull { it is ScreenState.Content }
                ?.let { (it as ScreenState.Content<String>).data }
                ?: return@launch
            mutableStateFlow.value = state.copy(businessDateMillis = apiDateMillis(iso))
        }
    }

    /**
     * MODIFY: read the pending loan once, restore its client + product + terms into the wizard, then
     * load the template. Reuses [pendingRestore] so the loan's own values win over the template's
     * defaults — exactly as a resumed draft does.
     */
    private fun prefillFromExistingLoan() {
        val loanId = state.loanId ?: return
        mutableStateFlow.value = state.copy(step = LoanStep.DETAILS, furthestStepIndex = 1, isLoadingTemplate = true)

        viewModelScope.launch {
            val loan = repository.loanStream(loanId, viewModelScope).state
                .firstOrNull { it is ScreenState.Content }
                ?.let { (it as? ScreenState.Content)?.data }
            val productId = loan?.loanProductId

            if (loan == null || productId == null) {
                mutableStateFlow.value = state.copy(isLoadingTemplate = false, templateError = loan != null)
                return@launch
            }

            val product = LoanOption(id = productId, label = loan.loanProductName.orEmpty())
            pendingRestore = LoanFormSnapshot(
                numbers = buildMap {
                    loan.principal?.let { put(LoanField.PRINCIPAL, it.toString()) }
                    loan.numberOfRepayments?.let { put(LoanField.NUMBER_OF_REPAYMENTS, it.toString()) }
                    loan.repaymentEvery?.let { put(LoanField.REPAID_EVERY, it.toString()) }
                    loan.interestRatePerPeriod?.let { put(LoanField.NOMINAL_INTEREST, it.toString()) }
                },
                selections = mapOf(LoanField.PRODUCT to product),
            )
            mutableStateFlow.value = state.copy(
                clientId = loan.clientId ?: state.clientId,
                selections = mapOf(LoanField.PRODUCT to product),
            )
            loadTemplate(productId)
        }
    }

    private fun keepDraft(payload: LoanApplicationInput, failure: String?) = draft.keep(
        title = state.selections[LoanField.PRODUCT]?.label.orEmpty(),
        state = LoanFormSnapshot.of(state),
        payload = payload,
        failure = failure,
    )

    private val productsStream = repository.loanProductsStream(viewModelScope)

    /** CREATE warms every product's template once, when the product catalog first lands (see [products]). */
    private var productTemplatesWarmed = false

    /** The tenant's loan products. Choosing one is what starts the form. */
    val products: StateFlow<ScreenState<List<LoanProductOption>>> = productsStream.state
        .onEach {
            // Warm every product's (client, product) template on the SAME stream the picker's list comes
            // from, the moment the catalog lands — so picking a product is a cache hit, not a network
            // wait. CREATE only (MODIFY loads just its one product); once per VM; fire-and-forget, so a
            // warm failure just means the on-pick loadTemplate() fetches that product normally.
            if (it is ScreenState.Content && !productTemplatesWarmed && state.mode != Mode.MODIFY) {
                state.clientId.takeIf { c -> c > 0 }?.let { clientId ->
                    productTemplatesWarmed = true
                    viewModelScope.launch { repository.prefetchProductTemplates(clientId) }
                }
            }
        }
        .mapContent { products, _ ->
            products.mapNotNull { product ->
                // A product with no id cannot be applied for, so it is not offered.
                LoanProductOption(
                    id = product.id ?: return@mapNotNull null,
                    name = product.name.orEmpty(),
                    minPrincipal = product.minPrincipal ?: product.principal,
                    maxPrincipal = product.maxPrincipal,
                    interestRatePerPeriod = product.interestRatePerPeriod,
                    interestFrequency = product.interestRateFrequencyType?.value,
                    maxRepayments = product.maxNumberOfRepayments ?: product.numberOfRepayments,
                    currencyCode = product.currency?.code,
                    // Prefer the server's display symbol ("Rs", "₹") over the ISO code for the card.
                    currencySymbol = product.currency?.displaySymbol,
                )
            }
        }
        .emptyIfContent { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), ScreenState.Loading)

    override fun handleAction(action: LoanApplicationAction) {
        when (action) {
            LoanApplicationAction.NavigateBack -> sendEvent(LoanApplicationEvent.NavigateBack)
            LoanApplicationAction.OnRetryProducts -> productsStream.retry()
            LoanApplicationAction.CloseDialog -> mutableStateFlow.value = state.copy(dialogState = null)

            LoanApplicationAction.OnRetryTemplate ->
                state.selectionId(LoanField.PRODUCT)?.let(::loadTemplate)

            LoanApplicationAction.ResumeDraft,
            LoanApplicationAction.DiscardDraft,
            LoanApplicationAction.SaveDraft,
            LoanApplicationAction.SaveAndExit,
            -> handleDraftAction(action)

            is LoanApplicationAction.OnProductSelected,
            is LoanApplicationAction.OnOptionSelected,
            is LoanApplicationAction.OnNumberChanged,
            is LoanApplicationAction.OnExternalIdChanged,
            is LoanApplicationAction.OnToggled,
            is LoanApplicationAction.OnDateChanged,
            is LoanApplicationAction.OpenDatePicker,
            LoanApplicationAction.CloseDatePicker,
            is LoanApplicationAction.OnDatatableValueChanged,
            is LoanApplicationAction.OnProductQueryChanged,
            -> handleFormEdit(action)

            LoanApplicationAction.OnSwitchKeep,
            LoanApplicationAction.OnSwitchSaveDraft,
            LoanApplicationAction.OnSwitchClear,
            -> handleProductSwitch(action)

            LoanApplicationAction.OnDeleteClicked,
            LoanApplicationAction.OnDeleteDismissed,
            LoanApplicationAction.OnDeleteConfirmed,
            -> handleDelete(action)

            LoanApplicationAction.OnNext -> advance()
            LoanApplicationAction.OnBack -> goToStep(state.steps.indexOf(state.step) - 1)
            is LoanApplicationAction.OnStepSelected -> goToStep(action.index)
            LoanApplicationAction.OnRetrySchedule -> previewSchedule()
            LoanApplicationAction.OnSubmit -> submit()
        }
    }

    private fun handleDraftAction(action: LoanApplicationAction) {
        when (action) {
            LoanApplicationAction.ResumeDraft -> draft.resume()?.let { restored ->
                val productId = restored.selections[LoanField.PRODUCT]?.id ?: return@let
                mutableStateFlow.value = state.copy(
                    selections = restored.selections,
                    template = null,
                    schedule = null,
                    step = LoanStep.TERMS,
                    furthestStepIndex = 1,
                )
                pendingRestore = restored
                loadTemplate(productId)
            }
            LoanApplicationAction.DiscardDraft -> draft.discard()
            LoanApplicationAction.SaveDraft -> lastPayload?.let { payload ->
                val failed = state.dialogState as? LoanApplicationState.DialogState.Failed
                keepDraft(payload, failure = failed?.msg ?: FAILED_MSG)
                mutableStateFlow.value = state.copy(dialogState = failed?.copy(draftSaved = true))
            }
            // "Save & exit" mid-form: keep what is filled so far as a resume-only draft (never
            // auto-sent — the form is unfinished) and leave. Resuming re-fetches the template, so a
            // half-filled application survives a restart and even a product-form change.
            LoanApplicationAction.SaveAndExit -> {
                payload()?.let { payload ->
                    draft.saveDraft(
                        title = state.selections[LoanField.PRODUCT]?.label.orEmpty(),
                        state = LoanFormSnapshot.of(state),
                        payload = payload,
                    )
                }
                sendEvent(LoanApplicationEvent.NavigateBack)
            }
            else -> Unit
        }
    }

    private fun handleFormEdit(action: LoanApplicationAction) {
        when (action) {
            is LoanApplicationAction.OnProductSelected -> selectProduct(action.product)

            is LoanApplicationAction.OnProductQueryChanged ->
                mutableStateFlow.value = state.copy(productQuery = action.query)

            is LoanApplicationAction.OnOptionSelected -> mutableStateFlow.value = state.copy(
                selections = state.selections + (action.field to action.option),
                errors = state.errors - action.field,
                // Any change to the terms invalidates a schedule already previewed.
                schedule = if (action.field.affectsSchedule) null else state.schedule,
            )

            is LoanApplicationAction.OnNumberChanged -> mutableStateFlow.value = state.copy(
                numbers = state.numbers + (action.field to action.value),
                errors = state.errors - action.field,
                schedule = if (action.field.affectsSchedule) null else state.schedule,
            )

            is LoanApplicationAction.OnExternalIdChanged ->
                mutableStateFlow.value = state.copy(externalId = action.value)

            is LoanApplicationAction.OnToggled -> mutableStateFlow.value = state.copy(
                toggles = state.toggles + (action.toggle to action.selected),
                schedule = null,
            )

            is LoanApplicationAction.OnDateChanged -> mutableStateFlow.value = state.copy(
                dates = state.dates + (action.field to action.millis),
                schedule = null,
            )

            is LoanApplicationAction.OpenDatePicker ->
                mutableStateFlow.value = state.copy(activeDatePicker = action.field)

            LoanApplicationAction.CloseDatePicker ->
                mutableStateFlow.value = state.copy(activeDatePicker = null)

            is LoanApplicationAction.OnDatatableValueChanged -> mutableStateFlow.value = state.copy(
                datatableValues = state.datatableValues +
                    (action.table to state.datatableValues(action.table) + (action.column to action.value)),
                datatableErrors = state.datatableErrors +
                    (action.table to state.datatableErrors[action.table].orEmpty() - action.column),
            )

            else -> Unit
        }
    }

    private fun handleProductSwitch(action: LoanApplicationAction) {
        when (action) {
            LoanApplicationAction.OnSwitchKeep -> mutableStateFlow.value = state.copy(pendingSwitch = null)
            LoanApplicationAction.OnSwitchSaveDraft -> saveDraftThenSwitch()
            LoanApplicationAction.OnSwitchClear -> state.pendingSwitch?.let(::switchProduct)
            else -> Unit
        }
    }

    private fun handleDelete(action: LoanApplicationAction) {
        when (action) {
            LoanApplicationAction.OnDeleteClicked -> mutableStateFlow.value = state.copy(confirmDelete = true)
            LoanApplicationAction.OnDeleteDismissed -> mutableStateFlow.value = state.copy(confirmDelete = false)
            LoanApplicationAction.OnDeleteConfirmed -> deleteApplication()
            else -> Unit
        }
    }

    /** Keep the current entries as an offline-resilient draft, then switch to [pendingSwitch]. */
    private fun saveDraftThenSwitch() {
        val target = state.pendingSwitch ?: return
        payload()?.let { payload ->
            draft.saveDraft(
                title = state.selections[LoanField.PRODUCT]?.label.orEmpty(),
                state = LoanFormSnapshot.of(state),
                payload = payload,
            )
        }
        switchProduct(target)
    }

    /** Discard product-specific input and load [product]'s template, rebuilding the steps. */
    private fun switchProduct(product: LoanProductOption) {
        pendingRestore = null
        mutableStateFlow.value = state.copy(
            selections = mapOf(LoanField.PRODUCT to product.asOption()),
            numbers = emptyMap(),
            errors = emptySet(),
            template = null,
            schedule = null,
            datatables = emptyList(),
            datatableValues = emptyMap(),
            datatableErrors = emptyMap(),
            pendingSwitch = null,
            step = LoanStep.DETAILS,
            furthestStepIndex = 1,
        )
        loadTemplate(product.id)
    }

    /**
     * Choose [product] on the landing: show its check and warm the template so Continue is ready,
     * while STAYING on the landing (the sticky Continue advances — design SoT). Re-tapping the
     * already-chosen product is a no-op, so it never clears the template and disables Continue.
     * Re-picking a DIFFERENT product after entries exist (the officer stepped back to Product) raises
     * the Keep / Save-draft / Clear confirm rather than discarding them silently.
     */
    private fun selectProduct(product: LoanProductOption) {
        if (product.id == state.selectionId(LoanField.PRODUCT)) return
        if (state.hasProductSpecificInput) {
            mutableStateFlow.value = state.copy(pendingSwitch = product)
            return
        }
        pendingRestore = null
        // Clearing the WHOLE map: every option list in it came from the previous product's template.
        mutableStateFlow.value = state.copy(
            selections = mapOf(LoanField.PRODUCT to product.asOption()),
            numbers = emptyMap(),
            errors = emptySet(),
            template = null,
            schedule = null,
            datatables = emptyList(),
            datatableValues = emptyMap(),
            datatableErrors = emptyMap(),
        )
        loadTemplate(product.id)
    }

    /** Loads [productId]'s template; a [pendingRestore] draft's input wins over the template's defaults. */
    private fun loadTemplate(productId: Int) {
        mutableStateFlow.value = state.copy(isLoadingTemplate = true, templateError = false)

        viewModelScope.launch {
            val template = repository.loanTemplate(state.clientId, productId)
            val restore = pendingRestore

            mutableStateFlow.value = if (template == null) {
                state.copy(isLoadingTemplate = false, templateError = true)
            } else {
                pendingRestore = null
                val forms = template.requiredDatatables()
                state.copy(
                    isLoadingTemplate = false,
                    templateError = false,
                    template = template,
                    datatables = forms,
                    datatableValues = (restore?.datatableValues ?: state.datatableValues).keptFor(forms),
                    datatableErrors = emptyMap(),
                    numbers = template.defaultNumbers() + restore?.numbers.orEmpty(),
                    // Prefilled by matching the template's OWN chosen value against its option list;
                    // `firstOrNull`, never `indexOfFirst` — a miss leaves the field unchosen.
                    selections = state.selections + template.defaultSelections() + restore?.selections.orEmpty(),
                    dates = state.dates + restore?.dates.orEmpty(),
                    toggles = state.toggles + restore?.toggles.orEmpty(),
                    externalId = restore?.externalId ?: state.externalId,
                )
            }
        }
    }

    /** Validate THIS step, then move on — or preview the schedule when entering that step. */
    private fun advance() {
        if (!validate(state.step)) return

        val steps = state.steps
        val nextIndex = steps.indexOf(state.step) + 1
        val next = steps.getOrNull(nextIndex) ?: return
        mutableStateFlow.value = state.copy(
            step = next,
            furthestStepIndex = maxOf(state.furthestStepIndex, nextIndex),
        )
        if (next == LoanStep.SCHEDULE) previewSchedule()
    }

    /** Records [step]'s refused fields in state and answers whether it has none. */
    private fun validate(step: WizardStep): Boolean = when (step) {
        is LoanStep -> {
            val missing = step.missing(state)
            mutableStateFlow.value = state.copy(errors = missing)
            missing.isEmpty()
        }

        is DatatableStep -> {
            val refused = state.form(step.table)?.validate(state.datatableValues(step.table)).orEmpty()
            mutableStateFlow.value = state.copy(datatableErrors = state.datatableErrors + (step.table to refused))
            refused.isEmpty()
        }
    }

    /**
     * Move to step [index]: Back (current − 1) or a chip tap. A negative index (Back from the landing)
     * exits the wizard. Only a reachable step (≤ the furthest reached) is honoured; jumping back leaves
     * the steps ahead STALE, and a Schedule with no preview yet re-fetches one.
     */
    private fun goToStep(index: Int) {
        if (index < 0) {
            sendEvent(LoanApplicationEvent.NavigateBack)
            return
        }
        val target = state.steps.getOrNull(index)
            ?.takeIf { index <= state.furthestStepIndex && it != state.step } ?: return
        mutableStateFlow.value = state.copy(step = target)
        if (target == LoanStep.SCHEDULE && state.schedule == null) previewSchedule()
    }

    private fun previewSchedule() {
        val payload = payload() ?: return
        mutableStateFlow.value = state.copy(isLoadingSchedule = true, scheduleError = null)

        viewModelScope.launch {
            mutableStateFlow.value = when (val result = commands.calculateScheduleWithRetry(payload)) {
                is MutationResult.Applied ->
                    state.copy(isLoadingSchedule = false, scheduleError = null, schedule = result.value)

                is MutationResult.Blocked -> state.copy(
                    isLoadingSchedule = false,
                    scheduleError = if (result.reason == BlockReason.OFFLINE) {
                        ScheduleError.Offline
                    } else {
                        ScheduleError.Failed
                    },
                )

                is MutationResult.Failed -> {
                    Logger.e(tag = TAG, throwable = result.cause) { "schedule preview failed" }
                    state.copy(
                        isLoadingSchedule = false,
                        scheduleError = ScheduleError.Rejected(result.cause.serverErrorMessage()),
                    )
                }

                is MutationResult.Conflicted ->
                    state.copy(isLoadingSchedule = false, scheduleError = ScheduleError.Failed)
            }
        }
    }

    private fun submit() {
        if (state.isSubmitting) return

        // Every step re-validated, not only the last: the officer can walk BACK and empty a field.
        val missing = LoanStep.formSteps.flatMap { it.missing(state) }.toSet()
        val refused = state.datatables
            .associate { form -> form.name to form.validate(state.datatableValues(form.name)) }
            .filterValues { it.isNotEmpty() }
        if (missing.isEmpty() && refused.isEmpty()) {
            payload()?.let(::sendApplication)
            return
        }
        mutableStateFlow.value = state.copy(
            errors = missing,
            datatableErrors = refused,
            step = state.steps.firstOrNull { step ->
                when (step) {
                    is LoanStep -> step.missing(state).isNotEmpty()
                    is DatatableStep -> step.table in refused
                }
            } ?: state.step,
        )
    }

    /** CREATE (new application) or UPDATE (modifying a pending one), by [LoanApplicationState.mode]. */
    private fun sendApplication(payload: LoanApplicationInput) {
        lastPayload = payload
        mutableStateFlow.value = state.copy(isSubmitting = true, dialogState = null)

        viewModelScope.launch {
            val loanId = state.loanId
            val outcome = if (state.mode == Mode.MODIFY && loanId != null) {
                commands.modifyApplication(loanId, payload)
            } else {
                commands.createLoanAccount(payload)
            }.offlineWhenUnsent()

            when (outcome) {
                is MutationResult.Applied -> {
                    draft.clear()
                    // The loan to open from the result screen: the known id when modifying, else the
                    // new id Fineract returned for the create (null only for an offline-queued send).
                    mutableStateFlow.value = state.copy(
                        isSubmitting = false,
                        result = ApplicationResult.Submitted,
                        resultLoanId = loanId ?: (outcome.value as? Int),
                    )
                }

                is MutationResult.Blocked -> {
                    if (outcome.isOffline) {
                        keepDraft(payload, failure = null)
                        mutableStateFlow.value = state.copy(
                            isSubmitting = false,
                            result = ApplicationResult.SavedOffline,
                        )
                    } else {
                        mutableStateFlow.value = state.copy(
                            isSubmitting = false,
                            dialogState = LoanApplicationState.DialogState.Failed(FAILED_MSG),
                        )
                    }
                }

                is MutationResult.Failed -> {
                    Logger.e(tag = TAG, throwable = outcome.cause) { "submit loan application failed" }
                    mutableStateFlow.value = state.copy(
                        isSubmitting = false,
                        dialogState = LoanApplicationState.DialogState.Failed(
                            outcome.cause.serverErrorMessage() ?: FAILED_MSG,
                        ),
                    )
                }

                is MutationResult.Conflicted -> mutableStateFlow.value = state.copy(
                    isSubmitting = false,
                    dialogState = LoanApplicationState.DialogState.Failed(FAILED_MSG),
                )
            }
        }
    }

    /** Delete a Submitted-&-pending application (DELETE_LOAN), offline-queued like every command. */
    private fun deleteApplication() {
        val loanId = state.loanId ?: return
        if (state.isSubmitting) return
        mutableStateFlow.value = state.copy(isSubmitting = true, confirmDelete = false)

        viewModelScope.launch {
            when (val outcome = commands.deleteApplication(loanId).offlineWhenUnsent()) {
                is MutationResult.Applied ->
                    mutableStateFlow.value = state.copy(isSubmitting = false, result = ApplicationResult.Deleted)

                is MutationResult.Blocked ->
                    if (outcome.isOffline) {
                        mutableStateFlow.value =
                            state.copy(isSubmitting = false, result = ApplicationResult.DeleteQueued)
                    } else {
                        mutableStateFlow.value = state.copy(
                            isSubmitting = false,
                            dialogState = LoanApplicationState.DialogState.Failed(DELETE_FAILED_MSG),
                        )
                    }

                is MutationResult.Failed -> {
                    Logger.e(tag = TAG, throwable = outcome.cause) { "delete loan application failed" }
                    mutableStateFlow.value = state.copy(
                        isSubmitting = false,
                        dialogState = LoanApplicationState.DialogState.Failed(
                            outcome.cause.serverErrorMessage() ?: DELETE_FAILED_MSG,
                        ),
                    )
                }

                is MutationResult.Conflicted -> mutableStateFlow.value = state.copy(
                    isSubmitting = false,
                    dialogState = LoanApplicationState.DialogState.Failed(DELETE_FAILED_MSG),
                )
            }
        }
    }

    /**
     * The ONE payload builder, for the schedule preview, the create AND the modify submit.
     *
     * Returns null only when the product is unchosen (step-1 already refuses that) — a type-level
     * guard, not a silent exit. Every option read goes through [LoanApplicationState.selectionId],
     * null for unchosen rather than indexing a list, and every number through `toDoubleOrNull` /
     * `toIntOrNull`.
     */
    private fun payload(): LoanApplicationInput? {
        val productId = state.selectionId(LoanField.PRODUCT) ?: return null
        val repaymentEvery = state.int(LoanField.REPAID_EVERY)
        val numberOfRepayments = state.int(LoanField.NUMBER_OF_REPAYMENTS)

        return LoanApplicationInput(
            clientId = state.clientId,
            productId = productId,
            loanType = INDIVIDUAL_LOAN_TYPE,
            principal = state.double(LoanField.PRINCIPAL),
            numberOfRepayments = numberOfRepayments,
            interestRatePerPeriod = state.double(LoanField.NOMINAL_INTEREST),
            repaymentEvery = repaymentEvery,
            loanTermFrequency = (numberOfRepayments ?: 0) * (repaymentEvery ?: 0),
            loanTermFrequencyType = state.selectionId(LoanField.TERM_FREQUENCY_TYPE),
            repaymentFrequencyType = state.selectionId(LoanField.REPAYMENT_FREQUENCY_TYPE),
            repaymentFrequencyDayOfWeekType = state.selectionId(LoanField.REPAYMENT_DAY_OF_WEEK),
            repaymentFrequencyNthDayType = state.selectionId(LoanField.REPAYMENT_NTH_DAY),
            amortizationType = state.selectionId(LoanField.AMORTIZATION),
            interestType = state.selectionId(LoanField.INTEREST_METHOD),
            interestCalculationPeriodType = state.selectionId(LoanField.INTEREST_CALCULATION_PERIOD),
            transactionProcessingStrategyCode = state.selectionCode(LoanField.REPAYMENT_STRATEGY),
            allowPartialPeriodInterestCalculation = state.toggle(LoanToggle.INTEREST_PARTIAL_PERIOD),
            loanPurposeId = state.selectionId(LoanField.LOAN_PURPOSE),
            fundId = state.selectionId(LoanField.FUND),
            loanOfficerId = state.selectionId(LoanField.LOAN_OFFICER),
            linkAccountId = state.selectionId(LoanField.LINK_SAVINGS),
            submittedOnDate = ApiDateFormatter.formatForApi(state.date(LoanDate.SUBMITTED_ON)),
            expectedDisbursementDate =
            ApiDateFormatter.formatForApi(state.date(LoanDate.EXPECTED_DISBURSEMENT)),
            dateFormat = ApiDateFormatter.DATE_FORMAT,
            locale = ApiDateFormatter.LOCALE,
            externalId = state.externalId.trim().takeIf { it.isNotBlank() },
            datatables = state.datatables.map { it.toEntry(state.datatableValues(it.name)) },
        )
    }

    private companion object {
        const val TAG = "LoanApplication"
        const val CLIENT_ID_KEY = "clientId"
        const val LOAN_ID_KEY = "loanId"
        const val START_DELETE_KEY = "startDelete"

        /** Fineract's `loanType` for a loan attached to a CLIENT. */
        const val INDIVIDUAL_LOAN_TYPE = "individual"

        const val STATE_TIMEOUT_MS = 5_000L
        const val FAILED_MSG = "Could not submit this loan application."
        const val DELETE_FAILED_MSG = "Could not delete this loan application."
    }
}

/** Positive and parseable. A principal, term count or rate of zero is not an application. */
private fun String.isPositiveNumber(): Boolean = trim().toDoubleOrNull()?.let { it > 0 } == true

/** Parseable and not negative — a grace period or tolerance of zero is meaningful. */
private fun String.isNonNegativeNumber(): Boolean = trim().toDoubleOrNull()?.let { it >= 0 } == true

/**
 * The schedule preview is an idempotent POST (it changes nothing on the server). The shared Mifos
 * gateway can hand back a transient failure on the FIRST (cold) call even though it answers 200 on
 * retry — observed on device: the first attempt shows "could not calculate", a retry renders the
 * table. Retry a bounded number of times before returning the final outcome — but never past an
 * OFFLINE block, which is a real state, not a transient blip.
 */
private suspend fun LoanCommandRepository.calculateScheduleWithRetry(
    payload: LoanApplicationInput,
): MutationResult<RepaymentSchedule> {
    var result = calculateLoanSchedule(payload)
    var attempt = 0
    while (attempt < SCHEDULE_RETRIES && result.isTransientScheduleFailure()) {
        delay(SCHEDULE_RETRY_DELAY_MS)
        result = calculateLoanSchedule(payload)
        attempt++
    }
    return result
}

/** A schedule result worth retrying: a non-offline block, a failure, or a conflict. Applied is terminal. */
private fun MutationResult<RepaymentSchedule>.isTransientScheduleFailure(): Boolean = when (this) {
    is MutationResult.Applied -> false
    is MutationResult.Blocked -> reason != BlockReason.OFFLINE
    is MutationResult.Failed -> true
    is MutationResult.Conflicted -> true
}

private const val SCHEDULE_RETRIES = 2
private const val SCHEDULE_RETRY_DELAY_MS = 600L

/** This PRODUCT's terms, as the form's starting values. A null field starts BLANK, not at "0". */
private fun LoanTemplate.defaultNumbers(): Map<LoanField, String> = buildMap {
    // A whole amount prefills as "5000", not "5000.0" — the trailing ".0" reads as a precision the
    // product does not have and clutters the field.
    principal?.let { put(LoanField.PRINCIPAL, it.toString().removeSuffix(".0")) }
    numberOfRepayments?.let { put(LoanField.NUMBER_OF_REPAYMENTS, it.toString()) }
    interestRatePerPeriod?.let { put(LoanField.NOMINAL_INTEREST, it.toString().removeSuffix(".0")) }
    repaymentEvery?.let { put(LoanField.REPAID_EVERY, it.toString()) }
}

/** The template's own chosen option for each type field, matched against its option list. */
private fun LoanTemplate.defaultSelections(): Map<LoanField, LoanOption> = buildMap {
    amortizationTypeOptions.firstOrNull { it.value == amortizationType?.value }
        ?.let { o -> o.id?.let { put(LoanField.AMORTIZATION, LoanOption(it, o.value.orEmpty())) } }
    termFrequencyTypeOptions.firstOrNull { it.value == termPeriodFrequencyType?.value }
        ?.let { o -> o.id?.let { put(LoanField.TERM_FREQUENCY_TYPE, LoanOption(it, o.value.orEmpty())) } }
    repaymentFrequencyTypeOptions.firstOrNull { it.value == repaymentFrequencyType?.value }
        ?.let { o -> o.id?.let { put(LoanField.REPAYMENT_FREQUENCY_TYPE, LoanOption(it, o.value.orEmpty())) } }
    interestRateFrequencyTypeOptions.firstOrNull { it.value == interestRateFrequencyType?.value }
        ?.let { o -> o.id?.let { put(LoanField.NOMINAL_FREQUENCY, LoanOption(it, o.value.orEmpty())) } }
    interestTypeOptions.firstOrNull { it.value == interestType?.value }
        ?.let { o -> o.id?.let { put(LoanField.INTEREST_METHOD, LoanOption(it, o.value.orEmpty())) } }
    interestCalculationPeriodTypeOptions.firstOrNull { it.value == interestCalculationPeriodType?.value }
        ?.let { o -> o.id?.let { put(LoanField.INTEREST_CALCULATION_PERIOD, LoanOption(it, o.value.orEmpty())) } }
    strategyOptions().firstOrNull { it.code == transactionProcessingStrategyCode }
        ?.let { put(LoanField.REPAYMENT_STRATEGY, it) }
}

/** The repayment strategies, keyed by CODE — the only thing the payload sends. */
internal fun LoanTemplate.strategyOptions(): List<LoanOption> =
    transactionProcessingStrategyOptions.mapIndexedNotNull { index, o ->
        val code = o.code ?: return@mapIndexedNotNull null
        LoanOption(id = o.id ?: index, label = o.name ?: code, code = code)
    }

/**
 * A selectable loan product, with the terms shown on its card (design SoT: name + a terms line).
 * The terms are display-only; the payload sends the id, and the chosen product's TEMPLATE (loaded on
 * selection) is the authoritative source of every term the wizard then edits.
 */
internal data class LoanProductOption(
    val id: Int,
    val name: String,
    val minPrincipal: Double? = null,
    val maxPrincipal: Double? = null,
    val interestRatePerPeriod: Double? = null,
    val interestFrequency: String? = null,
    val maxRepayments: Int? = null,
    val currencyCode: String? = null,
    val currencySymbol: String? = null,
)

internal fun LoanProductOption.asOption() = LoanOption(id = id, label = name)

/** One dropdown choice; [code] is populated only for the repayment strategy (sent by code, not id). */
@Serializable
internal data class LoanOption(val id: Int, val label: String, val code: String? = null)

/** The dates the application collects. */
internal enum class LoanDate { SUBMITTED_ON, EXPECTED_DISBURSEMENT }

/** The checkboxes. */
internal enum class LoanToggle { EQUAL_AMORTIZATION, INTEREST_PARTIAL_PERIOD }

/** Create a new application, or modify a pending one (opened with a loanId). */
internal enum class Mode { CREATE, MODIFY }

/**
 * Every field that can carry a value or an error. [affectsSchedule] marks the fields the server's
 * schedule reads: changing one invalidates a preview already fetched.
 */
internal enum class LoanField(val affectsSchedule: Boolean = true) {
    PRODUCT,
    FUND(affectsSchedule = false),
    LOAN_OFFICER(affectsSchedule = false),
    LOAN_PURPOSE(affectsSchedule = false),
    LINK_SAVINGS(affectsSchedule = false),

    PRINCIPAL,
    NUMBER_OF_REPAYMENTS,
    NOMINAL_INTEREST,
    REPAID_EVERY,
    TERM_FREQUENCY_TYPE,
    REPAYMENT_FREQUENCY_TYPE,
    REPAYMENT_DAY_OF_WEEK,
    REPAYMENT_NTH_DAY,
    NOMINAL_FREQUENCY,
    INTEREST_METHOD,
    AMORTIZATION,
    INTEREST_CALCULATION_PERIOD,
    REPAYMENT_STRATEGY,
    ;

    companion object {
        /** Must parse and be > 0. */
        val requiredPositive = listOf(PRINCIPAL, NUMBER_OF_REPAYMENTS, REPAID_EVERY)

        /** Must parse and be >= 0 — a 0% product is legitimate. */
        val requiredNonNegative = listOf(NOMINAL_INTEREST)
    }
}

/**
 * The wizard's steps, each owning the fields it validates. [PRODUCT] is the landing (no stepper
 * chips); the stepper proper is DETAILS → TERMS → datatables → SCHEDULE → PREVIEW.
 */
internal enum class LoanStep : WizardStep {
    /** The product-picker LANDING — the first screen; choosing a product builds the rest. */
    PRODUCT {
        override fun missing(state: LoanApplicationState) = buildSet {
            if (state.selections[LoanField.PRODUCT] == null) add(LoanField.PRODUCT)
        }
    },
    DETAILS {
        override fun missing(state: LoanApplicationState) = emptySet<LoanField>()
    },
    TERMS {
        override fun missing(state: LoanApplicationState) = buildSet {
            LoanField.requiredPositive.forEach {
                if (!state.number(it).isPositiveNumber()) add(it)
            }
            LoanField.requiredNonNegative.forEach {
                if (!state.number(it).isNonNegativeNumber()) add(it)
            }
            REQUIRED_TERM_SELECTIONS.forEach {
                if (state.selections[it] == null) add(it)
            }
        }
    },

    /** Server-calculated; nothing to validate, and it cannot be reached with Terms incomplete. */
    SCHEDULE {
        override fun missing(state: LoanApplicationState) = emptySet<LoanField>()
    },
    PREVIEW {
        override fun missing(state: LoanApplicationState) = emptySet<LoanField>()
    },
    ;

    abstract fun missing(state: LoanApplicationState): Set<LoanField>

    companion object {
        /** The steps whose fields a full re-validation at submit must cover (the landing + terms). */
        val formSteps = listOf(PRODUCT, TERMS)

        // Only the frequency is a required SELECTION the officer sees (design SoT: terms frame — the
        // only dropdown marked *). Term frequency, amortization, interest method / calc period and the
        // repayment strategy are not shown; they default from the product template and ship in the
        // payload, so requiring them here would block on a field the form never renders.
        val REQUIRED_TERM_SELECTIONS = listOf(
            LoanField.REPAYMENT_FREQUENCY_TYPE,
        )
    }
}

/** One page of the wizard: a fixed [LoanStep] or the page of one checked datatable. */
internal sealed interface WizardStep

/** The page for the checked datatable [table], e.g. `DATOS_CONTACTO`. */
internal data class DatatableStep(val table: String) : WizardStep

/** A terminal, full-screen result that supersedes the wizard. A server REJECTION is a dialog, not one of these. */
internal sealed interface ApplicationResult {
    /** Created/modified on the server — the full-screen success, awaiting approval. */
    data object Submitted : ApplicationResult

    /** No connection — queued on this phone (offlineWhenUnsent) and sent on reconnect. */
    data object SavedOffline : ApplicationResult

    /** The pending application was deleted on the server. */
    data object Deleted : ApplicationResult

    /** The delete is queued offline and will be sent on reconnect. */
    data object DeleteQueued : ApplicationResult
}

/** Why a schedule preview could not be shown. Distinct from a SUBMIT failure. */
internal sealed interface ScheduleError {
    data object Offline : ScheduleError
    data object Failed : ScheduleError

    /** The server computed and REJECTED these terms; [msg] is its reason. */
    data class Rejected(val msg: String?) : ScheduleError
}

@OptIn(ExperimentalTime::class)
internal data class LoanApplicationState(
    val clientId: Int = -1,
    /** Non-null = modifying this pending application (UPDATE_LOAN); null = creating a new one. */
    val loanId: Int? = null,
    val step: WizardStep = LoanStep.PRODUCT,
    /** The furthest step index reached. Steps between the current step and this are STALE (revisit). */
    val furthestStepIndex: Int = 0,
    val template: LoanTemplate? = null,
    val schedule: RepaymentSchedule? = null,

    val numbers: Map<LoanField, String> = emptyMap(),
    val selections: Map<LoanField, LoanOption> = emptyMap(),
    val dates: Map<LoanDate, Long> = emptyMap(),
    /**
     * The server's business date (epoch millis at system-tz midnight), used as the DEFAULT for the
     * date fields instead of the device clock. The device may run ahead of the server (demo clocks,
     * a frozen Fineract business date), and Fineract rejects a `submittedOnDate` in its future — which
     * is what made the Schedule step fail to load. Null until fetched; falls back to the device clock.
     */
    val businessDateMillis: Long? = null,
    val toggles: Map<LoanToggle, Boolean> = emptyMap(),
    val errors: Set<LoanField> = emptySet(),

    val externalId: String = "",
    val activeDatePicker: LoanDate? = null,

    /** The product-landing search text. */
    val productQuery: String = "",
    /** A product the officer picked that would discard entries — awaiting the Keep/Save/Clear confirm. */
    val pendingSwitch: LoanProductOption? = null,
    /** The delete confirm dialog is open (modify mode only). */
    val confirmDelete: Boolean = false,

    val isLoadingTemplate: Boolean = false,
    val templateError: Boolean = false,
    val isLoadingSchedule: Boolean = false,
    val scheduleError: ScheduleError? = null,
    val isSubmitting: Boolean = false,
    val dialogState: DialogState? = null,
    val datatables: List<DatatableForm> = emptyList(),
    val datatableValues: Map<String, Map<String, String>> = emptyMap(),
    val datatableErrors: Map<String, Map<String, DatatableFieldError>> = emptyMap(),
    val result: ApplicationResult? = null,
    /** The loan the result screen's "View application" opens — set on a successful create/modify. */
    val resultLoanId: Int? = null,
) {
    val mode: Mode get() = if (loanId == null) Mode.CREATE else Mode.MODIFY

    /** True once the officer has chosen a product — the stepper is shown rather than the landing. */
    val productChosen: Boolean get() = selections[LoanField.PRODUCT] != null

    /**
     * The stepper's pages: Details, Terms, one page per datatable with fields to fill, Schedule, then
     * Preview. The product is chosen on the LANDING ([LoanStep.PRODUCT]), so the stepper proper starts
     * at Details. The product's required datatables come BEFORE Schedule (design SoT).
     */
    val steps: List<WizardStep>
        get() = buildList {
            add(LoanStep.PRODUCT)
            add(LoanStep.DETAILS)
            add(LoanStep.TERMS)
            datatables.filter { it.fields.isNotEmpty() }.forEach { add(DatatableStep(it.name)) }
            add(LoanStep.SCHEDULE)
            add(LoanStep.PREVIEW)
        }

    /**
     * The stepper chips shown in the top header — the WHOLE journey including Product (design SoT: the
     * first chip is "Product", shown done once chosen). The landing itself renders no chip row.
     */
    val stepperChips: List<WizardStep> get() = steps

    /** Any product-specific input entered — what a product switch would discard. */
    val hasProductSpecificInput: Boolean
        get() = numbers.isNotEmpty() ||
            selections.keys.any { it != LoanField.PRODUCT } ||
            datatableValues.values.any { it.values.any { v -> v.isNotBlank() } }

    /** The form of datatable [table], or null when the product does not require it. */
    fun form(table: String): DatatableForm? = datatables.firstOrNull { it.name == table }

    /** The raw input entered for datatable [table], by field name. */
    fun datatableValues(table: String): Map<String, String> = datatableValues[table].orEmpty()

    fun number(field: LoanField): String = numbers[field].orEmpty()

    fun selectionId(field: LoanField): Int? = selections[field]?.id

    fun selectionCode(field: LoanField): String? = selections[field]?.code

    fun toggle(toggle: LoanToggle): Boolean = toggles[toggle] == true

    /**
     * An officer-picked date wins; otherwise the SERVER business date (the device may run ahead of the
     * server, and Fineract rejects a future submittedOnDate); the device clock is the last fallback,
     * used only until the business date has loaded.
     */
    fun date(field: LoanDate): Long =
        dates[field] ?: businessDateMillis ?: Clock.System.now().toEpochMilliseconds()

    fun double(field: LoanField): Double? = number(field).trim().toDoubleOrNull()

    fun int(field: LoanField): Int? = number(field).trim().toIntOrNull()

    val canAdvance: Boolean get() = !isLoadingTemplate && !isSubmitting

    /** A product is chosen and nothing is in flight — "Save & exit" is offered. */
    val canSaveDraft: Boolean get() = productChosen && !isSubmitting

    sealed interface DialogState {
        data class Failed(val msg: String, val offline: Boolean = false, val draftSaved: Boolean = false) : DialogState
    }
}

internal sealed interface LoanApplicationEvent {
    data object NavigateBack : LoanApplicationEvent
}

internal sealed interface LoanApplicationAction {
    data object ResumeDraft : LoanApplicationAction
    data object DiscardDraft : LoanApplicationAction
    data object SaveDraft : LoanApplicationAction

    /** "Save & exit" at any step — keep the half-filled form as a resume-only draft and leave. */
    data object SaveAndExit : LoanApplicationAction
    data object NavigateBack : LoanApplicationAction
    data object OnRetryProducts : LoanApplicationAction
    data object OnRetryTemplate : LoanApplicationAction
    data object OnRetrySchedule : LoanApplicationAction

    /** Tap a DONE/STALE chip in the stepper to jump to that step (by its index in [steps]). */
    data class OnStepSelected(val index: Int) : LoanApplicationAction
    data object OnNext : LoanApplicationAction
    data object OnBack : LoanApplicationAction
    data object OnSubmit : LoanApplicationAction
    data object CloseDialog : LoanApplicationAction
    data object CloseDatePicker : LoanApplicationAction

    // Product switch confirm (raised when re-picking a product on the landing would discard entries).
    data object OnSwitchKeep : LoanApplicationAction
    data object OnSwitchSaveDraft : LoanApplicationAction
    data object OnSwitchClear : LoanApplicationAction

    // Delete (confirm).
    data object OnDeleteClicked : LoanApplicationAction
    data object OnDeleteDismissed : LoanApplicationAction
    data object OnDeleteConfirmed : LoanApplicationAction

    data class OnProductSelected(val product: LoanProductOption) : LoanApplicationAction
    data class OnProductQueryChanged(val query: String) : LoanApplicationAction
    data class OnOptionSelected(val field: LoanField, val option: LoanOption) : LoanApplicationAction
    data class OnNumberChanged(val field: LoanField, val value: String) : LoanApplicationAction
    data class OnExternalIdChanged(val value: String) : LoanApplicationAction
    data class OnToggled(val toggle: LoanToggle, val selected: Boolean) : LoanApplicationAction
    data class OnDateChanged(val field: LoanDate, val millis: Long) : LoanApplicationAction
    data class OpenDatePicker(val field: LoanDate) : LoanApplicationAction

    /** The officer changed [column] of datatable [table] to the raw [value]. */
    data class OnDatatableValueChanged(val table: String, val column: String, val value: String) :
        LoanApplicationAction
}

/** What a loan draft keeps: the officer's input across all steps — not the server's template. */
@Serializable
internal data class LoanFormSnapshot(
    val numbers: Map<LoanField, String> = emptyMap(),
    val selections: Map<LoanField, LoanOption> = emptyMap(),
    val dates: Map<LoanDate, Long> = emptyMap(),
    val toggles: Map<LoanToggle, Boolean> = emptyMap(),
    val externalId: String = "",
    val datatableValues: Map<String, Map<String, String>> = emptyMap(),
) {
    companion object {
        fun of(state: LoanApplicationState) = LoanFormSnapshot(
            state.numbers,
            state.selections,
            state.dates,
            state.toggles,
            state.externalId,
            state.datatableValues,
        )
    }
}

/** These values, keeping only the datatables and fields that [forms] still contain. */
private fun Map<String, Map<String, String>>.keptFor(forms: List<DatatableForm>): Map<String, Map<String, String>> =
    forms.associate { form ->
        val names = form.fields.map { it.name }.toSet()
        form.name to this[form.name].orEmpty().filterKeys { it in names }
    }.filterValues { it.isNotEmpty() }
