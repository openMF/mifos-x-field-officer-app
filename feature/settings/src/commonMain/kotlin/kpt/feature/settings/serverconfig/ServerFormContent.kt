/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.settings.serverconfig

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.LocalFinanceColors
import kpt.core.model.utils.ConnectionTestResult
import kpt.core.model.utils.ServerInstance
import kpt.core.model.utils.sameServerAs
import kpt.core.ui.components.AppProgressIndicatorOverlay
import kpt.feature.settings.generated.resources.Res
import kpt.feature.settings.generated.resources.feature_settings_server_add_title
import kpt.feature.settings.generated.resources.feature_settings_server_address
import kpt.feature.settings.generated.resources.feature_settings_server_advanced
import kpt.feature.settings.generated.resources.feature_settings_server_api_path
import kpt.feature.settings.generated.resources.feature_settings_server_cancel
import kpt.feature.settings.generated.resources.feature_settings_server_cd_close
import kpt.feature.settings.generated.resources.feature_settings_server_cd_options
import kpt.feature.settings.generated.resources.feature_settings_server_delete
import kpt.feature.settings.generated.resources.feature_settings_server_edit_subtitle
import kpt.feature.settings.generated.resources.feature_settings_server_edit_subtitle_tested
import kpt.feature.settings.generated.resources.feature_settings_server_edit_title
import kpt.feature.settings.generated.resources.feature_settings_server_err_certificate
import kpt.feature.settings.generated.resources.feature_settings_server_err_duplicate
import kpt.feature.settings.generated.resources.feature_settings_server_err_not_mifos
import kpt.feature.settings.generated.resources.feature_settings_server_err_tenant
import kpt.feature.settings.generated.resources.feature_settings_server_err_unreachable
import kpt.feature.settings.generated.resources.feature_settings_server_error_address
import kpt.feature.settings.generated.resources.feature_settings_server_error_api_path
import kpt.feature.settings.generated.resources.feature_settings_server_error_name
import kpt.feature.settings.generated.resources.feature_settings_server_error_port_range
import kpt.feature.settings.generated.resources.feature_settings_server_error_tenant
import kpt.feature.settings.generated.resources.feature_settings_server_from_demo
import kpt.feature.settings.generated.resources.feature_settings_server_http_continue
import kpt.feature.settings.generated.resources.feature_settings_server_http_warning
import kpt.feature.settings.generated.resources.feature_settings_server_name
import kpt.feature.settings.generated.resources.feature_settings_server_port
import kpt.feature.settings.generated.resources.feature_settings_server_save
import kpt.feature.settings.generated.resources.feature_settings_server_tenant
import kpt.feature.settings.generated.resources.feature_settings_server_test
import kpt.feature.settings.generated.resources.feature_settings_server_test_ok
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Add / Edit server form on phones and tablets (frame 05): a full-screen sheet with close ×, the title and a Save
 * pill in its 64dp header (compact), or a 360dp side sheet over an on-surface/40 scrim with Cancel / Save under the
 * form (medium). While the connection test runs, the Mifos progress overlay covers it (NFR-PROG-01).
 */
