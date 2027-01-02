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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.effects.EventsEffect
import kpt.core.base.ui.screen.ScreenContent
import kpt.core.designsystem.fieldofficer.component.AppScaffold
import kpt.core.designsystem.icon.AppIcons
import kpt.core.model.access.AppFeature
import kpt.core.model.access.UserAction
import kpt.core.model.objects.noncoreobjects.DocumentListPreferences
import kpt.core.model.objects.noncoreobjects.DocumentSort
import kpt.core.ui.access.isAllowed
import kpt.feature.documents.generated.resources.Res
import kpt.feature.documents.generated.resources.feature_document_back
import kpt.feature.documents.generated.resources.feature_document_category_all
import kpt.feature.documents.generated.resources.feature_document_category_count
import kpt.feature.documents.generated.resources.feature_document_delete_failed
import kpt.feature.documents.generated.resources.feature_document_deleted
import kpt.feature.documents.generated.resources.feature_document_download_failed
import kpt.feature.documents.generated.resources.feature_document_empty_body
import kpt.feature.documents.generated.resources.feature_document_empty_title
import kpt.feature.documents.generated.resources.feature_document_entity_clients
import kpt.feature.documents.generated.resources.feature_document_entity_groups
import kpt.feature.documents.generated.resources.feature_document_entity_loans
import kpt.feature.documents.generated.resources.feature_document_entity_other
import kpt.feature.documents.generated.resources.feature_document_entity_savings
import kpt.feature.documents.generated.resources.feature_document_error_title
import kpt.feature.documents.generated.resources.feature_document_failed_reason
import kpt.feature.documents.generated.resources.feature_document_no_permission
import kpt.feature.documents.generated.resources.feature_document_offline
import kpt.feature.documents.generated.resources.feature_document_offline_body
import kpt.feature.documents.generated.resources.feature_document_retry
import kpt.feature.documents.generated.resources.feature_document_saved
import kpt.feature.documents.generated.resources.feature_document_search_hint
import kpt.feature.documents.generated.resources.feature_document_sort
import kpt.feature.documents.generated.resources.feature_document_sort_category
import kpt.feature.documents.generated.resources.feature_document_sort_name
import kpt.feature.documents.generated.resources.feature_document_sort_number
import kpt.feature.documents.generated.resources.feature_document_sort_uploaded
import kpt.feature.documents.generated.resources.feature_document_title
import kpt.feature.documents.generated.resources.feature_document_update_failed
import kpt.feature.documents.generated.resources.feature_document_updated
import kpt.feature.documents.generated.resources.feature_document_upload_title
import kpt.feature.documents.generated.resources.feature_document_view_failed
import kpt.feature.documents.generated.resources.feature_document_view_toggle
import kpt.feature.documents.profile.DocumentItem
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The documents of one Fineract record — MIFOSAC-785 redesign, converted from the Stitch renders in
 * `idea-layer/mockups/documents/stitch/` (loading · content · empty · error · offline).
 *
 * Readable cards (title / number / type / category / file name), search + sort + grid/list, View and
 * Download on the card, Edit / Replace / Delete behind More, and an Upload FAB that opens the upload form. Generic: the
 * loan-only parts come from the entity's DocumentProfile, so groups and savings get the plain list.
 */
