/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(
    kpt.core.base.store.screen.ExperimentalScreenDataStreamTestingApi::class,
    kpt.core.data.testing.ExperimentalDataTestingApi::class,
)

package kpt.feature.documents.list

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenDataStream
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.screenDataStreamForTesting
import kpt.core.data.document.DocumentCommandRepository
import kpt.core.data.document.DocumentPreferencesRepository
import kpt.core.data.document.DocumentRepository
import kpt.core.data.testing.FakeNetworkMonitor
import kpt.core.data.testing.fineractRejection
import kpt.core.model.objects.noncoreobjects.Document
import kpt.core.model.objects.noncoreobjects.DocumentListPreferences
import kpt.core.model.objects.noncoreobjects.DocumentSort
import kpt.core.model.objects.noncoreobjects.DocumentUpload
import kpt.core.model.shared.GenericResponse
import kpt.feature.documents.profile.DocumentItem
import kpt.feature.documents.profile.LoanDocumentProfile
import kpt.feature.documents.profile.present
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DocumentListViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val docsState = MutableStateFlow<ScreenState<List<Document>>>(ScreenState.Loading)
    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    private val requested = mutableListOf<Pair<String, Int>>()
    private var downloadBytes: ByteArray? = byteArrayOf(1, 2, 3)

    private val repository = object : DocumentRepository {
        override fun documentsStream(
            entityType: String,
            entityId: Int,
            scope: CoroutineScope,
        ): ScreenDataStream<List<Document>> {
            requested += entityType to entityId
            return screenDataStreamForTesting(docsState, refreshTrigger = refreshes)
        }

        override suspend fun downloadDocument(entityType: String, entityId: Int, documentId: Int): ByteArray? =
            downloadBytes

        override suspend fun fetchDocuments(entityType: String, entityId: Int) =
            error("fetchDocuments is not used by the document list")
    }

    private class FakeCommands(
        private val result: () -> MutationResult<GenericResponse> =
            { MutationResult.Applied(GenericResponse(), synced = true) },
    ) : DocumentCommandRepository {
        val removed = mutableListOf<Int>()
        val updated = mutableListOf<Pair<Int, DocumentUpload>>()

        override suspend fun removeDocument(entityType: String, entityId: Int, documentId: Int) =
            result().also { removed += documentId }

        override suspend fun createDocument(entityType: String, entityId: Int, upload: DocumentUpload) =
            error("not used here")

        override suspend fun updateDocument(
            entityType: String,
            entityId: Int,
            documentId: Int,
            upload: DocumentUpload,
        ) = result().also { updated += documentId to upload }
    }

    private class FakePreferences : DocumentPreferencesRepository {
        override val listPreferences = MutableStateFlow(DocumentListPreferences())
        override fun update(preferences: DocumentListPreferences) {
            listPreferences.value = preferences
        }
    }

    private val preferences = FakePreferences()
    private val network = FakeNetworkMonitor(online = true)

    private fun viewModel(
        commands: FakeCommands = FakeCommands(),
        entityType: String = "loans",
    ) = DocumentListViewModel(
        repository = repository,
        documents = repository,
        commands = commands,
        preferences = preferences,
        networkMonitor = network,
        savedStateHandle = SavedStateHandle(mapOf("entityType" to entityType, "entityId" to 412)),
    )

    private fun loanDoc(id: Int, file: String, code: String) =
        Document(id = id, fileName = "AAAA800101HDFXXX01-$file", description = code)

    private fun item(id: Int, file: String, code: String): DocumentItem =
        LoanDocumentProfile.present(loanDoc(id, file, code))

    @Test
    fun theReadIsScopedToTheEntityFromTheRoute() = runTest(dispatcher) {
        viewModel(entityType = "groups")
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("groups" to 412), requested.toList())
    }

    @Test
    fun loanDocumentsArePresentedByTheLoanProfile() = runTest(dispatcher) {
        val vm = viewModel()
        docsState.value = ScreenState.Content(listOf(loanDoc(1, "18-CONTRATO_CREDITO_FIRMADO.pdf", "FIRMA")))
        vm.documentList.state.test {
            var item = awaitItem()
            while (item is ScreenState.Loading) item = awaitItem()
            val presented = assertIs<ScreenState.Content<List<DocumentItem>>>(item).data.single()
            assertEquals("Contrato crédito firmado", presented.title)
            assertEquals("18", presented.number)
            assertEquals("Contrato", presented.category?.name)
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(vm.categories.isNotEmpty())
    }

    @Test
    fun groupsGetNoCategories() = runTest(dispatcher) {
        assertTrue(viewModel(entityType = "groups").categories.isEmpty())
    }

    @Test
    fun aRefusedDeleteShowsTheServerReason() = runTest(dispatcher) {
        val reason = "User has no authority to: DELETE_DOCUMENT"
        val vm = viewModel(FakeCommands { MutationResult.Failed(fineractRejection(reason), rolledBack = true) })
        val doc = item(5, "04-CONSULTA_BURO.pdf", "CONSULTA")
        vm.trySendAction(DocumentListAction.RequestDelete(doc))
        vm.trySendAction(DocumentListAction.ConfirmDelete)
        testScheduler.advanceUntilIdle()
        assertEquals(DocumentNotice(NoticeKind.DeleteFailed, doc.title, reason, 403), vm.stateFlow.value.notice)
    }

    @Test
    fun aGatewayForbiddenWithNoReasonStillSaysForbidden() = runTest(dispatcher) {
        // Verbatim shape of the field gateway's 403 (device log, 2026-11-28): Spring's body, no Fineract message.
        val gateway403 = RuntimeException(
            "Client request(DELETE https://gw/1.0/field/v1/loans/1473/documents/402) invalid: 403 . Text: " +
                "\"{\"status\":403,\"error\":\"Forbidden\"," +
                "\"path\":\"/fineract-provider/api/v1/loans/1473/documents/402\"}\"",
        )
        val vm = viewModel(FakeCommands { MutationResult.Failed(gateway403, rolledBack = true) })
        val doc = item(5, "04-CONSULTA_BURO.pdf", "CONSULTA")
        vm.trySendAction(DocumentListAction.RequestDelete(doc))
        vm.trySendAction(DocumentListAction.ConfirmDelete)
        testScheduler.advanceUntilIdle()
        assertEquals(DocumentNotice(NoticeKind.DeleteFailed, doc.title, null, 403), vm.stateFlow.value.notice)
    }

    @Test
    fun deleteNeedsConfirmationAndNamesTheDocument() = runTest(dispatcher) {
        val commands = FakeCommands()
        val vm = viewModel(commands)
        val doc = item(5, "04-CONSULTA_BURO.pdf", "CONSULTA")

        vm.trySendAction(DocumentListAction.RequestDelete(doc))
        testScheduler.advanceUntilIdle()
        assertEquals(doc, vm.stateFlow.value.pendingDelete)
        assertTrue(commands.removed.isEmpty(), "nothing is deleted before the confirmation")

        vm.trySendAction(DocumentListAction.DismissDelete)
        testScheduler.advanceUntilIdle()
        assertNull(vm.stateFlow.value.pendingDelete)
        assertTrue(commands.removed.isEmpty(), "cancel keeps the document")

        vm.trySendAction(DocumentListAction.RequestDelete(doc))
        vm.trySendAction(DocumentListAction.ConfirmDelete)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf(5), commands.removed)
        assertEquals(DocumentNotice(NoticeKind.Deleted, doc.title), vm.stateFlow.value.notice)
    }

    @Test
    fun anOfflineDeleteSaysSo() = runTest(dispatcher) {
        val vm = viewModel(FakeCommands { MutationResult.Blocked(BlockReason.OFFLINE) })
        val doc = item(5, "04-CONSULTA_BURO.pdf", "CONSULTA")
        vm.trySendAction(DocumentListAction.RequestDelete(doc))
        vm.trySendAction(DocumentListAction.ConfirmDelete)
        testScheduler.advanceUntilIdle()
        assertEquals(NoticeKind.Offline, vm.stateFlow.value.notice?.kind)
        assertNull(vm.stateFlow.value.busy)
    }

    @Test
    fun aFailedFetchNeverReportsADownload() = runTest(dispatcher) {
        downloadBytes = null
        val vm = viewModel()
        val doc = item(5, "04-CONSULTA_BURO.pdf", "CONSULTA")
        vm.trySendAction(DocumentListAction.Download(doc))
        testScheduler.advanceUntilIdle()
        assertEquals(DocumentNotice(NoticeKind.DownloadFailed, doc.title), vm.stateFlow.value.notice)
        assertFalse(doc.id in vm.stateFlow.value.saved)
    }

    @Test
    fun viewOpensThePreviewWithTheBytes() = runTest(dispatcher) {
        val vm = viewModel()
        val doc = item(5, "04-CONSULTA_BURO.pdf", "CONSULTA")
        vm.trySendAction(DocumentListAction.View(doc))
        testScheduler.advanceUntilIdle()
        assertEquals(doc, vm.stateFlow.value.preview?.item)
        assertTrue(doc.id in vm.stateFlow.value.saved, "a viewed document stays viewable offline")
    }

    @Test
    fun editDetailsResendsTheCurrentFileWithTheNewName() = runTest(dispatcher) {
        val commands = FakeCommands()
        val vm = viewModel(commands)
        val doc = item(5, "04-CONSULTA_BURO.pdf", "CONSULTA")
        vm.trySendAction(DocumentListAction.RequestEdit(doc))
        vm.trySendAction(DocumentListAction.SaveEdit(name = "Buró marzo", description = "CONSULTA"))
        testScheduler.advanceUntilIdle()
        val (id, upload) = commands.updated.single()
        assertEquals(5, id)
        assertEquals("Buró marzo", upload.name)
        assertEquals(3, upload.bytes.size)
        assertEquals(NoticeKind.Updated, vm.stateFlow.value.notice?.kind)
    }

    @Test
    fun uploadAndReplaceOpenTheUploadFormAndTheListReReadsOnReturn() = runTest(dispatcher) {
        val vm = viewModel()
        vm.eventFlow.test {
            vm.trySendAction(DocumentListAction.OpenUpload())
            assertEquals(DocumentListEvent.OpenUpload("loans", 412, null), awaitItem())
            vm.trySendAction(DocumentListAction.OpenUpload(documentId = 5))
            assertEquals(DocumentListEvent.OpenUpload("loans", 412, 5), awaitItem())
        }
        assertTrue(vm.stateFlow.value.refreshOnReturn)
        vm.trySendAction(DocumentListAction.Resumed)
        testScheduler.advanceUntilIdle()
        assertFalse(vm.stateFlow.value.refreshOnReturn, "re-read once, not on every resume")
    }

    @Test
    fun sortAndViewAreRemembered() = runTest(dispatcher) {
        val vm = viewModel()
        vm.trySendAction(DocumentListAction.Sort(DocumentSort.NAME))
        vm.trySendAction(DocumentListAction.ToggleView)
        testScheduler.advanceUntilIdle()
        assertEquals(DocumentListPreferences(sort = DocumentSort.NAME, grid = false), preferences.listPreferences.value)
    }

    @Test
    fun visibleDocumentsFiltersSearchesAndSorts() {
        val items = listOf(
            item(3, "18-CONTRATO_CREDITO_FIRMADO.pdf", "FIRMA"),
            item(1, "04-CONSULTA_BURO.pdf", "CONSULTA"),
            item(2, "01-SOLICITUD_CREDITO.pdf", "SOLICITUD"),
        )
        val order = LoanDocumentProfile.categories.map { it.name }

        val byNumber = visibleDocuments(items, "", null, DocumentSort.NUMBER, order).map { it.number }
        assertEquals(listOf("01", "04", "18"), byNumber)

        val searched = visibleDocuments(items, "contrato", null, DocumentSort.NUMBER, order)
        assertEquals(listOf(3), searched.map { it.id })

        val byFileName = visibleDocuments(items, "buro", null, DocumentSort.NUMBER, order)
        assertEquals(listOf(1), byFileName.map { it.id })

        val consulta = visibleDocuments(items, "", "Consulta", DocumentSort.NUMBER, order)
        assertEquals(listOf(1), consulta.map { it.id })

        val newest = visibleDocuments(items, "", null, DocumentSort.UPLOADED, order).map { it.id }
        assertEquals(listOf(3, 2, 1), newest)

        val byCategory = visibleDocuments(items, "", null, DocumentSort.CATEGORY, order).map { it.category?.name }
        assertEquals(listOf("Contrato", "Consulta", "Otros"), byCategory)
    }
}
