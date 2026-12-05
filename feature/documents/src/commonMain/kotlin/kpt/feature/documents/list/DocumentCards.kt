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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.icon.AppIcons
import kpt.feature.documents.generated.resources.Res
import kpt.feature.documents.generated.resources.feature_document_action_delete
import kpt.feature.documents.generated.resources.feature_document_action_download
import kpt.feature.documents.generated.resources.feature_document_action_edit
import kpt.feature.documents.generated.resources.feature_document_action_more
import kpt.feature.documents.generated.resources.feature_document_action_replace
import kpt.feature.documents.generated.resources.feature_document_action_view
import kpt.feature.documents.generated.resources.feature_document_saved_badge
import kpt.feature.documents.generated.resources.feature_document_upload_hint
import kpt.feature.documents.generated.resources.feature_document_upload_title
import kpt.feature.documents.profile.DocumentCategory
import kpt.feature.documents.profile.DocumentItem
import org.jetbrains.compose.resources.stringResource

/** What a card may offer; an action the user cannot perform is absent, not disabled. */
internal data class CardActions(
    val canView: Boolean,
    val canEdit: Boolean,
    val canDelete: Boolean,
    val isSaved: Boolean,
    val isBusy: Boolean,
)

/**
 * What the signed-in user may do with documents (DOCUMENT CREATE / UPDATE / DELETE). Combined with
 * being online: an action needs both, and one the user may not take is absent, not disabled.
 */
internal data class DocumentPermissions(
    val canUpload: Boolean,
    val canEdit: Boolean,
    val canDelete: Boolean,
) {
    /** Constants. */
    companion object {
        /** Everything allowed — the default for previews and tests outside the app shell. */
        val ALL = DocumentPermissions(canUpload = true, canEdit = true, canDelete = true)
    }
}

/** Everything a card needs besides its document — grouped so the composables stay readable. */
internal class CardCallbacks(
    val onAction: (DocumentListAction) -> Unit,
    val onReplace: (DocumentItem) -> Unit,
)

/**
 * Readable document card (grid view) — converted from the Stitch content render
 * (`mockups/documents/stitch/02-documents-content`): number + type badges, title, category,
 * start-truncated file name + size, then View / Download and the More menu. No delete icon on the face.
 */
@Composable
internal fun DocumentCard(
    item: DocumentItem,
    actions: CardActions,
    menuOpen: Boolean,
    callbacks: CardCallbacks,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier = modifier.testTag(DocumentListTestTags.CARD)) {
        Column(
            modifier = Modifier.padding(
                start = KptTheme.spacing.md,
                end = KptTheme.spacing.md,
                top = KptTheme.spacing.md,
            ),
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                item.number?.let { NumberBadge(it) }
                if (actions.isSaved) {
                    Spacer(Modifier.size(KptTheme.spacing.xs))
                    SavedBadge()
                }
                Spacer(Modifier.weight(1f))
                TypeBadge(item.fileType)
            }
            Text(
                text = item.title,
                style = KptTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            item.category?.let { CategoryTag(it) }
            FileNameLine(item)
            HorizontalDivider(color = KptTheme.colorScheme.outlineVariant)
            CardActionRow(item, actions, menuOpen, callbacks)
        }
    }
}

/** Compact one-line row (list view) — same actions, less chrome. */
@Composable
internal fun DocumentRow(
    item: DocumentItem,
    actions: CardActions,
    menuOpen: Boolean,
    callbacks: CardCallbacks,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(enabled = actions.canView && !actions.isBusy) {
                callbacks.onAction(DocumentListAction.View(item))
            }
            .testTag(DocumentListTestTags.CARD)
            .padding(horizontal = KptTheme.spacing.md, vertical = KptTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
    ) {
        item.number?.let { NumberBadge(it) }
        Column(Modifier.weight(1f)) {
            Text(item.title, style = KptTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            FileNameLine(item)
        }
        TypeBadge(item.fileType)
        IconButton(
            onClick = { callbacks.onAction(DocumentListAction.Download(item)) },
            enabled = actions.canView && !actions.isBusy,
            modifier = Modifier.testTag(DocumentListTestTags.DOWNLOAD),
        ) {
            Icon(AppIcons.CloudDownload, stringResource(Res.string.feature_document_action_download))
        }
        MoreMenu(item, actions, menuOpen, callbacks)
    }
}

@Composable
private fun CardActionRow(item: DocumentItem, actions: CardActions, menuOpen: Boolean, callbacks: CardCallbacks) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(
            onClick = { callbacks.onAction(DocumentListAction.View(item)) },
            enabled = actions.canView && !actions.isBusy,
            modifier = Modifier.testTag(DocumentListTestTags.VIEW),
        ) {
            Icon(AppIcons.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(KptTheme.spacing.xs))
            Text(stringResource(Res.string.feature_document_action_view))
        }
        TextButton(
            onClick = { callbacks.onAction(DocumentListAction.Download(item)) },
            enabled = actions.canView && !actions.isBusy,
            modifier = Modifier.testTag(DocumentListTestTags.DOWNLOAD),
        ) {
            Icon(AppIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(KptTheme.spacing.xs))
            Text(stringResource(Res.string.feature_document_action_download))
        }
        Spacer(Modifier.weight(1f))
        MoreMenu(item, actions, menuOpen, callbacks)
    }
}