@Composable
internal fun ServerFormSheet(
    form: ServerFormState,
    state: ServerConfigUiState,
    compact: Boolean,
    onAction: (ServerConfigAction) -> Unit,
) {
    val title = formTitle(form)
    if (compact) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .consumeTaps()
                .testTag(ServerConfigTestTags.FORM),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { onAction(ServerConfigAction.CloseForm) },
                        modifier = Modifier.offset(x = (-12).dp).testTag(ServerConfigTestTags.CANCEL),
                    ) {
                        Icon(
                            AppIcons.Close,
                            contentDescription = stringResource(Res.string.feature_settings_server_cd_close),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).offset(x = (-8).dp),
                    )
                    SaveButton(form, onAction)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(
                        horizontal = 16.dp,
                        vertical = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FormFields(form, state, onAction)
                }
            }
            if (form.testing) AppProgressIndicatorOverlay(Modifier.fillMaxSize())
        }
    } else {
        // md: M3 side sheet from the right — 360dp, square edge with a border-l outline-variant, p-6, over an
        // on-surface/30 scrim: title + close ×, the form, and Cancel / Save pinned under a hairline (frame 02 tablet).
        Scrim(onDismiss = { onAction(ServerConfigAction.CloseForm) }, alpha = SIDE_SHEET_SCRIM) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
                Row(
                    Modifier
                        .width(360.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface)
                        .consumeTaps()
                        .testTag(ServerConfigTestTags.FORM),
                ) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SideSheetBody(title, form, state, onAction)
                }
                if (form.testing) AppProgressIndicatorOverlay(Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun SideSheetBody(
    title: String,
    form: ServerFormState,
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
) {
    Column(Modifier.fillMaxHeight().padding(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onAction(ServerConfigAction.CloseForm) },
                    modifier = Modifier.offset(x = 12.dp).size(48.dp),
                ) {
                    Icon(
                        AppIcons.Close,
                        contentDescription = stringResource(Res.string.feature_settings_server_cd_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FormFields(form, state, onAction, advancedLayout = AdvancedLayout.Stacked)
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            FormActions(form, onAction, top = 0.dp)
        }
    }
}

/**
 * The form inline in the expanded detail pane. Adding (frame 05 lg:): headline-sm title, fields, Cancel / Save.
 * Editing the selected server (frame 02 wide): its name, "host · tenant x · Tested …" and a ⋮ with Delete; the test
 * result beside Test connection; Save alone at the end over a hairline.
 */
@Composable
internal fun ServerFormInline(
    form: ServerFormState,
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editing = state.own.firstOrNull { it.id == form.editingId }
    Box(modifier.testTag(ServerConfigTestTags.FORM)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (editing != null) {
                // header gap-6 above the form
                EditHeader(editing, state, onAction, Modifier.padding(bottom = 8.dp))
            } else {
                Text(
                    formTitle(form),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            FormFields(form, state, onAction, inlineTest = editing != null, messageAtField = true)
            if (editing != null) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { SaveButton(form, onAction) }
                }
            } else {
                FormActions(form, onAction)
            }
        }
        if (form.testing) AppProgressIndicatorOverlay(Modifier.matchParentSize())
    }
}

/** headline-sm name, body-md "host · tenant x · Tested …", a 48dp ⋮ at -12dp end holding Delete. */
@Composable
private fun EditHeader(
    server: ServerInstance,
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                server.name,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val tested = server.testedAtMs?.let { testedLine(it) }
            Text(
                text = if (tested != null) {
                    stringResource(
                        Res.string.feature_settings_server_edit_subtitle_tested,
                        server.config.endPoint,
                        server.config.tenant,
                        tested,
                    )
                } else {
                    stringResource(
                        Res.string.feature_settings_server_edit_subtitle,
                        server.config.endPoint,
                        server.config.tenant,
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(Modifier.offset(x = 12.dp)) {
            IconButton(onClick = { menu = true }, modifier = Modifier.testTag(ServerConfigTestTags.OWN_MENU)) {
                Icon(
                    AppIcons.MoreVert,
                    contentDescription = stringResource(Res.string.feature_settings_server_cd_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.feature_settings_server_delete)) },
                    enabled = state.canDelete(server),
                    onClick = {
                        menu = false
                        onAction(ServerConfigAction.RequestDelete(server.id))
                    },
                )
            }
        }
    }
}

@Composable
private fun formTitle(form: ServerFormState): String = stringResource(
    if (form.editingId == null) {
        Res.string.feature_settings_server_add_title
    } else {
        Res.string.feature_settings_server_edit_title
    },
)

/** Name, Server address, Tenant ID; Advanced (Port 1/3, API path 2/3); http warning; Test connection; result. */
@Composable
private fun FormFields(
    form: ServerFormState,
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    inlineTest: Boolean = false,
    messageAtField: Boolean = false,
    advancedLayout: AdvancedLayout = AdvancedLayout.Grid,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        form.fromDemo?.let { FromDemoNotice(it) }
        FormFieldList(form, state, onAction, inlineTest, messageAtField, advancedLayout)
    }
}

