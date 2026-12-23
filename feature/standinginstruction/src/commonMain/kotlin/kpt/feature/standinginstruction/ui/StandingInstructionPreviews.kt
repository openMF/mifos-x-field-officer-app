/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.standinginstruction.ui

import androidx.compose.runtime.Composable
import kpt.core.base.store.freshness.FreshnessSignal
import kpt.core.base.store.screen.ScreenState
import kpt.core.designsystem.theme.KptTheme
import kpt.feature.standinginstruction.list.StandingInstructionListContent
import kpt.feature.standinginstruction.list.StandingInstructionListState
import org.jetbrains.compose.ui.tooling.preview.Preview

internal fun previewStandingInstruction(
    id: Int = 1,
    // i18n:skip — preview fixture
    client: String = "John Doe",
    amount: String = "INR 1,500.00",
) = StandingInstructionUi(
    id = id,
    client = client,
    fromAccount = "000001462",
    // i18n:skip — preview fixture
    beneficiary = "Alex Smith",
    toAccount = "000001520",
    amount = amount,
    validity = "19 December 2026",
    rawAmount = 1500.0,
    rawValidFrom = "2026-12-19",
)

private val previewRows = listOf(
    previewStandingInstruction(),
    previewStandingInstruction(id = 2).copy(
        fromAccount = "00000146200001234567",
        toAccount = "00000152000007654321",
    ),
    previewStandingInstruction(id = 3, amount = "--").copy(
        beneficiary = "--",
        validity = "--",
        rawAmount = null,
        rawValidFrom = null,
    ),
)

@Preview
@Composable
internal fun StandingInstructionListContentPreview() {
    KptTheme {
        StandingInstructionListContent(
            instructions = ScreenState.Content(previewRows),
            ui = StandingInstructionListState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
internal fun StandingInstructionListContentEmptyPreview() {
    KptTheme {
        StandingInstructionListContent(
            instructions = ScreenState.Empty,
            ui = StandingInstructionListState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
internal fun StandingInstructionListLoadingPreview() {
    KptTheme {
        StandingInstructionListContent(
            instructions = ScreenState.Loading,
            ui = StandingInstructionListState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
internal fun StandingInstructionListErrorPreview() {
    KptTheme {
        StandingInstructionListContent(
            // i18n:skip — simulated server response
            instructions = ScreenState.Error(IllegalStateException("Unable to load standing instructions")),
            ui = StandingInstructionListState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
internal fun StandingInstructionListRefreshingPreview() {
    KptTheme {
        StandingInstructionListContent(
            instructions = ScreenState.Content(
                data = previewRows,
                freshnessSignal = FreshnessSignal.initial().copy(isRefreshing = true),
            ),
            ui = StandingInstructionListState(),
            onAction = {},
        )
    }
}
