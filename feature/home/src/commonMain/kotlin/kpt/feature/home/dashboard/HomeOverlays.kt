/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kpt.core.model.config.AppOrgLinks
import kpt.feature.home.generated.resources.Res
import kpt.feature.home.generated.resources.feature_home_d4_aa_activate_clients_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_add_note
import kpt.feature.home.generated.resources.feature_home_d4_aa_add_note_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_add_photo
import kpt.feature.home.generated.resources.feature_home_d4_aa_add_photo_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_approve_loans_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_close_client
import kpt.feature.home.generated.resources.feature_home_d4_aa_close_client_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_collection_sheet
import kpt.feature.home.generated.resources.feature_home_d4_aa_collection_sheet_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_disburse_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_edit_client
import kpt.feature.home.generated.resources.feature_home_d4_aa_edit_client_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_loan_repayment
import kpt.feature.home.generated.resources.feature_home_d4_aa_loan_repayment_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_new_client
import kpt.feature.home.generated.resources.feature_home_d4_aa_new_client_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_new_loan_application
import kpt.feature.home.generated.resources.feature_home_d4_aa_new_loan_application_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_open_recurring_deposit
import kpt.feature.home.generated.resources.feature_home_d4_aa_open_recurring_deposit_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_open_savings_account
import kpt.feature.home.generated.resources.feature_home_d4_aa_open_savings_account_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_permission_note
import kpt.feature.home.generated.resources.feature_home_d4_aa_request_re_age
import kpt.feature.home.generated.resources.feature_home_d4_aa_request_re_age_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_savings_deposit
import kpt.feature.home.generated.resources.feature_home_d4_aa_savings_deposit_d
import kpt.feature.home.generated.resources.feature_home_d4_aa_upload_document
import kpt.feature.home.generated.resources.feature_home_d4_aa_upload_document_d
import kpt.feature.home.generated.resources.feature_home_d4_act_activate_clients
import kpt.feature.home.generated.resources.feature_home_d4_act_approve_loans
import kpt.feature.home.generated.resources.feature_home_d4_act_disburse
import kpt.feature.home.generated.resources.feature_home_d4_all_actions
import kpt.feature.home.generated.resources.feature_home_d4_approve
import kpt.feature.home.generated.resources.feature_home_d4_approve_confirm_body
import kpt.feature.home.generated.resources.feature_home_d4_approve_confirm_title
import kpt.feature.home.generated.resources.feature_home_d4_cancel
import kpt.feature.home.generated.resources.feature_home_d4_close
import kpt.feature.home.generated.resources.feature_home_d4_menu_help
import kpt.feature.home.generated.resources.feature_home_d4_menu_offline_sync
import kpt.feature.home.generated.resources.feature_home_d4_menu_path_tracking
import kpt.feature.home.generated.resources.feature_home_d4_menu_profile
import kpt.feature.home.generated.resources.feature_home_d4_menu_settings
import kpt.feature.home.generated.resources.feature_home_d4_menu_sign_out
import kpt.feature.home.generated.resources.feature_home_d4_section_clients
import kpt.feature.home.generated.resources.feature_home_d4_section_collect_money
import kpt.feature.home.generated.resources.feature_home_d4_section_decide
import kpt.feature.home.generated.resources.feature_home_d4_section_loans
import kpt.feature.home.generated.resources.feature_home_d4_section_records
import kpt.feature.home.generated.resources.feature_home_d4_section_savings
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val SCRIM_ALPHA = 0.32f

/**
 * A full-window scrim that closes the overlay above it when tapped. In a focusable popup window, so it covers the
 * app shell's navigation bar as the frames do and Back closes it (device-found 2026-12-09: drawn inside Home, the
 * bar sat over the sheet).
 */
@Composable
private fun Scrim(onDismiss: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Popup(onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        ScrimBox(onDismiss, content)
    }
}

@Composable
private fun ScrimBox(onDismiss: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        content = content,
    )
}

/**
 * The avatar menu (ui.yaml#avatar_menu): `fixed top-20 right-4 w-[300px] rounded-lg bg-light-surface-container-high
 * shadow-lg` over a scrim — the user (40dp avatar, title-md name, body-sm "username · office · tenant"), then Profile ·
 * Settings · Offline & sync · Path tracking · Help, and Sign out in the error colour.
 *
 * Public (not internal) because the D8 Clients directory opens the SAME menu from its own toolbar
 * avatar — the fork seam (`cmp-navigation`) renders it over the Clients tab so every tab root reaches
 * the account menu the same way. Home remains its only in-module caller.
 */
