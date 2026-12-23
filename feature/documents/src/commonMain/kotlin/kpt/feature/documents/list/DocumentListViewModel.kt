/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.documents.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kpt.core.base.data.infra.NetworkMonitor
import kpt.core.base.store.error.ErrorCategory
import kpt.core.base.store.error.categorize
import kpt.core.base.store.mutation.BlockReason
import kpt.core.base.store.mutation.MutationResult
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.viewmodel.BaseViewModel
import kpt.core.data.document.DocumentCommandRepository
import kpt.core.data.document.DocumentPreferencesRepository
import kpt.core.data.document.DocumentRepository
import kpt.core.model.objects.error.serverErrorMessage
import kpt.core.model.objects.noncoreobjects.DocumentListPreferences
import kpt.core.model.objects.noncoreobjects.DocumentSort
import kpt.core.model.objects.noncoreobjects.DocumentUpload
import kpt.feature.documents.profile.DocumentItem
import kpt.feature.documents.profile.documentProfileFor
import kpt.feature.documents.profile.present
import kpt.feature.documents.save.SaveOutcome
import kpt.feature.documents.save.saveDocumentFile

/**
 * Documents attached to ANY Fineract entity (loans, groups, savings) — MIFOSAC-785 redesign.
 *
 * Entity-specific behaviour comes only from the [kpt.feature.documents.profile.DocumentProfile] for
 * `entityType`: the loan profile adds categories, number badges and readable code titles; every other
 * entity keeps the plain readable list.
 *
 * Download now WRITES the file (or downloads it on web) and reports what happened — it used to fetch
 * the bytes, discard them and say "Download successful" (`document-download-saves-nothing`).
 *
 * Delete lives behind the More menu and a confirmation naming the document. Writes need a connection;
 * permission is the server's call — a refused write shows Fineract's own reason, not a hidden button.
 */
