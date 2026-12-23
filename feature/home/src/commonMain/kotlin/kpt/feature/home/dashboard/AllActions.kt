/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import kpt.core.model.access.Access
import kpt.core.model.access.AppFeature
import kpt.core.model.access.ProductScope
import kpt.core.model.access.ScopeStatus
import kpt.core.model.access.UserAction
import kpt.core.model.search.SearchType

/** The All actions sheet's sections, in the approved frame's order. */
enum class AllActionSection {
    /** Collection sheet, repayment, deposit. */
    CollectMoney,

    /** Create, edit, photograph or close a client. */
    Clients,

    /** Apply for a loan and what goes with one. */
    Loans,

    /** Open savings. */
    Savings,

    /** Notes and documents. */
    Records,

    /** Decisions on others' work: approve, activate, disburse — only for whoever holds those permissions. */
    Decide,
}

/**
 * Every action All actions can offer ("All actions" frame), each with the catalogue permission it needs — a user
 * sees only the ones they hold (hide, never disable) AND the product scope list says the app implements
 * ([ProductScope], the permission SoT). The frame's Pay client charge, Add collateral and Add guarantor are backlog
 * there, so they are not offered. Actions that act on a client ask which client first, through Search.
 *
 * @property section the sheet section it sits in
 * @property feature the catalogue feature it needs
 * @property action what the user does to [feature]
 */
enum class AllAction(val section: AllActionSection, val feature: AppFeature, val action: UserAction) {
    /** Today's collection sheet. */
    COLLECTION_SHEET(AllActionSection.CollectMoney, AppFeature.COLLECTIONSHEET, UserAction.READ),

    /** An individual loan payment. */
    LOAN_REPAYMENT(AllActionSection.CollectMoney, AppFeature.LOAN, UserAction.REPAYMENT),

    /** A savings deposit. */
    SAVINGS_DEPOSIT(AllActionSection.CollectMoney, AppFeature.SAVINGSACCOUNT, UserAction.DEPOSIT),

    /** A new client. */
    NEW_CLIENT(AllActionSection.Clients, AppFeature.CLIENT, UserAction.CREATE),

    /** A client's details changed. */
    EDIT_CLIENT(AllActionSection.Clients, AppFeature.CLIENT, UserAction.UPDATE),

    /** A client's photo. */
    ADD_PHOTO(AllActionSection.Clients, AppFeature.CLIENTIMAGE, UserAction.CREATE),

    /** A client closed. */
    CLOSE_CLIENT(AllActionSection.Clients, AppFeature.CLIENT, UserAction.CLOSE),

    /** A loan application. */
    NEW_LOAN_APPLICATION(AllActionSection.Loans, AppFeature.LOAN, UserAction.CREATE),

    /** A reschedule request for overdue instalments. */
    REQUEST_RE_AGE(AllActionSection.Loans, AppFeature.RESCHEDULELOAN, UserAction.CREATE),

    /** A savings account. */
    OPEN_SAVINGS_ACCOUNT(AllActionSection.Savings, AppFeature.SAVINGSACCOUNT, UserAction.CREATE),

    /** A recurring deposit. */
    OPEN_RECURRING_DEPOSIT(AllActionSection.Savings, AppFeature.RECURRINGDEPOSITACCOUNT, UserAction.CREATE),

    /** A field visit note. */
    ADD_NOTE(AllActionSection.Records, AppFeature.CLIENTNOTE, UserAction.CREATE),

    /** A scanned document. */
    UPLOAD_DOCUMENT(AllActionSection.Records, AppFeature.DOCUMENT, UserAction.CREATE),

    /** Loans waiting for approval. */
    APPROVE_LOANS(AllActionSection.Decide, AppFeature.LOAN, UserAction.APPROVE),

    /** Clients waiting for activation. */
    ACTIVATE_CLIENTS(AllActionSection.Decide, AppFeature.CLIENT, UserAction.ACTIVATE),

    /** Approved loans waiting to be disbursed. */
    DISBURSE(AllActionSection.Decide, AppFeature.LOAN, UserAction.DISBURSE),
    ;

    /** Where tapping it goes: its own screen, or Search to pick the client it acts on. */
    val target: HomeNavigation
        get() = when (this) {
            COLLECTION_SHEET -> HomeNavigation.CollectionSheet
            NEW_CLIENT -> HomeNavigation.NewClient
            APPROVE_LOANS -> HomeNavigation.LoanQueue(LOAN_SUBMITTED)
            ACTIVATE_CLIENTS -> HomeNavigation.PendingClients
            DISBURSE -> HomeNavigation.LoanQueue(LOAN_APPROVED)
            // Re-age acts on a specific loan account, so Search opens on loans; the rest of the
            // Search-bound actions act on a client (the officer finds the borrower first), so they open
            // pre-filtered to clients instead of all kinds.
            REQUEST_RE_AGE -> HomeNavigation.Search(SearchType.LOAN)
            else -> HomeNavigation.Search(SearchType.CLIENT)
        }
}

/** [AllAction]s [access] holds, in sheet order. */
fun allowedActions(access: Access): List<AllAction> = AllAction.entries.filter {
    access.isAllowed(it.feature, it.action) && ProductScope.status(it.feature, it.action) == ScopeStatus.IMPLEMENTED
}