@Composable
private fun MoreMenu(item: DocumentItem, actions: CardActions, menuOpen: Boolean, callbacks: CardCallbacks) {
    if (!actions.canEdit && !actions.canDelete) return
    Box {
        IconButton(
            onClick = { callbacks.onAction(DocumentListAction.OpenMenu(item.id)) },
            enabled = !actions.isBusy,
            modifier = Modifier.testTag(DocumentListTestTags.MORE),
        ) {
            Icon(AppIcons.MoreVert, contentDescription = stringResource(Res.string.feature_document_action_more))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { callbacks.onAction(DocumentListAction.CloseMenu) }) {
            if (actions.canEdit) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.feature_document_action_edit)) },
                    leadingIcon = { Icon(AppIcons.Edit, contentDescription = null) },
                    onClick = { callbacks.onAction(DocumentListAction.RequestEdit(item)) },
                    modifier = Modifier.testTag(DocumentListTestTags.EDIT),
                )
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.feature_document_action_replace)) },
                    leadingIcon = { Icon(AppIcons.FileUpload, contentDescription = null) },
                    onClick = { callbacks.onReplace(item) },
                    modifier = Modifier.testTag(DocumentListTestTags.REPLACE),
                )
            }
            if (actions.canDelete) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(Res.string.feature_document_action_delete),
                            color = KptTheme.colorScheme.error,
                        )
                    },
                    leadingIcon = {
                        Icon(AppIcons.OutlinedDelete, contentDescription = null, tint = KptTheme.colorScheme.error)
                    },
                    onClick = { callbacks.onAction(DocumentListAction.RequestDelete(item)) },
                    modifier = Modifier.testTag(DocumentListTestTags.DELETE),
                )
            }
        }
    }
}

/** The dashed "Upload documents" tile — the last grid item, and the empty state's action. */
@Composable
internal fun UploadTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.feature_document_upload_title)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp)
            .clip(KptTheme.shapes.medium)
            .border(BorderStroke(1.5.dp, KptTheme.colorScheme.outlineVariant), KptTheme.shapes.medium)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .testTag(DocumentListTestTags.UPLOAD)
            .padding(KptTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.xs, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).background(KptTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(AppIcons.Upload, contentDescription = null, tint = KptTheme.colorScheme.primary)
        }
        Text(label, style = KptTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            stringResource(Res.string.feature_document_upload_hint),
            style = KptTheme.typography.bodySmall,
            color = KptTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NumberBadge(number: String) = Pill(
    text = number,
    container = KptTheme.colorScheme.primaryContainer,
    content = KptTheme.colorScheme.onPrimaryContainer,
)

@Composable
private fun TypeBadge(type: String) {
    val isPdf = type == "PDF"
    Pill(
        text = type,
        container = if (isPdf) KptTheme.colorScheme.errorContainer else KptTheme.colorScheme.surfaceVariant,
        content = if (isPdf) KptTheme.colorScheme.onErrorContainer else KptTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SavedBadge() = Pill(
    text = stringResource(Res.string.feature_document_saved_badge),
    container = KptTheme.colorScheme.secondaryContainer,
    content = KptTheme.colorScheme.onSecondaryContainer,
)

@Composable
private fun Pill(text: String, container: Color, content: Color) {
    Text(
        text = text,
        style = KptTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = content,
        modifier = Modifier
            .clip(KptTheme.shapes.small)
            .background(container)
            .padding(horizontal = KptTheme.spacing.sm, vertical = 2.dp),
    )
}

/** Coloured dot + name: a category is never shown by colour alone. */
@Composable
internal fun CategoryTag(category: DocumentCategory) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CategoryDot(category.slot)
        Spacer(Modifier.size(6.dp))
        Text(category.name, style = KptTheme.typography.bodySmall, color = KptTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun CategoryDot(slot: Int) {
    Box(Modifier.size(8.dp).clip(CircleShape).background(categoryColor(slot)))
}

/** One theme role per category slot, so the palette follows the brand and dark mode. */
@Composable
internal fun categoryColor(slot: Int): Color = with(KptTheme.colorScheme) {
    listOf(primary, secondary, tertiary, error, onTertiaryContainer, onSecondaryContainer, outline)
        .getOrElse(slot) { outline }
}

/** Original file name, small monospace, truncated from the START so the meaningful end stays. */
@Composable
private fun FileNameLine(item: DocumentItem) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StartEllipsisText(
            text = item.fileName,
            style = KptTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                color = KptTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = formatSize(item.sizeBytes),
            style = KptTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = KptTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * One line truncated from the START to the width actually available, so the meaningful tail
 * ("…-18-CONTRATO_CREDITO_FIRMADO.pdf") stays readable. `TextOverflow.StartEllipsis` is not honoured
 * by every renderer (desktop draws an END ellipsis), so the visible suffix is measured instead.
 */
@Composable
private fun StartEllipsisText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val maxWidth = constraints.maxWidth
        val shown = remember(text, maxWidth, style) {
            fun fits(candidate: String) =
                measurer.measure(candidate, style, maxLines = 1, softWrap = false).size.width <= maxWidth
            if (fits(text)) {
                text
            } else {
                longestFittingSuffix(text.length) { n -> fits("…" + text.takeLast(n)) }
                    .let { "…" + text.takeLast(it) }
            }
        }
        Text(shown, style = style, maxLines = 1, softWrap = false)
    }
}

/** Largest `n` in `0..length` for which [fits] holds, assuming fits is monotone (shorter always fits). */
internal fun longestFittingSuffix(length: Int, fits: (Int) -> Boolean): Int {
    var low = 0
    var high = length
    while (low < high) {
        val mid = (low + high + 1) / 2
        if (fits(mid)) low = mid else high = mid - 1
    }
    return low
}

/** Bytes → "471 KB" / "1.2 MB"; empty when Fineract reports no size. */
internal fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> ""
    bytes < KB -> "$bytes B"
    bytes < MB -> "${bytes / KB} KB"
    else -> "${(bytes * 10 / MB) / 10.0} MB"
}

private const val KB = 1024L
private const val MB = 1024L * 1024L