@Composable
fun AvatarMenu(
    greeting: HomeGreeting,
    onNavigate: (HomeNavigation) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val uri = LocalUriHandler.current
    val help = AppOrgLinks["product"]
    Scrim(onDismiss) {
        Column(
            modifier = modifier
                .align(Alignment.TopEnd)
                .padding(top = 80.dp, end = 16.dp, start = 16.dp)
                .widthIn(max = 300.dp)
                .shadow(8.dp, RoundedLg)
                .clip(RoundedLg)
                .background(colors.surfaceContainerHigh)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .testTag(HomeTags.AVATAR_MENU),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Initials(greeting.initials, Modifier.size(40.dp))
                Column {
                    Text(greeting.firstName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(
                        listOf(greeting.username, greeting.officeName, greeting.tenant)
                            .filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            Column(Modifier.padding(vertical = 6.dp)) {
                MenuItem(Icons.Outlined.Person, Res.string.feature_home_d4_menu_profile) {
                    onNavigate(HomeNavigation.Profile)
                }
                MenuItem(Icons.Outlined.Settings, Res.string.feature_home_d4_menu_settings) {
                    onNavigate(HomeNavigation.Settings)
                }
                MenuItem(Icons.Outlined.CloudSync, Res.string.feature_home_d4_menu_offline_sync) {
                    onNavigate(HomeNavigation.OfflineSync)
                }
                MenuItem(Icons.Outlined.Route, Res.string.feature_home_d4_menu_path_tracking) {
                    onNavigate(HomeNavigation.PathTracking)
                }
                if (help != null) {
                    MenuItem(Icons.AutoMirrored.Outlined.HelpOutline, Res.string.feature_home_d4_menu_help) {
                        uri.openUri(help)
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            Column(Modifier.padding(vertical = 6.dp)) {
                MenuItem(
                    Icons.AutoMirrored.Outlined.Logout,
                    Res.string.feature_home_d4_menu_sign_out,
                    color = colors.error,
                ) { onNavigate(HomeNavigation.SignOut) }
            }
        }
    }
}

/** `flex items-center gap-3 min-h-[48px] px-4`, icon 22 on-surface-variant, body-lg label. */
@Composable
private fun MenuItem(icon: ImageVector, label: StringResource, color: Color? = null, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color ?: colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodyLarge
                .let { if (color != null) it.copy(fontWeight = FontWeight.Medium) else it },
            color = color ?: colors.onSurface,
        )
    }
}

/**
 * All actions (ui.yaml#all_actions_sheet, the approved "All actions" frame): a full sheet — drag handle,
 * headline-sm title and close, then the permitted actions grouped (title-sm primary section titles), each a list row
 * with a round icon, title and one-line purpose; a closing note names what the supervisor does. On wide windows the
 * same content is a 672dp (`md:max-w-2xl`) centred card.
 */
@Composable
internal fun AllActionsSheet(actions: List<AllAction>, onAction: (AllAction) -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Scrim(onDismiss) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(top = 12.dp)
                .widthIn(max = 672.dp)
                .fillMaxWidth()
                .clip(RoundedCornerTop)
                .background(colors.surface)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 40.dp)
                .testTag(HomeTags.ALL_ACTIONS),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 32.dp, height = 4.dp).clip(RoundedMd).background(colors.outlineVariant))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.feature_home_d4_all_actions),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Outlined.Close,
                        stringResource(Res.string.feature_home_d4_close),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
            actions.groupBy { it.section }.forEach { (section, items) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionTitle(
                        stringResource(section.title),
                        color = colors.primary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                    )
                    items.forEach { action -> AllActionRow(action, first = action == actions.first(), onAction) }
                }
            }
            // Only for someone who cannot approve, activate or disburse themselves.
            if (actions.none { it.section == AllActionSection.Decide }) SupervisorNote()
        }
    }
}

private val RoundedCornerTop = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

@Composable
private fun AllActionRow(action: AllAction, first: Boolean, onAction: (AllAction) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (title, description) = action.copy
    ListRow(
        icon = {
            IconTile(
                action.icon,
                if (first) colors.primaryContainer else colors.surfaceContainer,
                if (first) colors.onPrimaryContainer else colors.onSurfaceVariant,
            )
        },
        title = stringResource(title),
        meta = stringResource(description),
        onClick = { onAction(action) },
    )
}