internal class DocumentListViewModel(
    repository: DocumentRepository,
    private val documents: DocumentRepository,
    private val commands: DocumentCommandRepository,
    private val preferences: DocumentPreferencesRepository,
    networkMonitor: NetworkMonitor,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<DocumentListState, DocumentListEvent, DocumentListAction>(
    DocumentListState(
        entityType = savedStateHandle.get<String>(ENTITY_TYPE_KEY).orEmpty(),
        entityId = savedStateHandle.get<Int>(ENTITY_ID_KEY) ?: -1,
    ),
) {

    private val profile = documentProfileFor(state.entityType)

    private val stream = repository.documentsStream(
        entityType = state.entityType,
        entityId = state.entityId,
        scope = viewModelScope,
    )

    /** The record's documents, each presented by the entity's profile. */
    val documentList: StateFlow<ScreenState<List<DocumentItem>>> = stream.state
        .map { screen -> screen.mapContent { list -> list.map(profile::present) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), ScreenState.Loading)

    /** The profile's category order — empty when the entity has no categories (no chips). */
    val categories: List<String> = profile.categories.map { it.name }

    /** Remembered sort + grid/list, shared by every documents list on this device. */
    val listPreferences: StateFlow<DocumentListPreferences> = preferences.listPreferences

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS), true)

    override fun handleAction(action: DocumentListAction) {
        when (action) {
            DocumentListAction.NavigateBack -> sendEvent(DocumentListEvent.NavigateBack)
            DocumentListAction.Refresh -> stream.refresh()
            is DocumentListAction.OpenUpload -> openUpload(action.documentId)
            DocumentListAction.Resumed -> refreshAfterUpload()
            DocumentListAction.DismissNotice -> update { copy(notice = null) }
            is DocumentListAction.Search -> update { copy(query = action.query) }
            is DocumentListAction.FilterCategory -> update { copy(category = action.category) }
            is DocumentListAction.Sort -> preferences.update(listPreferences.value.copy(sort = action.sort))
            DocumentListAction.ToggleView ->
                preferences.update(listPreferences.value.copy(grid = !listPreferences.value.grid))

            else -> handleDocumentAction(action)
        }
    }

    /** Actions on one document (menu, view, download, edit, delete). */
    private fun handleDocumentAction(action: DocumentListAction) {
        when (action) {
            is DocumentListAction.OpenMenu -> update { copy(menuFor = action.documentId) }
            is DocumentListAction.View -> view(action.item)
            is DocumentListAction.Download -> download(action.item)
            is DocumentListAction.RequestDelete -> update { copy(menuFor = null, pendingDelete = action.item) }
            DocumentListAction.ConfirmDelete -> state.pendingDelete?.let(::remove)
            is DocumentListAction.RequestEdit -> update { copy(menuFor = null, editing = action.item) }
            is DocumentListAction.SaveEdit -> saveEdit(action.name, action.description)
            else -> dismiss(action)
        }
    }

    /** Closing a menu, preview or sheet. */
    private fun dismiss(action: DocumentListAction) = when (action) {
        DocumentListAction.CloseMenu -> update { copy(menuFor = null) }
        DocumentListAction.ClosePreview -> update { copy(preview = null) }
        DocumentListAction.DismissDelete -> update { copy(pendingDelete = null) }
        DocumentListAction.DismissEdit -> update { copy(editing = null) }
        else -> Unit
    }

    /**
     * Clears [DocumentListState.busy] and tells the officer [kind] about [subject], with the server's
     * own reason when it rejected the write (e.g. "User has no authority to: DELETE_DOCUMENT").
     */
    private fun done(kind: NoticeKind?, subject: String, result: MutationResult<*>? = null) = update {
        val cause = (result as? MutationResult.Failed)?.cause
        copy(
            busy = null,
            notice = kind?.let { DocumentNotice(it, subject, cause.serverErrorMessage(), cause?.httpStatus()) },
        )
    }

    private fun update(change: DocumentListState.() -> DocumentListState) {
        mutableStateFlow.value = state.change()
    }

    private fun view(item: DocumentItem) {
        if (state.busy != null) return
        update { copy(busy = item.id) }
        viewModelScope.launch {
            val bytes = documents.downloadDocument(state.entityType, state.entityId, item.id)
            update {
                if (bytes == null) {
                    copy(busy = null, notice = DocumentNotice(NoticeKind.ViewFailed, item.title))
                } else {
                    copy(busy = null, preview = DocumentPreview(item, bytes), saved = saved + item.id)
                }
            }
        }
    }

    private fun download(item: DocumentItem) {
        if (state.busy != null) return
        update { copy(busy = item.id, notice = null) }
        viewModelScope.launch {
            val bytes = documents.downloadDocument(state.entityType, state.entityId, item.id)
            val outcome = if (bytes == null) SaveOutcome.Failed else saveDocumentFile(bytes, item.fileName)
            if (outcome == SaveOutcome.Saved) update { copy(saved = saved + item.id) }
            val kind = when (outcome) {
                SaveOutcome.Saved -> NoticeKind.Saved
                SaveOutcome.Cancelled -> null
                SaveOutcome.Failed -> NoticeKind.DownloadFailed
            }
            done(kind, item.title)
        }
    }

    private fun remove(item: DocumentItem) {
        update { copy(pendingDelete = null, busy = item.id, notice = null) }
        viewModelScope.launch {
            val result = commands.removeDocument(state.entityType, state.entityId, item.id)
            done(kindFor(result, NoticeKind.Deleted, NoticeKind.DeleteFailed), item.title, result)
            if (result is MutationResult.Applied) stream.refresh(forceFresh = true)
        }
    }

    /** Fineract's PUT replaces the file too, so metadata edits re-send the current bytes. */
    private fun saveEdit(name: String, description: String) {
        val item = state.editing ?: return
        update { copy(editing = null, busy = item.id, notice = null) }
        viewModelScope.launch {
            val bytes = documents.downloadDocument(state.entityType, state.entityId, item.id)
            if (bytes == null) {
                done(NoticeKind.UpdateFailed, item.title)
                return@launch
            }
            val upload = DocumentUpload(
                name = name.trim().ifEmpty { item.title },
                fileName = item.fileName,
                mimeType = item.document.type ?: mimeTypeOf(item.fileName),
                bytes = bytes,
                description = description.trim().ifEmpty { null },
            )
            applyUpdate(item, upload)
        }
    }

    private suspend fun applyUpdate(item: DocumentItem, upload: DocumentUpload) {
        val result = commands.updateDocument(state.entityType, state.entityId, item.id, upload)
        done(kindFor(result, NoticeKind.Updated, NoticeKind.UpdateFailed), upload.name, result)
        if (result is MutationResult.Applied) stream.refresh(forceFresh = true)
    }

    /**
     * Upload and Replace run in the upload screen (pick, name, describe, send). Coming back, the list
     * re-reads once — only after a trip there, never on every resume.
     */
    private fun openUpload(documentId: Int?) {
        update { copy(menuFor = null, refreshOnReturn = true) }
        sendEvent(DocumentListEvent.OpenUpload(state.entityType, state.entityId, documentId))
    }

    private fun refreshAfterUpload() {
        if (!state.refreshOnReturn) return
        update { copy(refreshOnReturn = false) }
        stream.refresh(forceFresh = true)
    }

    private fun kindFor(result: MutationResult<*>, ok: NoticeKind, failed: NoticeKind): NoticeKind = when (result) {
        is MutationResult.Applied -> ok
        is MutationResult.Blocked -> if (result.reason == BlockReason.OFFLINE) NoticeKind.Offline else failed
        is MutationResult.Failed -> {
            Logger.e(tag = TAG, throwable = result.cause) { "document write failed" }
            failed
        }

        is MutationResult.Conflicted -> failed
    }

    private companion object {
        const val TAG = "DocumentList"
        const val ENTITY_TYPE_KEY = "entityType"
        const val ENTITY_ID_KEY = "entityId"
        const val STATE_TIMEOUT_MS = 5_000L
    }
}

