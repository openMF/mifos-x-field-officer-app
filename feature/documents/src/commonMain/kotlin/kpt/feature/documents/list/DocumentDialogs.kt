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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.fieldofficer.component.AppBottomSheet
import kpt.core.designsystem.icon.AppIcons
import kpt.core.ui.components.AppDocumentViewer
import kpt.feature.documents.generated.resources.Res
import kpt.feature.documents.generated.resources.feature_document_action_cancel
import kpt.feature.documents.generated.resources.feature_document_action_close
import kpt.feature.documents.generated.resources.feature_document_action_delete
import kpt.feature.documents.generated.resources.feature_document_action_save
import kpt.feature.documents.generated.resources.feature_document_delete_confirm_body
import kpt.feature.documents.generated.resources.feature_document_delete_confirm_title
import kpt.feature.documents.generated.resources.feature_document_description
import kpt.feature.documents.generated.resources.feature_document_edit_title
import kpt.feature.documents.generated.resources.feature_document_name
import kpt.feature.documents.profile.DocumentItem
import org.jetbrains.compose.resources.stringResource

/** Delete is confirmed by name — the card never deletes on a single tap. */
@Composable
internal fun DeleteSheet(item: DocumentItem, onAction: (DocumentListAction) -> Unit) {
    ActionSheet(
        title = stringResource(Res.string.feature_document_delete_confirm_title),
        onCancel = { onAction(DocumentListAction.DismissDelete) },
        modifier = Modifier.testTag(DocumentListTestTags.DELETE_DIALOG),
        confirm = {
            Button(
                onClick = { onAction(DocumentListAction.ConfirmDelete) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KptTheme.colorScheme.error,
                    contentColor = KptTheme.colorScheme.onError,
                ),
                modifier = Modifier.fillMaxWidth().testTag(DocumentListTestTags.DELETE_CONFIRM),
            ) { Text(stringResource(Res.string.feature_document_action_delete)) }
        },
    ) {
        Text(
            stringResource(Res.string.feature_document_delete_confirm_body, item.title),
            style = KptTheme.typography.bodyMedium,
            color = KptTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Edit details: name + description, pre-filled. */
@Composable
internal fun EditSheet(item: DocumentItem, onAction: (DocumentListAction) -> Unit) {
    var name by remember(item.id) { mutableStateOf(item.document.name ?: item.title) }
    var description by remember(item.id) { mutableStateOf(item.document.description.orEmpty()) }
    ActionSheet(
        title = stringResource(Res.string.feature_document_edit_title),
        onCancel = { onAction(DocumentListAction.DismissEdit) },
        confirm = {
            Button(
                onClick = { onAction(DocumentListAction.SaveEdit(name, description)) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag(DocumentListTestTags.EDIT_SAVE),
            ) { Text(stringResource(Res.string.feature_document_action_save)) }
        },
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(Res.string.feature_document_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag(DocumentListTestTags.EDIT_NAME),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(stringResource(Res.string.feature_document_description)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Title, body, then a full-width primary action above Cancel — thumb-reachable on a phone. */
@Composable
private fun ActionSheet(
    title: String,
    onCancel: () -> Unit,
    confirm: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    body: @Composable () -> Unit,
) {
    AppBottomSheet(
        onDismiss = onCancel,
        containerColor = KptTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = KptTheme.spacing.lg)
                .padding(bottom = KptTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
        ) {
            Text(title, style = KptTheme.typography.titleLarge)
            body()
            confirm()
            OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.feature_document_action_cancel))
            }
        }
    }
}

/** In-app preview: PDFs and images through [AppDocumentViewer]; anything else says so. */
@Composable
internal fun PreviewDialog(preview: DocumentPreview, onAction: (DocumentListAction) -> Unit) {
    Dialog(
        onDismissRequest = { onAction(DocumentListAction.ClosePreview) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize().testTag(DocumentListTestTags.PREVIEW)) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = KptTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onAction(DocumentListAction.ClosePreview) }) {
                        Icon(AppIcons.Close, stringResource(Res.string.feature_document_action_close))
                    }
                    Text(
                        preview.item.title,
                        style = KptTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AppDocumentViewer(
                    bytes = preview.bytes,
                    fileName = preview.item.fileName,
                    mimeType = preview.item.document.type,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
