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

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.submit.DraftSubmitHandler
import kpt.core.base.store.submit.SubmitOutbox
import kpt.core.base.store.submit.SubmitState
import kpt.core.base.store.submit.draftSubmitHandler
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.access.AccessControl
import kpt.core.data.collectionsheet.COLLECTION_RUN_FORM_KEY
import kpt.core.data.collectionsheet.CollectionRunException
import kpt.core.data.collectionsheet.CollectionSheetCommandRepository
import kpt.core.data.collectionsheet.CollectionSheetRepository
import kpt.core.data.dashboard.DashboardRepository
import kpt.core.model.access.AppFeature
import kpt.core.model.access.UserAction
import kpt.core.model.collectionsheet.CollectionRunDraft
import kpt.core.model.collectionsheet.CollectionRunResult
import kpt.core.model.collectionsheet.CollectionSheetResponse
import kpt.core.model.collectionsheet.IndividualCollectionSheet
import kpt.core.model.collectionsheet.RUN_DATE_FORMAT
import kpt.core.model.collectionsheet.RunAttendance
import kpt.core.model.collectionsheet.RunKind
import kpt.core.model.collectionsheet.RunRepayment
import kpt.core.model.objects.collectionsheets.CollectionSheetRequestPayload
import kpt.core.model.utils.DateConstants
import kpt.feature.collectionsheet.ui.today.CollectScope
import kpt.feature.collectionsheet.ui.today.PersonDue
import kpt.feature.collectionsheet.ui.today.amountSteps
import kpt.feature.collectionsheet.ui.today.lateDays
import kpt.feature.collectionsheet.ui.today.toLoanDue
import kpt.feature.collectionsheet.ui.today.toNameCase
import kpt.feature.collectionsheet.ui.today.withoutData
import kotlin.random.Random

/**
 * One collection run (FR-COL-02..07): a centre meeting or the individual clients due on a day. Every person starts
 * blank and is marked Paid in full, Part or Not paid; Review totals per currency; Save SENDS AT ONCE and only when the
 * network fails keeps the run on this phone (the collection outbox, sent later by its syncer). A server rejection is
 * shown and nothing is kept — sending it unchanged would be refused again.
 */