/** The details came from a shared demo instance: look, change what you need, save a copy of your own. */
@Composable
private fun FromDemoNotice(name: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag(ServerConfigTestTags.FROM_DEMO_NOTICE),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            AppIcons.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(Res.string.feature_settings_server_from_demo, name),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.FormFieldList(
    form: ServerFormState,
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    inlineTest: Boolean,
    messageAtField: Boolean,
    advancedLayout: AdvancedLayout,
) {
    val failures = form.failures
    val culprit = form.result?.let { failedField(it) }
    ServerField(
        value = form.name,
        onValueChange = { onAction(ServerConfigAction.FormName(it)) },
        label = Res.string.feature_settings_server_name,
        error = Res.string.feature_settings_server_error_name.takeIf {
            form.name.isNotEmpty() && ServerFormField.Name in failures
        },
        tag = ServerConfigTestTags.NAME,
        capitalization = KeyboardCapitalization.Sentences,
    )
    ServerField(
        value = form.address,
        onValueChange = { onAction(ServerConfigAction.FormAddress(it)) },
        label = Res.string.feature_settings_server_address,
        error = Res.string.feature_settings_server_error_address.takeIf {
            form.address.length > "https://".length && ServerFormField.Address in failures
        },
        tag = ServerConfigTestTags.ADDRESS,
        keyboardType = KeyboardType.Uri,
        failed = culprit == ServerFormField.Address,
    )
    if (messageAtField && culprit == ServerFormField.Address) TestFailure(form, state)
    ServerField(
        value = form.tenant,
        onValueChange = { onAction(ServerConfigAction.FormTenant(it)) },
        label = Res.string.feature_settings_server_tenant,
        error = Res.string.feature_settings_server_error_tenant.takeIf {
            form.tenant.isNotEmpty() && ServerFormField.Tenant in failures
        },
        tag = ServerConfigTestTags.TENANT,
        failed = culprit == ServerFormField.Tenant,
    )
    if (messageAtField && culprit == ServerFormField.Tenant) TestFailure(form, state)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(
            onClick = { onAction(ServerConfigAction.ToggleAdvanced) },
            modifier = Modifier.offset(x = (-12).dp).height(40.dp).testTag(ServerConfigTestTags.ADVANCED),
        ) {
            Text(
                stringResource(Res.string.feature_settings_server_advanced),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                if (form.advanced) AppIcons.ExpandLess else AppIcons.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp).size(18.dp),
            )
        }
        if (form.advanced) AdvancedFields(form, onAction, if (inlineTest) AdvancedLayout.Roomy else advancedLayout)
    }
    if (form.showsHttpWarning) HttpWarning(acknowledged = form.httpAcknowledged, onAction = onAction)
    TestSection(form, state, onAction, inlineTest, if (messageAtField) null else culprit)
}

/**
 * Test connection and its outcome. [inlineTest] (editing on wide): the pill at its own width with the pass beside it.
 * Otherwise full width, the pass or [failedAt]'s message under it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestSection(
    form: ServerFormState,
    state: ServerConfigUiState,
    onAction: (ServerConfigAction) -> Unit,
    inlineTest: Boolean,
    failedAt: ServerFormField?,
) {
    val canTest = form.copy(online = !state.isOffline).canTest
    if (inlineTest) {
        // frame 02 wide: flex-wrap items-center gap-4 pt-2 — the pill at its own width, the result beside it.
        FlowRow(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            PillButton(
                text = stringResource(Res.string.feature_settings_server_test),
                onClick = { onAction(ServerConfigAction.TestConnection) },
                enabled = canTest,
                modifier = Modifier.testTag(ServerConfigTestTags.TEST),
            )
            if (form.result == ConnectionTestResult.Ok) TestPassed(form)
        }
    } else {
        PillButton(
            text = stringResource(Res.string.feature_settings_server_test),
            onClick = { onAction(ServerConfigAction.TestConnection) },
            enabled = canTest,
            modifier = Modifier.fillMaxWidth().testTag(ServerConfigTestTags.TEST),
        )
        if (form.result == ConnectionTestResult.Ok) TestPassed(form)
        // phone / tablet (frame 07): the message under Test connection; lg: under the field (messageAtField)
        if (failedAt != null) TestFailure(form, state)
    }
}

/** How Port and API path sit under Advanced — each frame lays them out its own way. */
internal enum class AdvancedLayout {
    /** Phone and the wide Add form (frame 05): grid-cols-3 gap-3, px-3, API path body-md. */
    Grid,