/** `rounded-lg bg-light-surface-container-low px-4 py-3 gap-3`, info icon and body-md text. */
@Composable
private fun SupervisorNote() {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedLg).background(colors.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Info, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(
            stringResource(Res.string.feature_home_d4_aa_permission_note),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

private val AllActionSection.title: StringResource
    get() = when (this) {
        AllActionSection.CollectMoney -> Res.string.feature_home_d4_section_collect_money
        AllActionSection.Clients -> Res.string.feature_home_d4_section_clients
        AllActionSection.Loans -> Res.string.feature_home_d4_section_loans
        AllActionSection.Savings -> Res.string.feature_home_d4_section_savings
        AllActionSection.Records -> Res.string.feature_home_d4_section_records
        AllActionSection.Decide -> Res.string.feature_home_d4_section_decide
    }

private val AllAction.icon: ImageVector
    get() = when (this) {
        AllAction.COLLECTION_SHEET -> Icons.Outlined.Payments
        AllAction.LOAN_REPAYMENT -> Icons.Outlined.CurrencyRupee
        AllAction.SAVINGS_DEPOSIT -> Icons.Outlined.Savings
        AllAction.NEW_CLIENT -> Icons.Outlined.PersonAdd
        AllAction.EDIT_CLIENT -> Icons.Outlined.Edit
        AllAction.ADD_PHOTO -> Icons.Outlined.AddAPhoto
        AllAction.CLOSE_CLIENT -> Icons.Outlined.PersonOff
        AllAction.NEW_LOAN_APPLICATION -> Icons.Outlined.RequestQuote
        AllAction.REQUEST_RE_AGE -> Icons.Outlined.Restore
        AllAction.OPEN_SAVINGS_ACCOUNT -> Icons.Outlined.AccountBalanceWallet
        AllAction.OPEN_RECURRING_DEPOSIT -> Icons.Outlined.Autorenew
        AllAction.ADD_NOTE -> Icons.Outlined.EditNote
        AllAction.UPLOAD_DOCUMENT -> Icons.Outlined.UploadFile
        AllAction.APPROVE_LOANS -> Icons.Outlined.FactCheck
        AllAction.ACTIVATE_CLIENTS -> Icons.Outlined.HowToReg
        AllAction.DISBURSE -> Icons.AutoMirrored.Outlined.Send
    }

private val AllAction.copy: Pair<StringResource, StringResource>
    get() = when (this) {
        AllAction.COLLECTION_SHEET ->
            Res.string.feature_home_d4_aa_collection_sheet to Res.string.feature_home_d4_aa_collection_sheet_d
        AllAction.LOAN_REPAYMENT ->
            Res.string.feature_home_d4_aa_loan_repayment to Res.string.feature_home_d4_aa_loan_repayment_d
        AllAction.SAVINGS_DEPOSIT ->
            Res.string.feature_home_d4_aa_savings_deposit to Res.string.feature_home_d4_aa_savings_deposit_d
        AllAction.NEW_CLIENT -> Res.string.feature_home_d4_aa_new_client to Res.string.feature_home_d4_aa_new_client_d
        AllAction.EDIT_CLIENT ->
            Res.string.feature_home_d4_aa_edit_client to Res.string.feature_home_d4_aa_edit_client_d
        AllAction.ADD_PHOTO -> Res.string.feature_home_d4_aa_add_photo to Res.string.feature_home_d4_aa_add_photo_d
        AllAction.CLOSE_CLIENT ->
            Res.string.feature_home_d4_aa_close_client to Res.string.feature_home_d4_aa_close_client_d
        AllAction.NEW_LOAN_APPLICATION ->
            Res.string.feature_home_d4_aa_new_loan_application to Res.string.feature_home_d4_aa_new_loan_application_d
        AllAction.REQUEST_RE_AGE ->
            Res.string.feature_home_d4_aa_request_re_age to Res.string.feature_home_d4_aa_request_re_age_d
        AllAction.OPEN_SAVINGS_ACCOUNT ->
            Res.string.feature_home_d4_aa_open_savings_account to Res.string.feature_home_d4_aa_open_savings_account_d
        AllAction.OPEN_RECURRING_DEPOSIT ->
            Res.string.feature_home_d4_aa_open_recurring_deposit to
                Res.string.feature_home_d4_aa_open_recurring_deposit_d
        AllAction.ADD_NOTE -> Res.string.feature_home_d4_aa_add_note to Res.string.feature_home_d4_aa_add_note_d
        AllAction.UPLOAD_DOCUMENT ->
            Res.string.feature_home_d4_aa_upload_document to Res.string.feature_home_d4_aa_upload_document_d
        AllAction.APPROVE_LOANS ->
            Res.string.feature_home_d4_act_approve_loans to Res.string.feature_home_d4_aa_approve_loans_d
        AllAction.ACTIVATE_CLIENTS ->
            Res.string.feature_home_d4_act_activate_clients to Res.string.feature_home_d4_aa_activate_clients_d
        AllAction.DISBURSE -> Res.string.feature_home_d4_act_disburse to Res.string.feature_home_d4_aa_disburse_d
    }

/** Approve after a confirmation that names the item (ui.yaml#needs_your_action.item_action). */
@Composable
internal fun ApproveDialog(approval: Approval, onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.feature_home_d4_approve_confirm_title)) },
        text = {
            Text(
                stringResource(
                    Res.string.feature_home_d4_approve_confirm_body,
                    approval.title(),
                    approval.maker,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(Res.string.feature_home_d4_approve)) }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(Res.string.feature_home_d4_cancel)) }
        },
    )
}

/**
 * All actions opened from the app shell's Create (the rail and the drawer, D4) — the same sheet Home's own Create and
 * More open, listing what [kpt.core.ui.access.LocalAccess] allows.
 */
@Composable
fun AllActionsOverlay(onNavigate: (HomeNavigation) -> Unit, onDismiss: () -> Unit) {
    val access = kpt.core.ui.access.LocalAccess.current
    AllActionsSheet(
        actions = allowedActions(access),
        onAction = { action ->
            onDismiss()
            onNavigate(action.target)
        },
        onDismiss = onDismiss,
    )
}

/** Whether the shell's Create shows: the user may create something (hide, never disable). */
fun canCreate(access: kpt.core.model.access.Access): Boolean = access.canCreateAnything()
