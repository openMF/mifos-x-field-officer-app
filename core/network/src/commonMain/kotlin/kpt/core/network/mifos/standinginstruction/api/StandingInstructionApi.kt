/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.standinginstruction.api

import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.PUT
import de.jensklingenberg.ktorfit.http.Path
import de.jensklingenberg.ktorfit.http.Query
import kpt.core.base.network.annotation.ApiBinding
import kpt.core.model.objects.clients.Page
import kpt.core.network.mifos.standinginstruction.dto.StandingInstructionDto
import kpt.core.network.mifos.standinginstruction.dto.UpdateStandingInstructionDto

/** Fineract endpoints for standing instructions. */
@ApiBinding("mifos")
interface StandingInstructionApi {
    /**
     * Lists instructions originating from the client. Supply both account filters to narrow
     * the results to a loan (type 1) or savings account (type 2), or omit both for the client list.
     */
    @GET("standinginstructions")
    suspend fun getStandingInstructions(
        @Query("clientId") clientId: Long,
        @Query("clientName") clientName: String? = null,
        @Query("fromAccountId") fromAccountId: Long?,
        @Query("fromAccountType") fromAccountType: Int?,
        @Query("locale") locale: String = "en",
        @Query("dateFormat") dateFormat: String = "dd MMMM yyyy",
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
    ): Page<StandingInstructionDto>

    /** Updates the instruction identified by [standingInstructionId]. */
    @PUT("standinginstructions/{standingInstructionId}")
    suspend fun updateStandingInstruction(
        @Path("standingInstructionId") standingInstructionId: Long,
        @Body payload: UpdateStandingInstructionDto,
        @Query("command") command: String = "update",
    )

    /** Deletes the instruction using Fineract's PUT command. */
    @PUT("standinginstructions/{standingInstructionId}")
    suspend fun deleteStandingInstruction(
        @Path("standingInstructionId") standingInstructionId: Long,
        @Query("command") command: String = "delete",
    )
}