    /** The tablet side sheet (frame 02 tablet): stacked full width, gap-3, px-4, API path body-md. */
    Stacked,

    /** Editing on wide (frame 02 wide): grid-cols-3 gap-4, px-4, API path body-lg. */
    Roomy,
}

/** Port and API path under Advanced, laid out per [layout]. */
@Composable
private fun AdvancedFields(form: ServerFormState, onAction: (ServerConfigAction) -> Unit, layout: AdvancedLayout) {
    val gap = if (layout == AdvancedLayout.Roomy) 16.dp else 12.dp
    val inset = if (layout == AdvancedLayout.Grid) 12.dp else 16.dp
    val pathStyle = if (layout == AdvancedLayout.Roomy) {
        MaterialTheme.typography.bodyLarge
    } else {
        MaterialTheme.typography.bodyMedium
    }
    val port: @Composable (Modifier) -> Unit = { modifier ->
        ServerField(
            value = form.port,
            onValueChange = { onAction(ServerConfigAction.FormPort(it)) },
            label = Res.string.feature_settings_server_port,
            error = Res.string.feature_settings_server_error_port_range
                .takeIf { ServerFormField.Port in form.failures },
            tag = ServerConfigTestTags.PORT,
            keyboardType = KeyboardType.Number,
            inset = inset,
            modifier = modifier,
        )
    }
    val path: @Composable (Modifier) -> Unit = { modifier ->
        ServerField(
            value = form.apiPath,
            onValueChange = { onAction(ServerConfigAction.FormApiPath(it)) },
            label = Res.string.feature_settings_server_api_path,
            error = Res.string.feature_settings_server_error_api_path
                .takeIf { ServerFormField.ApiPath in form.failures },
            tag = ServerConfigTestTags.API_PATH,
            keyboardType = KeyboardType.Uri,
            inset = inset,
            textStyle = pathStyle,
            modifier = modifier,
        )
    }
    if (layout == AdvancedLayout.Stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            port(Modifier.fillMaxWidth())
            path(Modifier.fillMaxWidth())
        }
        return
    }
    // grid-cols-3: Port one column, API path two plus the gap.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val column = (maxWidth - gap * 2) / 3
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            port(Modifier.width(column))
            path(Modifier.width(column * 2 + gap))
        }
    }
}

/** The field a failed test points at — it takes the error outline (frame 07). */
private fun failedField(result: ConnectionTestResult): ServerFormField? = when (result) {
    ConnectionTestResult.Ok -> null
    ConnectionTestResult.TenantNotFound -> ServerFormField.Tenant
    else -> ServerFormField.Address
}

