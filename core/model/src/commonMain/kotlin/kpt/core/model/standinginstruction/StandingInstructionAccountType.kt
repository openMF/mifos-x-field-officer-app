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

/** Account type IDs used by Fineract's standing instruction filters. */
enum class StandingInstructionAccountType(
    /** Numeric value sent as the source account type. */
    val id: Int,
) {
    /** Loan account filter. */
    LOAN(1),

    /** Savings account filter. */
    SAVINGS(2),
}
