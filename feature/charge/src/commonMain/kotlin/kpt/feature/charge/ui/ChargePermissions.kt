/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.charge.ui

import kpt.core.model.access.AppFeature
import kpt.core.model.access.FlowEntry
import kpt.core.model.access.UserAction
import kpt.core.model.objects.charge.ChargeResource

/** The permissions behind a charge list's add, edit and delete. [update] is null where Fineract has no edit. */
internal data class ChargePermissions(
    val create: FlowEntry,
    val update: FlowEntry?,
    val delete: FlowEntry,
)

/** Fineract keeps a separate permission set per owner: CLIENTCHARGE, LOANCHARGE, SAVINGSACCOUNTCHARGE. */
internal fun ChargeResource.permissions(): ChargePermissions = when (this) {
    // `clients/{id}/charges/{chargeId}` has no PUT, so a client charge is never edited.
    ChargeResource.CLIENT -> ChargePermissions(
        create = FlowEntry(AppFeature.CLIENTCHARGE, UserAction.CREATE),
        update = null,
        delete = FlowEntry(AppFeature.CLIENTCHARGE, UserAction.DELETE),
    )
    ChargeResource.LOAN -> ChargePermissions(
        create = FlowEntry(AppFeature.LOANCHARGE, UserAction.CREATE),
        update = FlowEntry(AppFeature.LOANCHARGE, UserAction.UPDATE),
        delete = FlowEntry(AppFeature.LOANCHARGE, UserAction.DELETE),
    )
    ChargeResource.SAVINGS -> ChargePermissions(
        create = FlowEntry(AppFeature.SAVINGSACCOUNTCHARGE, UserAction.CREATE),
        update = FlowEntry(AppFeature.SAVINGSACCOUNTCHARGE, UserAction.UPDATE),
        delete = FlowEntry(AppFeature.SAVINGSACCOUNTCHARGE, UserAction.DELETE),
    )
}
