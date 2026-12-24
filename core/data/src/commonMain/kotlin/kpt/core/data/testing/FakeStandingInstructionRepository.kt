/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(kpt.core.base.store.screen.ExperimentalScreenDataStreamTestingApi::class)

package kpt.core.data.testing

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kpt.core.base.store.screen.ScreenState
import kpt.core.base.store.screen.screenDataStreamForTesting
import kpt.core.data.standinginstruction.StandingInstructionRepository
import kpt.core.model.standinginstruction.StandingInstruction
import kpt.core.model.standinginstruction.StandingInstructionAccountType

/** Lets ViewModel tests control the list state and observe account and refresh requests. */
@ExperimentalDataTestingApi
class FakeStandingInstructionRepository(
    initial: ScreenState<List<StandingInstruction>> = ScreenState.Loading,
) : StandingInstructionRepository {
    /** Screen state emitted to collectors. */
    val instructions = MutableStateFlow(initial)

    /** Refresh requests received from the screen. */
    val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    /** List subscriptions in request order. */
    val streamRequests = mutableListOf<StreamRequest>()

    /** Account filters passed to one list subscription. */
    data class StreamRequest(
        /** Client whose instructions are requested. */
        val clientId: Long,
        /** Source account identifier, omitted for a client-wide list. */
        val accountId: Long?,
        /** Portfolio type of the source account. */
        val accountType: StandingInstructionAccountType?,
    )

    override fun instructionsStream(
        clientId: Long,
        accountId: Long?,
        accountType: StandingInstructionAccountType?,
        scope: CoroutineScope,
    ) = screenDataStreamForTesting(
        state = instructions,
        refreshTrigger = refreshes,
    ).also {
        streamRequests += StreamRequest(
            clientId = clientId,
            accountId = accountId,
            accountType = accountType,
        )
    }
}