class CollectionRunViewModel(
    args: RunArgs,
    private val sheets: CollectionSheetRepository,
    private val commands: CollectionSheetCommandRepository,
    private val outbox: SubmitOutbox<CollectionRunDraft>,
    accessControl: AccessControl,
    private val dashboard: DashboardRepository,
) : BaseViewModel<CollectionRunState, Nothing, CollectionRunAction>(
    CollectionRunState(request = args.request, focusClientId = args.focusClientId),
) {
    /** Minted once per run, kept across retries and the outbox copy. */
    private val idempotencyKey = Random.nextLong().toULong().toString(RADIX)

    private var handler: DraftSubmitHandler<CollectionRunDraft, CollectionRunResult>? = null

    init {
        val access = accessControl.access.value
        updateState {
            copy(
                canSave = when (request.kind) {
                    RunKind.INDIVIDUAL -> access.isAllowed(AppFeature.COLLECTIONSHEET, UserAction.SAVE)
                    RunKind.CENTRE -> access.isAllowed(AppFeature.CENTER, UserAction.SAVECOLLECTIONSHEET)
                    RunKind.GROUP -> access.isAllowed(AppFeature.GROUP, UserAction.SAVECOLLECTIONSHEET)
                },
                canAttend = request.kind != RunKind.INDIVIDUAL &&
                    access.isAllowed(AppFeature.MEETING, UserAction.SAVEORUPDATEATTENDANCE),
            )
        }
        load()
        // Days late per loan, from each active loan's oldest unpaid installment — only for users who may read loans.
        if (access.canView(AppFeature.LOAN)) {
            // stream-seed: reference data (days-late + amount-steps per loan) enriching the editable run's
            // display — not the screen's primary read, which the run form owns as editable state.
            dashboard.loansStream(DashboardRepository.STATUS_ACTIVE, viewModelScope).state
                .onEach { s ->
                    val loans = (s as? ScreenState.Content)?.data ?: return@onEach
                    updateState { copy(lateByLoan = loans.lateDays(request.date), stepByLoan = loans.amountSteps()) }
                }
                .launchIn(viewModelScope)
        }
    }

    private fun load() {
        val r = state.request
        when (r.kind) {
            RunKind.INDIVIDUAL -> sheets.individualCollectionSheetStream(
                CollectScope(r.officeId, r.staffId, r.date).request(),
                viewModelScope,
            )
                // stream-seed: the sheet loads once to seed the editable run; the officer then edits
                // attendance + repayments on this working copy, so it lives in the form's state, not the stream.
                .state.onEach { s ->
                    updateState {
                        copy(
                            sheet = when (s) {
                                is ScreenState.Content -> ScreenState.Content(s.data.toRunSheet(), s.fetchedAt)
                                ScreenState.Empty -> ScreenState.Content(IndividualCollectionSheet().toRunSheet())
                                else -> s.withoutData()
                            },
                        )
                    }
                }.launchIn(viewModelScope)
            RunKind.CENTRE, RunKind.GROUP -> viewModelScope.launch {
                val request = CollectionSheetRequestPayload(
                    calendarId = r.calendarId,
                    dateFormat = RUN_DATE_FORMAT,
                    locale = DateConstants.LOCALE,
                    transactionDate = r.draft(emptyList(), emptyList(), "").transactionDate,
                )
                val id = requireNotNull(r.id)
                val sheet = runCatching {
                    if (r.kind == RunKind.CENTRE) {
                        sheets.productiveSheet(id, request)
                    } else {
                        sheets.groupCollectionSheet(id, request)
                    }
                }
                updateState {
                    copy(
                        sheet = sheet.fold(
                            onSuccess = { ScreenState.Content((it ?: CollectionSheetResponse()).toRunSheet()) },
                            onFailure = { ScreenState.Error(it) },
                        ),
                    )
                }
            }
        }
    }

    override fun handleAction(action: CollectionRunAction) {
        when (action) {
            is CollectionRunAction.Mark -> mark(action.clientId, action.mark)
            is CollectionRunAction.Attend -> updateState {
                copy(attendance = attendance + (action.clientId to action.present))
            }
            is CollectionRunAction.OpenPart -> openPart(action.clientId)
            is CollectionRunAction.EditPart -> updateState { copy(part = part?.let(action.change)) }
            CollectionRunAction.SavePart -> savePart()
            CollectionRunAction.ClosePart -> updateState { copy(part = null) }
            is CollectionRunAction.Filter -> updateState { copy(filter = action.filter) }
            CollectionRunAction.AskMarkAll -> updateState { copy(confirmMarkAll = true) }
            CollectionRunAction.MarkAll -> markAll()
            CollectionRunAction.DismissMarkAll -> updateState { copy(confirmMarkAll = false) }
            CollectionRunAction.Review -> updateState { copy(stage = RunStage.REVIEW, rejection = null) }
            CollectionRunAction.BackToRun -> updateState { copy(stage = RunStage.RUN) }
            CollectionRunAction.Save -> save()
        }
    }

    /** A payment recorded at a meeting also marks the person present; attendance can still be changed. */
    private fun mark(clientId: Int, mark: Mark) = updateState {
        val present = if (mark != Mark.NotPaid && canAttend) attendance + (clientId to true) else attendance
        copy(marks = marks + (clientId to mark), attendance = present)
    }

    private fun markAll() = updateState {
        val ids = unmarked.map { it.clientId }
        copy(
            marks = marks + ids.associateWith { Mark.Paid },
            attendance = if (canAttend) attendance + ids.associateWith { true } else attendance,
            confirmMarkAll = false,
        )
    }

    private fun openPart(clientId: Int) {
        val person = state.people.firstOrNull { it.clientId == clientId } ?: return
        val existing = state.marks[clientId] as? Mark.Part
        updateState {
            copy(
                part = PartEditor(
                    clientId = clientId,
                    amounts = person.loans.associate { l ->
                        l.loanId to (existing?.amounts?.get(l.loanId)?.let(::plain) ?: "")
                    },
                    paymentTypeId = existing?.paymentTypeId,
                    receiptNumber = existing?.receiptNumber.orEmpty(),
                    details = existing?.details ?: PaymentDetails(),
                ),
            )
        }
    }

    private fun savePart() {
        val editor = state.part
        val person = editor?.let { e -> state.people.firstOrNull { it.clientId == e.clientId } }
        if (editor != null && person != null) savePart(editor, person)
    }

    private fun savePart(editor: PartEditor, person: PersonDue) {
        // An amount that does not parse is an error, never a zero repayment (FR-COL-03).
        val parsed = person.loans.associate { l -> l.loanId to editor.amounts[l.loanId].orEmpty().trim() }
        val errors = person.loans.filter { l ->
            val text = parsed[l.loanId].orEmpty()
            val value = text.replace(",", "").toDoubleOrNull()
            text.isNotEmpty() && (value == null || value < 0.0 || value > l.due + CENT)
        }.map { it.loanId }.toSet()
        val amounts = parsed.mapNotNull { (id, text) -> text.replace(",", "").toDoubleOrNull()?.let { id to it } }
            .filter { it.second > 0.0 }.toMap()
        // The server rounds a repayment DOWN to its currency's step without a word (MX$3 on a step-10 loan posted
        // MX$0, device 2026-12-10), so an amount off the step is refused here rather than recorded short.
        val offStep = amounts.mapNotNull { (id, value) ->
            state.stepByLoan[id]?.takeIf { step -> id !in errors && !value.isWholeStepsOf(step) }?.let { id to it }
        }.toMap()
        if (errors.isNotEmpty() || offStep.isNotEmpty() || amounts.isEmpty()) {
            updateState {
                copy(
                    part = editor.copy(
                        errors = errors + offStep.keys,
                        offStep = offStep,
                        nothingEntered = errors.isEmpty() && offStep.isEmpty(),
                    ),
                )
            }
        } else {
            val receipt = editor.receiptNumber.trim().ifEmpty { null }
            mark(editor.clientId, Mark.Part(amounts, editor.paymentTypeId, receipt, editor.details))
            updateState { copy(part = null) }
        }
    }

    private fun save() {
        if (!state.canSave || state.saving) return
        val draft = state.toDraft(idempotencyKey)
        val h = handler ?: viewModelScope.draftSubmitHandler<CollectionRunDraft, CollectionRunResult>(
            outbox = outbox,
            formKey = COLLECTION_RUN_FORM_KEY,
            autoSaveDraft = true,
            uniqueKey = draft.uniqueKey,
        ).also { created ->
            handler = created
            // stream-seed: this is the DraftSubmitHandler's submit-progress state (the write side), not a
            // read ScreenDataStream — collected to drive `saving`/outcome, the standard SubmitHandler wiring.
            created.state.onEach { s -> onSubmitState(s) }.launchIn(viewModelScope)
        }
        h.submit(draft) { commands.submitRun(it) }
    }

    private fun onSubmitState(s: SubmitState<CollectionRunResult>) {
        when (s) {
            SubmitState.Idle -> Unit
            is SubmitState.Submitting -> updateState { copy(saving = true) }
            is SubmitState.Submitted -> updateState {
                copy(
                    saving = false,
                    stage = RunStage.DONE,
                    outcome = RunOutcome.Sent(s.result, idempotencyKey.uppercase()),
                )
            }
            is SubmitState.Failed -> updateState {
                if (s.draftSaved) {
                    // The network failed: the run is in the outbox and sends when back online.
                    copy(saving = false, stage = RunStage.DONE, outcome = RunOutcome.SavedOnPhone)
                } else {
                    val reason = (s.error as? CollectionRunException.Rejected)?.cause?.message ?: s.error.message
                    copy(saving = false, rejection = reason.orEmpty())
                }
            }
        }
    }

    private companion object {
        const val RADIX = 36
        const val CENT = 0.005
    }
}

