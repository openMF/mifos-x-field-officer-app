/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.standinginstruction.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.ui.effects.EventsEffect
import kpt.core.base.ui.screen.RefreshableScreenContent
import kpt.core.designsystem.fieldofficer.component.AppBasicDialog
import kpt.core.designsystem.fieldofficer.component.AppDatePickerTextField
import kpt.core.designsystem.fieldofficer.component.AppMenuDropDownItem
import kpt.core.designsystem.fieldofficer.component.AppOutlinedTextField
import kpt.core.designsystem.fieldofficer.component.AppScaffold
import kpt.core.designsystem.fieldofficer.component.AppTableRow
import kpt.core.designsystem.fieldofficer.component.AppTextFieldConfig
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.DesignToken
import kpt.core.model.access.AppFeature
import kpt.core.model.access.UserAction
import kpt.core.ui.access.isAllowed
import kpt.core.ui.components.AppEmptyUi
import kpt.core.ui.components.AppProgressIndicatorOverlay
import kpt.feature.standinginstruction.generated.resources.Res
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_amount
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_cancel
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_confirm
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_delete
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_delete_confirm_message
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_delete_instruction
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_edit
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_edit_instruction
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_failed
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_invalid_amount
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_invalid_date
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_no_standing_instructions_found_message
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_offline
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_ok
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_refresh
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_stale
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_standing_instructions
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_table_header_amount
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_table_header_beneficiary
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_table_header_client
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_table_header_from_account
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_table_header_instruction_id
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_table_header_to_account
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_table_header_validity
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_valid_from
import kpt.feature.standinginstruction.generated.resources.feature_standing_instructions_write_error
import kpt.feature.standinginstruction.list.StandingInstructionListState.DialogState
import kpt.feature.standinginstruction.ui.StandingInstructionUi
import kpt.feature.standinginstruction.ui.TestTags
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

@Composable
internal fun StandingInstructionListScreen(
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StandingInstructionListViewModel = koinViewModel(),
) {
    val instructions by viewModel.instructions.collectAsStateWithLifecycle()
    val ui by viewModel.stateFlow.collectAsStateWithLifecycle()

    EventsEffect(viewModel.eventFlow) { event ->
        when (event) {
            StandingInstructionListEvent.NavigateBack -> onBackPressed()
        }
    }

    StandingInstructionListContent(
        instructions = instructions,
        ui = ui,
        canEdit = isAllowed(AppFeature.STANDINGINSTRUCTION, UserAction.UPDATE),
        canDelete = isAllowed(AppFeature.STANDINGINSTRUCTION, UserAction.DELETE),
        onAction = remember(viewModel) { { viewModel.trySendAction(it) } },
        modifier = modifier,
    )
}