@Composable
internal fun DocumentListScreen(
    onBackPressed: () -> Unit,
    onOpenUpload: (entityType: String, entityId: Int, documentId: Int?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DocumentListViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val documents by viewModel.documentList.state.collectAsStateWithLifecycle(ScreenState.Loading)
    val preferences by viewModel.listPreferences.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val permissions = DocumentPermissions(
        canUpload = isAllowed(AppFeature.DOCUMENT, UserAction.CREATE),
        canEdit = isAllowed(AppFeature.DOCUMENT, UserAction.UPDATE),
        canDelete = isAllowed(AppFeature.DOCUMENT, UserAction.DELETE),
    )

    EventsEffect(viewModel.eventFlow) { event ->
        when (event) {
            DocumentListEvent.NavigateBack -> onBackPressed()
            is DocumentListEvent.OpenUpload -> onOpenUpload(event.entityType, event.entityId, event.documentId)
        }
    }

    val onAction: (DocumentListAction) -> Unit = remember(viewModel) { { viewModel.trySendAction(it) } }
    // Back from the upload screen: the view model re-reads only if it sent the officer there.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onAction(DocumentListAction.Resumed) }
    DocumentListContent(
        state = state,
        documents = documents,
        preferences = preferences,
        isOnline = isOnline,
        permissions = permissions,
        categories = viewModel.categories,
        onAction = onAction,
        onUpload = { onAction(DocumentListAction.OpenUpload()) },
        onReplace = { item -> onAction(DocumentListAction.OpenUpload(item.id)) },
        modifier = modifier,
    )
}

/** Stateless half — rendered in tests and previews without Koin. */
@Composable
internal fun DocumentListContent(
    state: DocumentListState,
    documents: ScreenState<List<DocumentItem>>,
    preferences: DocumentListPreferences,
    isOnline: Boolean,
    categories: List<String>,
    onAction: (DocumentListAction) -> Unit,
    onUpload: () -> Unit,
    onReplace: (DocumentItem) -> Unit,
    modifier: Modifier = Modifier,
    permissions: DocumentPermissions = DocumentPermissions.ALL,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val noticeText = state.notice?.let { noticeText(it) }
    LaunchedEffect(state.notice) {
        if (noticeText != null) {
            snackbarHostState.showSnackbar(noticeText)
            onAction(DocumentListAction.DismissNotice)
        }
    }

    val count = (documents as? ScreenState.Content)?.data?.size
    // The empty state carries its own upload tile; once there are documents the FAB takes over.
    val canUpload = isOnline && permissions.canUpload
    val showFab = (count ?: 0) > 0 && canUpload
    AppScaffold(
        modifier = modifier.testTag(DocumentListTestTags.SCREEN),
        snackbarHostState = snackbarHostState,
        topBar = { DocumentsTopBar(state.entityType, state.entityId, count, onAction) },
        floatingActionButton = { if (showFab) UploadFab(onUpload) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (!isOnline) OfflineBanner()
            ScreenContent(
                state = documents,
                onRetry = { onAction(DocumentListAction.Refresh) },
                modifier = Modifier.fillMaxSize(),
                loading = { SkeletonList() },
                empty = { EmptyDocuments(canUpload = canUpload, onUpload) },
                error = { ErrorState(onRetry = { onAction(DocumentListAction.Refresh) }) },
            ) { items, _ ->
                if (items.isEmpty()) {
                    EmptyDocuments(canUpload = canUpload, onUpload)
                } else {
                    DocumentsBody(
                        items = items,
                        state = state,
                        preferences = preferences,
                        isOnline = isOnline,
                        permissions = permissions,
                        categories = categories,
                        callbacks = CardCallbacks(onAction, onReplace),
                    )
                }
            }
        }
    }

    state.pendingDelete?.let { DeleteSheet(it, onAction) }
    state.editing?.let { EditSheet(it, onAction) }
    state.preview?.let { PreviewDialog(it, onAction) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentsTopBar(entityType: String, entityId: Int, count: Int?, onAction: (DocumentListAction) -> Unit) {
    Column {
        TopAppBar(
            navigationIcon = {
                IconButton(
                    onClick = { onAction(DocumentListAction.NavigateBack) },
                    modifier = Modifier.testTag(DocumentListTestTags.BACK),
                ) { Icon(AppIcons.ArrowBack, stringResource(Res.string.feature_document_back)) }
            },
            title = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.feature_document_title),
                            style = KptTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (count != null) {
                            Badge(
                                containerColor = KptTheme.colorScheme.primaryContainer,
                                contentColor = KptTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(start = KptTheme.spacing.sm),
                            ) { Text(count.toString(), modifier = Modifier.padding(horizontal = 2.dp)) }
                        }
                    }
                    Text(
                        stringResource(entityLabel(entityType), entityId.toString()),
                        style = KptTheme.typography.bodySmall,
                        color = KptTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            modifier = Modifier.testTag(DocumentListTestTags.TOP_BAR),
        )
        HorizontalDivider(color = KptTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun DocumentsBody(
    items: List<DocumentItem>,
    state: DocumentListState,
    preferences: DocumentListPreferences,
    isOnline: Boolean,
    permissions: DocumentPermissions,
    categories: List<String>,
    callbacks: CardCallbacks,
) {
    val visible = remember(items, state.query, state.category, preferences.sort, categories) {
        visibleDocuments(items, state.query, state.category, preferences.sort, categories)
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (preferences.grid) columnsFor(maxWidth) else 1
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            // Extra bottom room so the upload FAB never covers the last card.
            contentPadding = PaddingValues(
                start = KptTheme.spacing.md,
                top = KptTheme.spacing.md,
                end = KptTheme.spacing.md,
                bottom = FAB_CLEARANCE,
            ),
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(if (preferences.grid) KptTheme.spacing.md else 0.dp),
            modifier = Modifier
                .fillMaxSize()
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = CONTENT_MAX_WIDTH)
                .testTag(DocumentListTestTags.GRID),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Toolbar(state.query, preferences, callbacks.onAction)
            }
            if (categories.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CategoryChips(items, state.category, categories, callbacks.onAction)
                }
            }
            items(visible, key = { it.id }) { item ->
                val actions = CardActions(
                    canView = isOnline || item.id in state.saved,
                    canEdit = isOnline && permissions.canEdit,
                    canDelete = isOnline && permissions.canDelete,
                    isSaved = !isOnline && item.id in state.saved,
                    isBusy = state.busy == item.id,
                )
                if (preferences.grid) {
                    DocumentCard(item, actions, state.menuFor == item.id, callbacks)
                } else {
                    DocumentRow(item, actions, state.menuFor == item.id, callbacks)
                }
            }
        }
    }
}

private val FAB_CLEARANCE = 96.dp
private const val HTTP_FORBIDDEN = 403

/** "Couldn't delete X" plus the server's reason: Fineract's message, else what its HTTP status means. */
@Composable
private fun noticeText(notice: DocumentNotice): String {
    val base = stringResource(notice.kind.messageRes(), notice.subject)
    val reason = notice.detail ?: when (notice.httpStatus) {
        null -> null
        HTTP_FORBIDDEN -> stringResource(Res.string.feature_document_no_permission)
        else -> "HTTP ${notice.httpStatus}"
    }
    return reason?.let { stringResource(Res.string.feature_document_failed_reason, base, it) } ?: base
}

@Composable
private fun UploadFab(onClick: () -> Unit) {
    val label = stringResource(Res.string.feature_document_upload_title)
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(AppIcons.Upload, contentDescription = null) },
        text = { Text(label) },
        containerColor = KptTheme.colorScheme.primary,
        contentColor = KptTheme.colorScheme.onPrimary,
        modifier = Modifier
            .testTag(DocumentListTestTags.UPLOAD_FAB)
            .semantics { contentDescription = label },
    )
}