private fun plain(value: Double): String =
    if (value == kotlin.math.floor(value)) value.toLong().toString() else value.toString()

/** The run's people from an individual sheet: each client once, with their loans owing. */
internal fun IndividualCollectionSheet.toRunSheet(): RunSheet {
    val types = paymentTypeOptions.orEmpty().map { PaymentType(it.id, it.name.orEmpty()) }
    val cash = types.firstOrNull { it.name.isCashName() }?.id
    return RunSheet(people = clients.orEmpty().toPeople(), paymentTypes = types.cashFirst(cash), cashTypeId = cash)
}

/** The individual sheet's payment types carry no cash flag, so cash is known by its name. */
private fun String.isCashName(): Boolean = CASH_NAMES.any { contains(it, ignoreCase = true) }

private val CASH_NAMES = listOf("cash", "efectivo", "espèces", "dinheiro", "nakit", "tunai", "नकद")

private fun List<PaymentType>.cashFirst(cash: Int?): List<PaymentType> = sortedBy { if (it.id == cash) 0 else 1 }

/** The run's people from a centre or group sheet, with the meeting's attendance types. */
internal fun CollectionSheetResponse.toRunSheet(): RunSheet {
    val present = attendanceTypeOptions.firstOrNull { it.value.orEmpty().contains("Present", ignoreCase = true) }?.id
    val absent = attendanceTypeOptions.firstOrNull { it.value.orEmpty().contains("Absent", ignoreCase = true) }?.id
    val types = paymentTypeOptions.map { PaymentType(it.id, it.name) }
    val cash = paymentTypeOptions.firstOrNull { it.isCashPayment == true }?.id
        ?: types.firstOrNull { it.name.isCashName() }?.id
    return RunSheet(
        people = groups.flatMap { it.clients }.toPeople(),
        paymentTypes = types.cashFirst(cash),
        cashTypeId = cash,
        presentTypeId = present ?: PRESENT,
        absentTypeId = absent ?: ABSENT,
        meeting = true,
    )
}

