/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kpt.core.data.testing.ExperimentalDataTestingApi::class)

package kpt.feature.loan.newloan

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonPrimitive
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.submit.SubmitOutboxStatus
import kpt.core.data.testing.FakeFormDraftRepository
import kpt.core.data.testing.FakeLoanCommandRepository
import kpt.core.data.testing.FakeLoanRepository
import kpt.core.model.datatable.ColumnHeader
import kpt.core.model.datatable.ColumnValue
import kpt.core.model.datatable.DataTable
import kpt.core.model.datatable.DatatableFieldError
import kpt.core.model.loan.LoanTemplate
import kpt.core.model.objects.organisations.LoanProducts
import kpt.core.model.objects.template.loan.AmortizationType
import kpt.core.model.objects.template.loan.AmortizationTypeOptions
import kpt.core.model.objects.template.loan.InterestCalculationPeriodType
import kpt.core.model.objects.template.loan.InterestType
import kpt.core.model.objects.template.loan.InterestTypeOptions
import kpt.core.model.objects.template.loan.RepaymentFrequencyType
import kpt.core.model.objects.template.loan.RepaymentFrequencyTypeOptions
import kpt.core.model.objects.template.loan.TermFrequencyTypeOptions
import kpt.core.model.objects.template.loan.TermPeriodFrequencyType
import kpt.core.model.objects.template.loan.TransactionProcessingStrategyOptions
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The datatable steps of the new loan application: their order, validation, payload and drafts. */
class NewLoanApplicationDatatableTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        template: () -> LoanTemplate? = { template(CHECKED_TABLES) },
        commands: FakeLoanCommandRepository = FakeLoanCommandRepository(),
        drafts: FakeFormDraftRepository = FakeFormDraftRepository(),
    ) = NewLoanApplicationViewModel(
        repository = FakeLoanRepository(
            loanProducts = MutableStateFlow(ScreenState.Content(PRODUCTS)),
            individualLoanTemplate = { template() },
        ),
        commands = commands,
        savedStateHandle = SavedStateHandle(mapOf("clientId" to 77)),
        drafts = drafts,
    )

    @Test
    fun `checked datatables with fields become steps between the terms and the schedule`() = runTest(dispatcher) {
        val vm = viewModel()
        chooseProduct(vm)

        // Design SoT: the product's datatables come BEFORE Schedule — all product input, then schedule.
        assertEquals(
            listOf(
                LoanStep.DETAILS,
                LoanStep.TERMS,
                DatatableStep(DIRECCION),
                DatatableStep(CONTACTO),
                LoanStep.SCHEDULE,
                LoanStep.PREVIEW,
            ),
            vm.stateFlow.value.steps,
        )
    }

    @Test
    fun `a product without checks keeps the four fixed steps`() = runTest(dispatcher) {
        val vm = viewModel(template = { template(emptyList()) })
        chooseProduct(vm)

        assertEquals(LoanStep.entries, vm.stateFlow.value.steps)
    }

    @Test
    fun `next on a datatable step names its refused fields and stays`() = runTest(dispatcher) {
        val vm = viewModel()
        chooseProduct(vm)
        next(vm, times = 3)
        assertEquals(DatatableStep(DIRECCION), vm.stateFlow.value.step)

        next(vm)

        assertEquals(DatatableStep(DIRECCION), vm.stateFlow.value.step)
        assertEquals(
            mapOf("REGION" to DatatableFieldError.REQUIRED, "CODIGO_POSTAL" to DatatableFieldError.REQUIRED),
            vm.stateFlow.value.datatableErrors[DIRECCION],
        )
    }

    @Test
    fun `editing a field clears only that field's error`() = runTest(dispatcher) {
        val vm = viewModel()
        chooseProduct(vm)
        next(vm, times = 4)

        edit(vm, DIRECCION, "REGION", "Centro")

        assertEquals(
            mapOf("CODIGO_POSTAL" to DatatableFieldError.REQUIRED),
            vm.stateFlow.value.datatableErrors[DIRECCION],
        )
    }

    @Test
    fun `a filled datatable step moves on and back walks to it`() = runTest(dispatcher) {
        val vm = viewModel()
        chooseProduct(vm)
        next(vm, times = 3)
        fillDireccion(vm)

        next(vm)
        assertEquals(DatatableStep(CONTACTO), vm.stateFlow.value.step)

        vm.trySendAction(NewLoanApplicationAction.OnBack)
        advanceUntilIdle()
        assertEquals(DatatableStep(DIRECCION), vm.stateFlow.value.step)
        assertEquals("Centro", vm.stateFlow.value.datatableValues(DIRECCION)["REGION"])
    }

    @Test
    fun `submit sends an entry for every checked datatable, including one with no fields`() = runTest(dispatcher) {
        val commands = FakeLoanCommandRepository()
        val vm = viewModel(commands = commands)
        chooseProduct(vm)
        next(vm, times = 3)
        fillDireccion(vm)
        next(vm, times = 3) // datatables now precede Schedule, so Preview is one step further
        assertEquals(LoanStep.PREVIEW, vm.stateFlow.value.step)

        vm.trySendAction(NewLoanApplicationAction.OnSubmit)
        advanceUntilIdle()

        val entries = commands.loanApplications.single().datatables
        assertEquals(listOf(DIRECCION, CONTACTO, ONLY_KEYS), entries.map { it.registeredTableName })
        assertEquals(
            mapOf(
                "locale" to JsonPrimitive("en"),
                "dateFormat" to JsonPrimitive("dd MMMM yyyy"),
                "REGION" to JsonPrimitive("Centro"),
                "CODIGO_POSTAL" to JsonPrimitive(58_000L),
                "STATE_cd_ESTADO" to JsonPrimitive(373),
            ),
            entries.first().data,
        )
        assertEquals(setOf("locale", "dateFormat"), entries[1].data.keys)
    }

    @Test
    fun `submit lands on the first datatable step with a refused field`() = runTest(dispatcher) {
        val commands = FakeLoanCommandRepository()
        val vm = viewModel(commands = commands)
        chooseProduct(vm)
        next(vm, times = 3)
        fillDireccion(vm)
        next(vm, times = 3) // datatables now precede Schedule, so Preview is one step further

        edit(vm, DIRECCION, "REGION", " ")
        vm.trySendAction(NewLoanApplicationAction.OnSubmit)
        advanceUntilIdle()

        assertTrue(commands.loanApplications.isEmpty())
        assertEquals(DatatableStep(DIRECCION), vm.stateFlow.value.step)
        assertEquals(mapOf("REGION" to DatatableFieldError.REQUIRED), vm.stateFlow.value.datatableErrors[DIRECCION])
    }

    @Test
    fun `choosing another product clears the datatable input`() = runTest(dispatcher) {
        val vm = viewModel()
        chooseProduct(vm)
        edit(vm, CONTACTO, "TELEFONO_CELULAR", "4431234567")

        chooseProduct(vm, id = 22)

        assertEquals(emptyMap(), vm.stateFlow.value.datatableValues)
        assertEquals(listOf(DIRECCION, CONTACTO, ONLY_KEYS), vm.stateFlow.value.datatables.map { it.name })
    }

    @Test
    fun `a kept draft restores the datatable input on resume`() = runTest(dispatcher) {
        val drafts = FakeFormDraftRepository()
        val offline = viewModel(
            commands = FakeLoanCommandRepository(createLoanResult = { MutationResult.Blocked(BlockReason.OFFLINE) }),
            drafts = drafts,
        )
        chooseProduct(offline)
        next(offline, times = 3)
        fillDireccion(offline)
        next(offline, times = 3) // datatables now precede Schedule, so Preview is one step further
        offline.trySendAction(NewLoanApplicationAction.OnSubmit)
        advanceUntilIdle()

        val reopened = viewModel(drafts = drafts)
        advanceUntilIdle()
        reopened.trySendAction(NewLoanApplicationAction.ResumeDraft)
        advanceUntilIdle()

        assertEquals(DIRECCION_INPUT, reopened.stateFlow.value.datatableValues(DIRECCION))
    }

    @Test
    fun `a resumed draft survives a failed template load and its retry`() = runTest(dispatcher) {
        val drafts = FakeFormDraftRepository()
        val offline = viewModel(
            commands = FakeLoanCommandRepository(createLoanResult = { MutationResult.Blocked(BlockReason.OFFLINE) }),
            drafts = drafts,
        )
        chooseProduct(offline)
        offline.trySendAction(NewLoanApplicationAction.OnNumberChanged(LoanField.PRINCIPAL, "12345"))
        next(offline, times = 3)
        fillDireccion(offline)
        next(offline, times = 3) // datatables now precede Schedule, so Preview is one step further
        offline.trySendAction(NewLoanApplicationAction.OnSubmit)
        advanceUntilIdle()

        var fail = true
        val reopened = viewModel(template = { if (fail) null else template(CHECKED_TABLES) }, drafts = drafts)
        advanceUntilIdle()
        reopened.trySendAction(NewLoanApplicationAction.ResumeDraft)
        advanceUntilIdle()
        assertTrue(reopened.stateFlow.value.templateError)

        fail = false
        reopened.trySendAction(NewLoanApplicationAction.OnRetryTemplate)
        advanceUntilIdle()

        assertEquals("12345", reopened.stateFlow.value.number(LoanField.PRINCIPAL))
        assertEquals(DIRECCION_INPUT, reopened.stateFlow.value.datatableValues(DIRECCION))
    }

    @Test
    fun `restored input for a column the product no longer has is dropped`() = runTest(dispatcher) {
        val drafts = FakeFormDraftRepository()
        val offline = viewModel(
            commands = FakeLoanCommandRepository(createLoanResult = { MutationResult.Blocked(BlockReason.OFFLINE) }),
            drafts = drafts,
        )
        chooseProduct(offline)
        next(offline, times = 3)
        fillDireccion(offline)
        next(offline, times = 3) // datatables now precede Schedule, so Preview is one step further
        offline.trySendAction(NewLoanApplicationAction.OnSubmit)
        advanceUntilIdle()

        val withoutState = CHECKED_TABLES.map { table ->
            table.copy(columnHeaderData = table.columnHeaderData.filter { it.dataTableColumnName != "STATE_cd_ESTADO" })
        }
        val reopened = viewModel(template = { template(withoutState) }, drafts = drafts)
        advanceUntilIdle()
        reopened.trySendAction(NewLoanApplicationAction.ResumeDraft)
        advanceUntilIdle()

        assertEquals(DIRECCION_INPUT - "STATE_cd_ESTADO", reopened.stateFlow.value.datatableValues(DIRECCION))
    }

    @Test
    fun `save and exit keeps a resume-only draft without submitting, and resume restores it`() = runTest(dispatcher) {
        val drafts = FakeFormDraftRepository()
        val commands = FakeLoanCommandRepository()
        val vm = viewModel(commands = commands, drafts = drafts)
        chooseProduct(vm)
        next(vm, times = 3)
        edit(vm, DIRECCION, "REGION", "Centro") // a half-filled form — not submittable

        vm.trySendAction(NewLoanApplicationAction.SaveAndExit)
        advanceUntilIdle()

        val saved = drafts.saved.value.single()
        assertEquals(SubmitOutboxStatus.DRAFT, saved.status, "a mid-wizard save is resume-only, never queued")
        assertTrue(commands.loanApplications.isEmpty(), "save & exit must not submit the form")

        val reopened = viewModel(drafts = drafts)
        advanceUntilIdle()
        reopened.trySendAction(NewLoanApplicationAction.ResumeDraft)
        advanceUntilIdle()
        assertEquals("Centro", reopened.stateFlow.value.datatableValues(DIRECCION)["REGION"])
    }

    private fun TestScope.chooseProduct(vm: NewLoanApplicationViewModel, id: Int = 11) {
        vm.trySendAction(NewLoanApplicationAction.OnProductSelected(LoanProductOption(id, "Individual Grameen")))
        advanceUntilIdle()
    }

    private fun TestScope.next(vm: NewLoanApplicationViewModel, times: Int = 1) {
        repeat(times) {
            vm.trySendAction(NewLoanApplicationAction.OnNext)
            advanceUntilIdle()
        }
    }

    private fun TestScope.edit(vm: NewLoanApplicationViewModel, table: String, column: String, value: String) {
        vm.trySendAction(NewLoanApplicationAction.OnDatatableValueChanged(table, column, value))
        advanceUntilIdle()
    }

    private fun TestScope.fillDireccion(vm: NewLoanApplicationViewModel) {
        DIRECCION_INPUT.forEach { (column, value) -> edit(vm, DIRECCION, column, value) }
    }

    private companion object {
        const val DIRECCION = "DATOS_DIRECCION"
        const val CONTACTO = "DATOS_CONTACTO"
        const val ONLY_KEYS = "SOLO_LLAVES"

        val PRODUCTS = listOf(LoanProducts(id = 11, name = "Individual Grameen"), LoanProducts(id = 22, name = "Other"))

        val DIRECCION_INPUT = mapOf("REGION" to "Centro", "CODIGO_POSTAL" to "58000", "STATE_cd_ESTADO" to "373")

        val ID = ColumnHeader(
            dataTableColumnName = "id",
            columnDisplayType = "INTEGER",
            columnNullable = false,
            columnPrimaryKey = true,
        )
        val LOAN_ID = ColumnHeader(
            dataTableColumnName = "loan_id",
            columnDisplayType = "INTEGER",
            columnNullable = false,
            columnPrimaryKey = false,
        )

        /** Three checked tables: two required fields and a code, one optional field, and keys only. */
        val CHECKED_TABLES = listOf(
            DataTable(
                registeredTableName = DIRECCION,
                columnHeaderData = listOf(
                    ID,
                    LOAN_ID,
                    ColumnHeader(
                        dataTableColumnName = "REGION",
                        columnDisplayType = "STRING",
                        columnLength = 128,
                        columnNullable = false,
                    ),
                    ColumnHeader(
                        dataTableColumnName = "CODIGO_POSTAL",
                        columnDisplayType = "INTEGER",
                        columnNullable = false,
                    ),
                    ColumnHeader(
                        dataTableColumnName = "STATE_cd_ESTADO",
                        columnDisplayType = "CODELOOKUP",
                        columnNullable = true,
                        columnValues = listOf(
                            ColumnValue(id = 373, value = "MICHOACAN"),
                            ColumnValue(id = 374, value = "JALISCO"),
                        ),
                    ),
                ),
            ),
            DataTable(
                registeredTableName = CONTACTO,
                columnHeaderData = listOf(
                    ID,
                    LOAN_ID,
                    ColumnHeader(
                        dataTableColumnName = "TELEFONO_CELULAR",
                        columnDisplayType = "STRING",
                        columnLength = 10,
                        columnNullable = true,
                    ),
                ),
            ),
            DataTable(registeredTableName = ONLY_KEYS, columnHeaderData = listOf(ID, LOAN_ID)),
        )

        /** A template whose terms all prefill, carrying [datatables]. */
        fun template(datatables: List<DataTable>) = LoanTemplate(
            clientId = 77,
            principal = 36_000.0,
            numberOfRepayments = 12,
            repaymentEvery = 1,
            interestRatePerPeriod = 2.5,
            termPeriodFrequencyType = TermPeriodFrequencyType(id = 2, value = "Months"),
            repaymentFrequencyType = RepaymentFrequencyType(id = 1, value = "Weeks"),
            amortizationType = AmortizationType(id = 1, value = "Equal instalments"),
            interestType = InterestType(id = 0, value = "Declining balance"),
            interestCalculationPeriodType = InterestCalculationPeriodType(id = 1, value = "Daily"),
            transactionProcessingStrategyCode = "mifos-standard-strategy",
            termFrequencyTypeOptions = listOf(TermFrequencyTypeOptions(id = 2, value = "Months")),
            repaymentFrequencyTypeOptions = listOf(RepaymentFrequencyTypeOptions(id = 1, value = "Weeks")),
            amortizationTypeOptions = listOf(AmortizationTypeOptions(id = 1, value = "Equal instalments")),
            interestTypeOptions = listOf(InterestTypeOptions(id = 0, value = "Declining balance")),
            interestCalculationPeriodTypeOptions = listOf(InterestCalculationPeriodType(id = 1, value = "Daily")),
            transactionProcessingStrategyOptions = listOf(
                TransactionProcessingStrategyOptions(id = 4, code = "mifos-standard-strategy", name = "Standard"),
            ),
            dataTables = datatables,
        )
    }
}
