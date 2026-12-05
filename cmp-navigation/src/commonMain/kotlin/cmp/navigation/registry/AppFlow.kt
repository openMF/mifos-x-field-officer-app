/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.registry

import kpt.core.model.access.AppFeature
import kpt.core.model.access.FlowEntry
import kpt.core.model.access.GatedLink
import kpt.core.model.access.UserAction

/**
 * The app flow's single source of truth: every entry point the app shell wires — a tab, a link from
 * one feature to another — and the feature and action it needs, named from the Fineract permission
 * catalogue (`PermissionCatalogue`).
 *
 * A user without the permission does not see the entry: tabs are filtered by it
 * (`ForkTabRegistry.visibleTabs`), and links reach features as a [GatedLink] that a feature shows
 * only when allowed. A new feature adds its entries here first, then wires them; `AppFlowTest`
 * fails for an entry the catalogue does not define, and for a tab or link without one.
 *
 * Actions a feature performs inside its own screens (approve a loan, deposit to savings) are not
 * wired through the shell; the feature's ViewModel asks `AccessControl` with the same catalogue
 * feature and action.
 *
 * The whole flow — every field feature in the catalogue, built or not — is `feature/appflow`'s
 * All features screen: available now where the scope list says implemented, coming soon where it
 * says planned or backlog, each filtered by the user's role. Entries here are what it can open.
 */
enum class AppFlow(
    /** The feature the entry belongs to. */
    val feature: AppFeature,
    /** What the user does through it; READ for an entry that only opens a screen. */
    val action: UserAction = UserAction.READ,
) {
    /** The Clients tab. */
    CLIENTS_TAB(AppFeature.CLIENT),

    /** The Centers tab. */
    CENTERS_TAB(AppFeature.CENTER),

    /** The Groups tab. */
    GROUPS_TAB(AppFeature.GROUP),

    /** A client's profile. */
    OPEN_CLIENT(AppFeature.CLIENT),

    /** A group's detail. */
    OPEN_GROUP(AppFeature.GROUP),

    /** A center's detail. */
    OPEN_CENTER(AppFeature.CENTER),

    /** A loan account. */
    OPEN_LOAN(AppFeature.LOAN),

    /** A savings account. */
    OPEN_SAVINGS(AppFeature.SAVINGSACCOUNT),

    /** Activate a pending client. */
    ACTIVATE_CLIENT(AppFeature.CLIENT, UserAction.ACTIVATE),

    /** Activate a pending group. */
    ACTIVATE_GROUP(AppFeature.GROUP, UserAction.ACTIVATE),

    /** Activate a pending center. */
    ACTIVATE_CENTER(AppFeature.CENTER, UserAction.ACTIVATE),

    /** A new loan application (client or group). */
    NEW_LOAN(AppFeature.LOAN, UserAction.CREATE),

    /** A new savings application (client, group or center). */
    NEW_SAVINGS(AppFeature.SAVINGSACCOUNT, UserAction.CREATE),

    /** A new recurring deposit application. */
    NEW_RECURRING_DEPOSIT(AppFeature.RECURRINGDEPOSITACCOUNT, UserAction.CREATE),

    /** Repay a loan. */
    LOAN_REPAYMENT(AppFeature.LOAN, UserAction.REPAYMENT),

    /** Approve a savings application. */
    SAVINGS_APPROVAL(AppFeature.SAVINGSACCOUNT, UserAction.APPROVE),

    /** Reschedule requests of a loan. */
    LOAN_RESCHEDULES(AppFeature.RESCHEDULELOAN),

    /** A loan's charges. Fineract has no READ_LOANCHARGE: they are read with the loan. */
    LOAN_CHARGES(AppFeature.LOAN),

    /** A savings account's charges. */
    SAVINGS_CHARGES(AppFeature.SAVINGSACCOUNTCHARGE),

    /** A client's charges. */
    CLIENT_CHARGES(AppFeature.CLIENTCHARGE),

    /** Add a charge to a client. */
    ADD_CLIENT_CHARGE(AppFeature.CLIENTCHARGE, UserAction.CREATE),

    /** A record's documents. */
    DOCUMENTS(AppFeature.DOCUMENT),

    /** A record's data tables. */
    DATA_TABLES(AppFeature.DATATABLE),

    /** A loan's notes. */
    LOAN_NOTES(AppFeature.LOANNOTE),

    /** A group's notes. */
    GROUP_NOTES(AppFeature.GROUPNOTE),

    /** A client's notes. */
    CLIENT_NOTES(AppFeature.CLIENTNOTE),

    /** The report list (opened from All features; Home asks `canRunReports` for its quick action). */
    REPORTS(AppFeature.REPORT),

    /** The individual collection sheet. */
    COLLECTION_SHEET(AppFeature.COLLECTIONSHEET),
    ;

    /** The permission this entry needs. */
    val entry: FlowEntry get() = FlowEntry(feature, action)

    /** [open] gated by this entry. */
    fun <T> gate(open: T): GatedLink<T> = GatedLink(entry, open)
}