/** Stateless content for previews and screenshot tests. */
@Composable
internal fun StandingInstructionListContent(
    instructions: ScreenState<List<StandingInstructionUi>>,
    ui: StandingInstructionListState,
    onAction: (StandingInstructionListAction) -> Unit,
    modifier: Modifier = Modifier,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
) {
    AppScaffold(
        title = stringResource(Res.string.feature_standing_instructions_standing_instructions),
        onBackPressed = { onAction(StandingInstructionListAction.NavigateBack) },
        modifier = modifier.testTag(TestTags.StandingInstructionList.SCREEN),
        actions = {
            IconButton(
                onClick = { onAction(StandingInstructionListAction.OnRefresh) },
                modifier = Modifier.testTag(TestTags.StandingInstructionList.REFRESH),
            ) {
                Icon(
                    imageVector = AppIcons.Refresh,
                    contentDescription = stringResource(Res.string.feature_standing_instructions_refresh),
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            RefreshableScreenContent(
                state = instructions,
                onRefresh = { onAction(StandingInstructionListAction.OnRefresh) },
                modifier = Modifier.fillMaxSize().testTag(TestTags.StandingInstructionList.CONTENT),
                empty = {
                    AppEmptyUi(
                        text = stringResource(
                            Res.string.feature_standing_instructions_no_standing_instructions_found_message,
                        ),
                        icon = AppIcons.FileTask,
                        modifier = Modifier.testTag(TestTags.StandingInstructionList.EMPTY),
                    )
                },
            ) { rows, _ ->
                StandingInstructionTable(rows, ui.dialogState as? DialogState.Options, canEdit, canDelete, onAction)
            }
            StandingInstructionDialogs(ui.dialogState, onAction)
            if (ui.dialogState == DialogState.Loading) {
                AppProgressIndicatorOverlay(Modifier.fillMaxSize())
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StandingInstructionTable(
    rows: List<StandingInstructionUi>,
    options: DialogState.Options?,
    canEdit: Boolean,
    canDelete: Boolean,
    onAction: (StandingInstructionListAction) -> Unit,
) {
    val scrollState = rememberScrollState()
    val canManage = canEdit || canDelete
    val mediumWidth = DesignToken.sizes.tableCellWidthMedium
    val largeWidth = DesignToken.sizes.tableCellWidthLarge
    val widths = listOf(
        mediumWidth,
        largeWidth,
        mediumWidth,
        largeWidth,
        mediumWidth,
        mediumWidth,
        largeWidth,
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = DesignToken.padding.large)
            .testTag(TestTags.StandingInstructionList.LIST),
    ) {
        stickyHeader {
            Box(Modifier.fillMaxWidth().horizontalScroll(scrollState)) {
                StandingInstructionTableHeader(widths)
            }
        }
        items(rows, key = { it.id }) { row ->
            Box(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().horizontalScroll(scrollState)) {
                    StandingInstructionRow(row, widths) {
                        if (canManage) onAction(StandingInstructionListAction.OnRowClick(row))
                    }
                }
                DropdownMenu(
                    expanded = canManage && options?.rowData?.id == row.id,
                    onDismissRequest = { onAction(StandingInstructionListAction.DismissDialog) },
                ) {
                    if (canEdit) {
                        AppMenuDropDownItem(
                            option = stringResource(Res.string.feature_standing_instructions_edit),
                            onClick = { onAction(StandingInstructionListAction.OnEditClick(row)) },
                        )
                    }
                    if (canDelete) {
                        AppMenuDropDownItem(
                            option = stringResource(Res.string.feature_standing_instructions_delete),
                            onClick = { onAction(StandingInstructionListAction.OnDeleteClick(row)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StandingInstructionTableHeader(widths: List<Dp>) {
    val headers = listOf(
        Res.string.feature_standing_instructions_table_header_instruction_id,
        Res.string.feature_standing_instructions_table_header_client,
        Res.string.feature_standing_instructions_table_header_from_account,
        Res.string.feature_standing_instructions_table_header_beneficiary,
        Res.string.feature_standing_instructions_table_header_to_account,
        Res.string.feature_standing_instructions_table_header_amount,
        Res.string.feature_standing_instructions_table_header_validity,
    )
    AppTableRow(
        cells = headers.map { header ->
            {
                Text(
                    text = stringResource(header),
                    modifier = Modifier.padding(vertical = KptTheme.spacing.sm, horizontal = KptTheme.spacing.xs),
                    style = KptTheme.typography.titleSmall,
                    color = KptTheme.colorScheme.onPrimary,
                )
            }
        },
        widths = widths,
        backgroundColor = KptTheme.colorScheme.primary,
        modifier = Modifier.testTag(TestTags.StandingInstructionList.HEADER),
        edgeOffset = DesignToken.padding.medium,
        cornerShape = DesignToken.shapes.topMedium,
    )
}

@Composable
private fun StandingInstructionRow(row: StandingInstructionUi, widths: List<Dp>, onClick: () -> Unit) {
    val values = listOf(
        row.id.toString(),
        row.client,
        row.fromAccount,
        row.beneficiary,
        row.toAccount,
        row.amount,
        row.validity,
    )
    AppTableRow(
        cells = values.map { value ->
            {
                Text(
                    text = value,
                    modifier = Modifier.padding(vertical = KptTheme.spacing.sm, horizontal = KptTheme.spacing.xs),
                    style = KptTheme.typography.labelMedium,
                )
            }
        },
        widths = widths,
        backgroundColor = Color.Transparent,
        onClick = onClick,
        modifier = Modifier.testTag(TestTags.StandingInstructionList.row(row.id)),
        edgeOffset = DesignToken.padding.medium,
    )
}

@Composable
private fun StandingInstructionDialogs(
    dialogState: DialogState?,
    onAction: (StandingInstructionListAction) -> Unit,
) {
    when (dialogState) {
        is DialogState.Error -> {
            val dismiss = { onAction(StandingInstructionListAction.DismissDialog) }
            AlertDialog(
                onDismissRequest = dismiss,
                modifier = Modifier.testTag(TestTags.StandingInstructionList.WRITE_ERROR),
                title = { Text(stringResource(Res.string.feature_standing_instructions_write_error)) },
                text = {
                    val message = if (dialogState.offline) {
                        Res.string.feature_standing_instructions_offline
                    } else {
                        Res.string.feature_standing_instructions_failed
                    }
                    Text(dialogState.serverMessage ?: stringResource(message))
                },
                confirmButton = {
                    TextButton(onClick = dismiss) {
                        Text(stringResource(Res.string.feature_standing_instructions_ok))
                    }
                },
            )
        }

        DialogState.Stale -> {
            val dismiss = { onAction(StandingInstructionListAction.DismissDialog) }
            AlertDialog(
                onDismissRequest = dismiss,
                text = { Text(stringResource(Res.string.feature_standing_instructions_stale)) },
                confirmButton = {
                    TextButton(onClick = {
                        dismiss()
                        onAction(StandingInstructionListAction.OnRefresh)
                    }) {
                        Text(stringResource(Res.string.feature_standing_instructions_refresh))
                    }
                },
            )
        }

        is DialogState.Options -> Unit

        is DialogState.ConfirmDelete -> {
            AlertDialog(
                onDismissRequest = { onAction(StandingInstructionListAction.DismissDialog) },
                modifier = Modifier.testTag(TestTags.StandingInstructionList.DELETE_DIALOG),
                title = { Text(stringResource(Res.string.feature_standing_instructions_delete_instruction)) },
                text = { Text(stringResource(Res.string.feature_standing_instructions_delete_confirm_message)) },
                confirmButton = {
                    TextButton(onClick = { onAction(StandingInstructionListAction.OnConfirmDelete) }) {
                        Text(stringResource(Res.string.feature_standing_instructions_delete))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onAction(StandingInstructionListAction.DismissDialog) }) {
                        Text(stringResource(Res.string.feature_standing_instructions_cancel))
                    }
                },
            )
        }

        is DialogState.Edit -> {
            AppBasicDialog(
                onConfirm = { onAction(StandingInstructionListAction.OnConfirmEdit) },
                onDismissRequest = { onAction(StandingInstructionListAction.DismissDialog) },
                confirmText = stringResource(Res.string.feature_standing_instructions_confirm),
                dismissText = stringResource(Res.string.feature_standing_instructions_cancel),
                isConfirmEnabled = dialogState.canSubmit,
                title = stringResource(Res.string.feature_standing_instructions_edit_instruction),
                content = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        if (dialogState.isDatePickerShown) {
                            InstructionDatePicker(dialogState.validFrom, onAction)
                        }

                        AppOutlinedTextField(
                            value = dialogState.amount,
                            onValueChange = {
                                onAction(StandingInstructionListAction.OnEditFieldChanged(EditField.AMOUNT, it))
                            },
                            label = stringResource(Res.string.feature_standing_instructions_amount),
                            config = AppTextFieldConfig(
                                isError = dialogState.amountError,
                                errorText = if (dialogState.amountError) {
                                    stringResource(Res.string.feature_standing_instructions_invalid_amount)
                                } else {
                                    null
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                ),
                            ),
                        )

                        Spacer(modifier = Modifier.height(DesignToken.padding.medium))

                        AppDatePickerTextField(
                            value = dialogState.validFrom,
                            label = stringResource(Res.string.feature_standing_instructions_valid_from),
                            errorMessage = if (dialogState.dateError) {
                                stringResource(Res.string.feature_standing_instructions_invalid_date)
                            } else {
                                null
                            },
                            openDatePicker = { onAction(StandingInstructionListAction.OnToggleDatePicker(true)) },
                        )
                    }
                },
            )
        }
        DialogState.Loading, null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstructionDatePicker(value: String, onAction: (StandingInstructionListAction) -> Unit) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.Formats.ISO.parseOrNull(value)
            ?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds(),
    )
    val dismiss = { onAction(StandingInstructionListAction.OnToggleDatePicker(false)) }
    DatePickerDialog(
        onDismissRequest = dismiss,
        confirmButton = {
            TextButton(
                enabled = picker.selectedDateMillis != null,
                onClick = {
                    picker.selectedDateMillis?.let { millis ->
                        val date = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
                        onAction(
                            StandingInstructionListAction.OnEditFieldChanged(EditField.VALID_FROM, date.toString()),
                        )
                    }
                    dismiss()
                },
            ) { Text(stringResource(Res.string.feature_standing_instructions_ok)) }
        },
        dismissButton = {
            TextButton(onClick = dismiss) { Text(stringResource(Res.string.feature_standing_instructions_cancel)) }
        },
    ) {
        DatePicker(state = picker)
    }
}