@Composable
private fun Toolbar(query: String, preferences: DocumentListPreferences, onAction: (DocumentListAction) -> Unit) {
    var sortOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().testTag(DocumentListTestTags.TOOLBAR),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { onAction(DocumentListAction.Search(it)) },
            placeholder = { Text(stringResource(Res.string.feature_document_search_hint)) },
            leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
            singleLine = true,
            shape = KptTheme.shapes.small,
            modifier = Modifier.weight(1f).testTag(DocumentListTestTags.SEARCH),
        )
        androidx.compose.foundation.layout.Box {
            IconButton(onClick = { sortOpen = true }, modifier = Modifier.testTag(DocumentListTestTags.SORT)) {
                Icon(AppIcons.FilterList, stringResource(Res.string.feature_document_sort))
            }
            DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                DocumentSort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = { Text(stringResource(sort.labelRes())) },
                        trailingIcon = {
                            if (sort == preferences.sort) Icon(AppIcons.Check, contentDescription = null)
                        },
                        onClick = {
                            sortOpen = false
                            onAction(DocumentListAction.Sort(sort))
                        },
                    )
                }
            }
        }
        IconButton(
            onClick = { onAction(DocumentListAction.ToggleView) },
            modifier = Modifier.testTag(DocumentListTestTags.VIEW_TOGGLE),
        ) {
            Icon(
                if (preferences.grid) AppIcons.Menu else AppIcons.Dashboard,
                stringResource(Res.string.feature_document_view_toggle),
            )
        }
    }
}