/** The plain-http warning: tertiary container, with "I understand" until it is acknowledged. */
@Composable
private fun HttpWarning(acknowledged: Boolean, onAction: (ServerConfigAction) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(16.dp)
            .testTag(ServerConfigTestTags.HTTP_WARNING),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(Res.string.feature_settings_server_http_warning),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        if (!acknowledged) {
            TextButton(
                onClick = { onAction(ServerConfigAction.AcknowledgeHttp) },
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(Res.string.feature_settings_server_http_continue),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

/** check_circle (filled) 20dp + body-md medium, in money-in, under Test connection (frame 05). */
@Composable
private fun TestPassed(form: ServerFormState) {
    val config = form.testedFor ?: return
    val green = LocalFinanceColors.current.moneyPositive
    Row(
        modifier = Modifier.padding(horizontal = 4.dp).testTag(ServerConfigTestTags.TEST_OK),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(AppIcons.CheckCircle, contentDescription = null, tint = green, modifier = Modifier.size(20.dp))
        Text(
            stringResource(Res.string.feature_settings_server_test_ok, config.tenant),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = green,
        )
    }
}

/** role=alert, error-container, 12dp, p-4: the outlined error icon and what the test found (frame 07). */
@Composable
private fun TestFailure(form: ServerFormState, state: ServerConfigUiState) {
    val config = form.testedFor ?: return
    val message = when (form.result) {
        ConnectionTestResult.Unreachable -> stringResource(
            Res.string.feature_settings_server_err_unreachable,
            config.endPoint,
        )
        ConnectionTestResult.Certificate -> stringResource(Res.string.feature_settings_server_err_certificate)
        ConnectionTestResult.NotMifos -> stringResource(
            Res.string.feature_settings_server_err_not_mifos,
            config.endPoint,
        )
        ConnectionTestResult.TenantNotFound -> stringResource(
            Res.string.feature_settings_server_err_tenant,
            config.tenant,
        )
        else -> {
            val existing = (state.own + state.demo.dataOrEmpty())
                .firstOrNull { it.config.sameServerAs(config) }
                ?.name
            stringResource(Res.string.feature_settings_server_err_duplicate, existing ?: config.endPoint)
        }
    }
    Notice(
        icon = AppIcons.ErrorOutlined,
        text = message,
        container = MaterialTheme.colorScheme.errorContainer,
        content = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.testTag(ServerConfigTestTags.TEST_ERROR),
    )
}

/** md: / lg: — Cancel (text, primary) and Save (filled pill) at the end. */
@Composable
private fun FormActions(form: ServerFormState, onAction: (ServerConfigAction) -> Unit, top: Dp = 8.dp) {
    Row(
        Modifier.fillMaxWidth().padding(top = top),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = { onAction(ServerConfigAction.CloseForm) },
            modifier = Modifier.heightIn(min = 48.dp).testTag(ServerConfigTestTags.CANCEL),
        ) {
            Text(
                stringResource(Res.string.feature_settings_server_cancel),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        SaveButton(form, onAction)
    }
}

/** h-10 px-6 rounded-full primary, label-lg; M3's disabled colours until a test for these values passed. */
@Composable
private fun SaveButton(form: ServerFormState, onAction: (ServerConfigAction) -> Unit) {
    Button(
        onClick = { onAction(ServerConfigAction.SaveServer) },
        enabled = form.canSave,
        shape = CircleShape,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp),
        modifier = Modifier.height(40.dp).testTag(ServerConfigTestTags.SAVE),
    ) {
        Text(stringResource(Res.string.feature_settings_server_save), style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * The frames' outlined field without icons: h-14, rounded-xs, a 1dp outline (2dp primary focused, 2dp error invalid),
 * the label in the border, px-4 (px-3 for Port / API path) body-lg text.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: StringResource,
    error: StringResource?,
    tag: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    inset: androidx.compose.ui.unit.Dp = 16.dp,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    failed: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors()
    val isError = error != null || failed
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle.copy(
            color = MaterialTheme.colorScheme.onSurface,
            lineHeightStyle = null,
            platformStyle = null,
        ),
        cursorBrush = SolidColor(if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, capitalization = capitalization),
        interactionSource = interaction,
        modifier = modifier.heightIn(min = 56.dp).testTag(tag),
        decorationBox = { inner ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = inner,
                enabled = true,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interaction,
                isError = isError,
                label = { Text(stringResource(label)) },
                // The field a failed test points at: a filled error mark at the end (pr-3).
                trailingIcon = if (failed) {
                    { Icon(AppIcons.ErrorFilled, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                } else {
                    null
                },
                supportingText = error?.let {
                    {
                        Text(
                            stringResource(it),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                },
                colors = colors,
                contentPadding = OutlinedTextFieldDefaults.contentPadding(start = inset, end = inset),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = true,
                        isError = isError,
                        interactionSource = interaction,
                        colors = colors,
                        shape = RoundedCornerShape(4.dp),
                        focusedBorderThickness = 2.dp,
                        unfocusedBorderThickness = if (isError) 2.dp else 1.dp,
                    )
                },
            )
        },
    )
}

private fun <T> kpt.core.base.store.screen.ScreenState<List<T>>.dataOrEmpty(): List<T> =
    (this as? kpt.core.base.store.screen.ScreenState.Content<List<T>>)?.data.orEmpty()

private const val SIDE_SHEET_SCRIM = 0.3f
