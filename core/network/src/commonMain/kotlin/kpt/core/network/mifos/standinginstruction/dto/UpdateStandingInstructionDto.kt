/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.standinginstruction.dto

import kotlinx.serialization.Serializable

/**
 * Changes supported by the standing instruction editor.
 *
 * @property amount Decimal text without currency symbols or grouping separators.
 * @property validFrom Start date formatted according to [dateFormat].
 * @property locale Locale used by Fineract to parse the submitted values.
 * @property dateFormat Pattern used for [validFrom].
 */
@Serializable
data class UpdateStandingInstructionDto(
    val amount: String? = null,
    val validFrom: String? = null,
    val locale: String? = null,
    val dateFormat: String? = null,
)