@Composable
private fun CategoryChips(
    items: List<DocumentItem>,
    selected: String?,
    categories: List<String>,
    onAction: (DocumentListAction) -> Unit,
) {
    val counts = items.groupingBy { it.category?.name }.eachCount()
    val present = items.mapNotNull { it.category }.distinctBy { it.name }.sortedBy { categories.indexOf(it.name) }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
        modifier = Modifier.testTag(DocumentListTestTags.CATEGORIES),
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onAction(DocumentListAction.FilterCategory(null)) },
                label = { Text(stringResource(Res.string.feature_document_category_all, items.size)) },
            )
        }
        items(present, key = { it.name }) { category ->
            FilterChip(
                selected = selected == category.name,
                onClick = { onAction(DocumentListAction.FilterCategory(category.name)) },
                leadingIcon = { CategoryDot(category.slot) },
                label = {
                    val count = counts[category.name] ?: 0
                    Text(stringResource(Res.string.feature_document_category_count, category.name, count))
                },
            )
        }
    }
}

@Composable
private fun OfflineBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(KptTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.sm)
            .testTag(DocumentListTestTags.OFFLINE),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) {
        Icon(AppIcons.CloudOff, contentDescription = null, tint = KptTheme.colorScheme.onTertiaryContainer)
        Text(
            stringResource(Res.string.feature_document_offline_body),
            style = KptTheme.typography.bodySmall,
            color = KptTheme.colorScheme.onTertiaryContainer,
        )
    }
}

@Composable
private fun EmptyDocuments(canUpload: Boolean, onUpload: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(KptTheme.spacing.lg).testTag(DocumentListTestTags.EMPTY),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md, Alignment.CenterVertically),
    ) {
        IconDisc(AppIcons.Folder, KptTheme.colorScheme.primaryContainer, KptTheme.colorScheme.primary)
        Text(
            stringResource(Res.string.feature_document_empty_title),
            style = KptTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            stringResource(Res.string.feature_document_empty_body),
            style = KptTheme.typography.bodyMedium,
            color = KptTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (canUpload) UploadTile(onClick = onUpload, modifier = Modifier.widthIn(max = EMPTY_MAX_WIDTH))
    }
}

@Composable
private fun ErrorState(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(KptTheme.spacing.lg).testTag(DocumentListTestTags.ERROR),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md, Alignment.CenterVertically),
    ) {
        IconDisc(AppIcons.Error, KptTheme.colorScheme.errorContainer, KptTheme.colorScheme.onErrorContainer)
        Text(
            stringResource(Res.string.feature_document_error_title),
            style = KptTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        androidx.compose.material3.Button(
            onClick = onRetry,
            modifier = Modifier.widthIn(min = 200.dp).testTag(DocumentListTestTags.RETRY),
        ) { Text(stringResource(Res.string.feature_document_retry)) }
    }
}

@Composable
private fun IconDisc(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: androidx.compose.ui.graphics.Color,
    tint: androidx.compose.ui.graphics.Color,
) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(72.dp)
            .background(container, androidx.compose.foundation.shape.CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(32.dp)) }
}

