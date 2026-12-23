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

/** Changes submitted when editing a standing instruction. */
data class StandingInstructionUpdate(
    /** Decimal text entered by the officer. */
    val amount: String? = null,
    /** New start date encoded with [dateFormat]. */
    val validFrom: String? = null,
    /** Locale used to parse the submitted values. */
    val locale: String? = null,
    /** Pattern used to interpret the start date. */
    val dateFormat: String? = null,
)
