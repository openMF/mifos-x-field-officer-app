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

/** Source or destination account of a scheduled transfer. */
@Serializable
data class StandingInstructionAccount(
    /** Internal account identifier. */
    val id: Long? = null,
    /** Display number including leading zeroes. */
    val accountNo: String? = null,
    /** Name of the account product. */
    val productName: String? = null,
)