private fun <T, R> ScreenState<T>.mapContent(transform: (T) -> R): ScreenState<R> = when (this) {
    is ScreenState.Content -> ScreenState.Content(transform(data), fetchedAt, freshnessSignal)
    ScreenState.Loading -> ScreenState.Loading
    ScreenState.Empty -> ScreenState.Empty
    ScreenState.Unauthenticated -> ScreenState.Unauthenticated
    is ScreenState.NoNetwork -> this
    is ScreenState.Error -> this
}

internal fun mimeTypeOf(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
    "pdf" -> "application/pdf"
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    else -> "application/octet-stream"
}

/**
 * The documents the officer sees: search over title, original file name and description, the
 * category chip, then the remembered sort. Pure, so it is unit-tested directly.
 */
internal fun visibleDocuments(
    items: List<DocumentItem>,
    query: String,
    category: String?,
    sort: DocumentSort,
    categoryOrder: List<String>,
): List<DocumentItem> {
    val needle = query.trim().lowercase()
    val filtered = items.filter { item ->
        (category == null || item.category?.name == category) &&
            (
                needle.isEmpty() ||
                    item.title.lowercase().contains(needle) ||
                    item.fileName.lowercase().contains(needle) ||
                    item.document.description.orEmpty().lowercase().contains(needle)
                )
    }
    val categoryRank: (DocumentItem) -> Int = { item ->
        categoryOrder.indexOf(item.category?.name).takeIf { it >= 0 } ?: Int.MAX_VALUE
    }
    return when (sort) {
        DocumentSort.NUMBER ->
            filtered.sortedWith(compareBy({ it.number == null }, { it.number?.toIntOrNull() }, { it.title }))

        DocumentSort.NAME -> filtered.sortedBy { it.title.lowercase() }
        DocumentSort.UPLOADED -> filtered.sortedByDescending { it.id }
        DocumentSort.CATEGORY -> filtered.sortedWith(compareBy(categoryRank, { it.title }))
    }
}

internal data class DocumentListState(
    val entityType: String = "",
    val entityId: Int = -1,
    val query: String = "",
    val category: String? = null,
    val menuFor: Int? = null,
    /** The document a View / Download / write is in flight for — one at a time. */
    val busy: Int? = null,
    val preview: DocumentPreview? = null,
    val pendingDelete: DocumentItem? = null,
    val editing: DocumentItem? = null,
    /** Set when the upload screen was opened, so the list re-reads on return. */
    val refreshOnReturn: Boolean = false,
    /** Documents whose bytes were fetched this session — they stay viewable offline. */
    val saved: Set<Int> = emptySet(),
    val notice: DocumentNotice? = null,
)

internal class DocumentPreview(val item: DocumentItem, val bytes: ByteArray)

/** What to tell the officer, naming the document — plus the server's reason when it refused. */
internal data class DocumentNotice(
    val kind: NoticeKind,
    val subject: String,
    /** Fineract's `defaultUserMessage`, when the body carried one. */
    val detail: String? = null,
    /** The HTTP status when the body named no reason — the field gateway answers a 403 with none. */
    val httpStatus: Int? = null,
)

private fun Throwable.httpStatus(): Int? = when (val category = categorize(this)) {
    is ErrorCategory.ClientError -> category.httpCode
    is ErrorCategory.Server -> category.httpCode
    else -> null
}

internal enum class NoticeKind {
    Saved,
    DownloadFailed,
    ViewFailed,
    Deleted,
    DeleteFailed,
    Updated,
    UpdateFailed,
    Offline,
}

internal sealed interface DocumentListEvent {
    data object NavigateBack : DocumentListEvent

    /** `documentId` null = upload a new document; a value = replace that one. */
    data class OpenUpload(val entityType: String, val entityId: Int, val documentId: Int?) : DocumentListEvent
}

internal sealed interface DocumentListAction {
    data object NavigateBack : DocumentListAction
    data object Refresh : DocumentListAction
    data object DismissNotice : DocumentListAction
    data class Search(val query: String) : DocumentListAction
    data class FilterCategory(val category: String?) : DocumentListAction
    data class Sort(val sort: DocumentSort) : DocumentListAction
    data object ToggleView : DocumentListAction
    data class OpenMenu(val documentId: Int) : DocumentListAction
    data object CloseMenu : DocumentListAction
    data class View(val item: DocumentItem) : DocumentListAction
    data object ClosePreview : DocumentListAction
    data class Download(val item: DocumentItem) : DocumentListAction
    data class RequestDelete(val item: DocumentItem) : DocumentListAction
    data object DismissDelete : DocumentListAction
    data object ConfirmDelete : DocumentListAction
    data class RequestEdit(val item: DocumentItem) : DocumentListAction
    data object DismissEdit : DocumentListAction
    data class SaveEdit(val name: String, val description: String) : DocumentListAction
    data class OpenUpload(val documentId: Int? = null) : DocumentListAction
    data object Resumed : DocumentListAction
}
