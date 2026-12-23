/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.standinginstruction

import kotlinx.serialization.Serializable

/** Client funding or receiving a scheduled transfer. */
@Serializable
data class StandingInstructionClient(
    /** Client identifier. */
    val id: Long? = null,
    /** Client name shown in the list. */
    val displayName: String? = null,
)