private fun List<kpt.core.model.collectionsheet.ClientCollectionSheet>.toPeople() = mapNotNull { c ->
    val loans = c.loans.orEmpty().filter { it.amountDue > 0.0 }.map { it.toLoanDue() }
    if (loans.isEmpty()) null else PersonDue(c.clientId, c.clientName.orEmpty().toNameCase(), loans)
}

private const val PRESENT = 1
private const val ABSENT = 2

/** The run as saved: only people marked Paid or Part post a repayment; attendance for meetings. */
internal fun CollectionRunState.toDraft(idempotencyKey: String): CollectionRunDraft {
    val cash = (sheet as? ScreenState.Content)?.data?.cashTypeId
    val repayments = people.flatMap { p ->
        when (val m = marks[p.clientId]) {
            // Paid in full is cash — what the Mark all paid confirmation says.
            Mark.Paid -> p.loans.map {
                RunRepayment(it.loanId, p.clientId, it.due, it.due, it.code, cash, clientName = p.name)
            }
            is Mark.Part -> p.loans.mapNotNull { l ->
                m.amounts[l.loanId]?.let { amount ->
                    val type = m.paymentTypeId ?: cash
                    val d = m.details
                    RunRepayment(
                        loanId = l.loanId,
                        clientId = p.clientId,
                        amount = amount,
                        due = l.due,
                        currencyCode = l.code,
                        paymentTypeId = type,
                        receiptNumber = m.receiptNumber,
                        accountNumber = d.orNull(d.accountNumber),
                        checkNumber = d.orNull(d.checkNumber),
                        routingCode = d.orNull(d.routingCode),
                        bankNumber = d.orNull(d.bankNumber),
                        clientName = p.name,
                    )
                }
            }
            Mark.NotPaid, null -> emptyList()
        }
    }
    val sheet = (sheet as? ScreenState.Content)?.data
    val attending = if (canAttend && sheet != null) {
        attendance.map { (id, present) ->
            RunAttendance(id, if (present) sheet.presentTypeId else sheet.absentTypeId)
        }
    } else {
        emptyList()
    }
    // Not paid is a visit too: recorded for the day's list, never posted.
    val notPaid = people.filter { marks[it.clientId] == Mark.NotPaid }.flatMap { p ->
        p.loans.map { RunRepayment(it.loanId, p.clientId, 0.0, it.due, it.code, clientName = p.name) }
    }
    return request.draft(repayments, attending, idempotencyKey, notPaid)
}

/**
 * What opens a run: the request and the person to scroll to.
 *
 * @property request which run
 * @property focusClientId scroll to this person on open
 */
data class RunArgs(val request: RunRequest, val focusClientId: Int? = null)

/** Whether this amount is a whole number of [step]s (to the cent). */
internal fun Double.isWholeStepsOf(step: Int): Boolean {
    val rest = this % step
    return rest < STEP_CENT || step - rest < STEP_CENT
}

private const val STEP_CENT = 0.005