/** Shimmer-free skeletons mirroring the card anatomy, block for block. */
@Composable
private fun SkeletonList() {
    Column(
        modifier = Modifier.fillMaxSize().padding(KptTheme.spacing.md).testTag(DocumentListTestTags.SKELETON),
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
    ) {
        repeat(SKELETON_CARDS) {
            androidx.compose.material3.OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(KptTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkeletonBar(0.15f, 18.dp)
                    SkeletonBar(0.7f, 20.dp)
                    SkeletonBar(0.35f, 14.dp)
                    SkeletonBar(0.85f, 12.dp)
                }
            }
        }
    }
}

@Composable
private fun SkeletonBar(fraction: Float, height: Dp) {
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxWidth(fraction)
            .size(height = height, width = 0.dp)
            .background(KptTheme.colorScheme.surfaceVariant, KptTheme.shapes.small),
    )
}

private fun columnsFor(width: Dp): Int = when {
    width < 600.dp -> 1
    width < 840.dp -> 2
    width < 1200.dp -> 3
    else -> 4
}

private val CONTENT_MAX_WIDTH = 1200.dp
private val EMPTY_MAX_WIDTH = 480.dp
private const val SKELETON_CARDS = 4

private fun entityLabel(entityType: String): StringResource = when (entityType.lowercase()) {
    "clients" -> Res.string.feature_document_entity_clients
    "loans" -> Res.string.feature_document_entity_loans
    "groups" -> Res.string.feature_document_entity_groups
    "savings", "savingsaccounts" -> Res.string.feature_document_entity_savings
    else -> Res.string.feature_document_entity_other
}

private fun DocumentSort.labelRes(): StringResource = when (this) {
    DocumentSort.NUMBER -> Res.string.feature_document_sort_number
    DocumentSort.NAME -> Res.string.feature_document_sort_name
    DocumentSort.UPLOADED -> Res.string.feature_document_sort_uploaded
    DocumentSort.CATEGORY -> Res.string.feature_document_sort_category
}

private fun NoticeKind.messageRes(): StringResource = when (this) {
    NoticeKind.Saved -> Res.string.feature_document_saved
    NoticeKind.DownloadFailed -> Res.string.feature_document_download_failed
    NoticeKind.ViewFailed -> Res.string.feature_document_view_failed
    NoticeKind.Deleted -> Res.string.feature_document_deleted
    NoticeKind.DeleteFailed -> Res.string.feature_document_delete_failed
    NoticeKind.Updated -> Res.string.feature_document_updated
    NoticeKind.UpdateFailed -> Res.string.feature_document_update_failed
    NoticeKind.Offline -> Res.string.feature_document_offline
}

/** Stable handles for UI tests and Maestro — the idea-layer ui.yaml testTags. */
internal object DocumentListTestTags {
    const val SCREEN = "documents_screen"
    const val TOP_BAR = "documents_top_bar"
    const val BACK = "documents_back"
    const val TOOLBAR = "documents_toolbar"
    const val SEARCH = "documents_search"
    const val SORT = "documents_sort"
    const val VIEW_TOGGLE = "documents_view_toggle"
    const val CATEGORIES = "documents_categories"
    const val GRID = "documents_grid"
    const val CARD = "documents_card"
    const val VIEW = "documents_view"
    const val DOWNLOAD = "documents_download"
    const val MORE = "documents_more"
    const val EDIT = "documents_edit"
    const val EDIT_NAME = "documents_edit_name"
    const val EDIT_SAVE = "documents_edit_save"
    const val REPLACE = "documents_replace"
    const val DELETE = "documents_delete"
    const val DELETE_DIALOG = "documents_delete_sheet"
    const val DELETE_CONFIRM = "documents_delete_confirm"
    const val UPLOAD = "documents_upload"
    const val UPLOAD_FAB = "documents_upload_fab"
    const val PREVIEW = "documents_preview"
    const val EMPTY = "documents_empty"
    const val ERROR = "documents_error"
    const val RETRY = "documents_retry"
    const val OFFLINE = "documents_offline"
    const val SKELETON = "documents_skeleton"
}
