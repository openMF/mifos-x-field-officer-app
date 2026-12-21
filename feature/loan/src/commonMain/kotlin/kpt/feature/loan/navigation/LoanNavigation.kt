/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.navigation

import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.navOptions
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.base.ui.nav.popBackStackSafely
import kpt.core.common.utils.Constants
import kpt.core.model.access.AppFeature
import kpt.core.model.access.FlowEntry
import kpt.core.model.access.GatedLink
import kpt.core.model.access.UserAction
import kpt.core.model.objects.charge.ChargeResource
import kpt.core.ui.access.LocalAccess
import kpt.feature.loan.approval.LoanApprovalScreen
import kpt.feature.loan.disbursement.LoanDisbursementScreen
import kpt.feature.loan.grouploan.GroupLoanApplicationScreen
import kpt.feature.loan.loanapplication.LoanApplicationScreen
import kpt.feature.loan.profile.LoanPrimaryAction
import kpt.feature.loan.profile.LoanProfileScreen
import kpt.feature.loan.profile.components.LoanProfileActionItem
import kpt.feature.loan.recoverguarantees.LoanRecoverGuaranteesScreen
import kpt.feature.loan.repayment.LoanRepaymentScreen
import kpt.feature.loan.rescheduleform.LoanRescheduleFormScreen
import kpt.feature.loan.reschedules.LoanReschedulesScreen
import kpt.feature.loan.schedule.LoanScheduleScreen
import kpt.feature.loan.summary.LoanSummaryAct
import kpt.feature.loan.summary.LoanSummaryMenuItem
import kpt.feature.loan.summary.LoanSummaryScreen
import kpt.feature.loan.transactions.LoanTransactionsScreen
import kpt.feature.loan.transfer.LoanTransferScreen

/**
 * A loan account's profile. `loanId` is required — the original's route defaulted it, so a missing
 * argument produced a screen that asked Fineract for loan `-1`.
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanProfileRoute(val loanId: Int)

/**
 * The repayment schedule and the transaction history.
 *
 * Both carry only `loanId`: they are projections of the SAME `loans/{id}?associations=all` read the
 * profile already cached, so there is nothing else to pass. The original's routes called these
 * `loanAccountNumber`, which they never were — the value was always the loan's primary key.
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanScheduleRoute(val loanId: Int)

/**
 * A loan's transactions.
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanTransactionsRoute(val loanId: Int)

/**
 * Approve a pending loan.
 *
 * `loanId` only. The original route carried the whole `LoanWithAssociations` JSON-encoded through
 * the back stack — see [kpt.feature.loan.approval.LoanApprovalViewModel]'s header for the three
 * things that broke.
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanApprovalRoute(val loanId: Int)

/**
 * Record a repayment.
 *
 * `loanId` only, where the original's route carried five fields — client name, account number,
 * product name and arrears alongside the id — and branched in the ViewModel's `init` on whether
 * `loanAccountNumber` was empty to decide whether to fetch them. Two call sites existed, one
 * passing the whole loan and one passing just the id, so the screen had two header-population
 * paths. Reading them from the cached loan removes both.
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanRepaymentRoute(val loanId: Int)

/**
 * A loan account's fuller SUMMARY — the detail screen search and group detail launched before the
 * profile became the single entry point. Reached now from the profile's "Details" row as a
 * drill-down into the full figure cards, summary table and the loan's own overflow menu.
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanSummaryRoute(val loanId: Int)

/**
 * Disburse an approved loan.
 *
 * Reached only from the SUMMARY — `waitingForDisbursal` is one of the two states the loan profile
 * collapses into "Unknown", so the profile never offers this action.
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanDisbursementRoute(val loanId: Int)

/**
 * Transfer funds out of a loan.
 *
 * `loanId` only, where the original's route carried FIVE fields — client id, office id, account
 * number, currency and account id — each snapshotted by the caller from the loan it had just
 * rendered. The transfer screen reads the loan itself; see
 * [kpt.feature.loan.transfer.LoanTransferViewModel].
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanTransferRoute(val loanId: Int)

/**
 * Every reschedule proposed on a loan, with approve and reject.
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanReschedulesRoute(val loanId: Int)

/** Opens loan [loanId]'s reschedules — where they are proposed, approved and rejected. */
fun NavController.navigateToLoanReschedules(loanId: Int) = navigate(LoanReschedulesRoute(loanId))

/**
 * Propose a reschedule. Reached from the reschedules list's "+".
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanRescheduleFormRoute(val loanId: Int)

/**
 * Recover unpaid balances from an active loan's guarantors.
 *
 * @property loanId the Fineract loan id
 */
@Serializable
data class LoanRecoverGuaranteesRoute(val loanId: Int)

/** Opens the recover-from-guarantor screen for loan [loanId]. */
fun NavController.navigateToLoanRecoverGuarantees(loanId: Int) =
    navigate(LoanRecoverGuaranteesRoute(loanId))

/**
 * The loan-application LIFECYCLE wizard. Reached from the client's loan-accounts list "add account"
 * affordance. Create a NEW application for a client, or — with a [loanId] — modify a
 * Submitted-&-pending one. The modify/delete entry points are permission-gated GatedLinks on the
 * loan-detail; this route opens the wizard they lead to.
 *
 * @property clientId the client applying
 * @property loanId the pending application being modified, or -1 to create a new one
 */
@Serializable
data class LoanApplicationRoute(
    val clientId: Int = NO_LOAN_ID,
    val loanId: Int = NO_LOAN_ID,
    /** Open straight on the delete confirm (the loan-detail "Delete application" trigger). */
    val startDelete: Boolean = false,
)

/** The [LoanApplicationRoute] id sentinel meaning "unknown / create" — the ViewModel resolves it. */
const val NO_LOAN_ID: Int = -1

/**
 * Opens the loan-application wizard. For CREATE pass [clientId]; for MODIFY/DELETE of a pending
 * application pass [loanId] (the ViewModel reads the client from the loan itself) and, for delete,
 * [startDelete].
 */
fun NavController.navigateToLoanApplication(
    clientId: Int = NO_LOAN_ID,
    loanId: Int = NO_LOAN_ID,
    startDelete: Boolean = false,
    navOptions: NavOptions? = null,
) = navigate(LoanApplicationRoute(clientId, loanId, startDelete), navOptions)

/**
 * Apply for a GROUP loan. Reached from group detail's overflow menu — the original's
 * `addGroupLoanAccount`.
 *
 * Keyed on `groupId`, not `loanId`: this is the one route in this file that CREATES a loan rather
 * than opening one. It lives in `feature/loan` because the form is loan-shaped (product template,
 * terms, amortization) and `feature/groups` would otherwise need every loan model and store.
 *
 * @property groupId the group applying
 */
@Serializable
data class GroupLoanApplicationRoute(val groupId: Int)

/** Opens the group-loan application for group [groupId]. */
fun NavController.navigateToGroupLoanApplication(groupId: Int, navOptions: NavOptions? = null) =
    navigate(GroupLoanApplicationRoute(groupId), navOptions)

/** Opens loan [loanId]'s profile. */
fun NavController.navigateToLoanProfile(loanId: Int, navOptions: NavOptions? = null) =
    navigate(LoanProfileRoute(loanId), navOptions)

/** Opens loan [loanId]'s fuller summary — the profile's "Details" drill-down. */
fun NavController.navigateToLoanSummary(loanId: Int, navOptions: NavOptions? = null) =
    navigate(LoanSummaryRoute(loanId), navOptions)

/**
 * Record a repayment, reached directly rather than through a loan detail screen.
 *
 * The client's loan-accounts list offers "Make Repayment" on an ACTIVE account's action menu, as
 * the original did (`clientLoanAccountsDestination(navigateToMakeRepayment = …)`), so the officer
 * can take a payment without opening the loan first.
 */
fun NavController.navigateToLoanRepayment(loanId: Int, navOptions: NavOptions? = null) =
    navigate(LoanRepaymentRoute(loanId), navOptions)

/**
 * Where the loan screens lead outside this feature — the generic per-entity modules. A feature never
 * depends on another, so these are callbacks; `ForkFeatureRegistry` fills each with the owning
 * feature's `navigateTo…` of the same shape.
 *
 * @property openCharges opens the charges of an entity (`resource`, `resourceId`)
 * @property openDocumentList opens an entity's documents (`entityType`, `entityId`)
 * @property openDataTableList opens an entity's datatables (`appTable`, `entityId`)
 * @property openNotes opens an entity's notes (`resourceType`, `resourceId`)
 */
data class LoanLinks(
    val openCharges: GatedLink<(resource: ChargeResource, resourceId: Int) -> Unit>,
    val openDocumentList: GatedLink<(entityType: String, entityId: Int) -> Unit>,
    val openDataTableList: GatedLink<(appTable: String, entityId: Int) -> Unit>,
    val openNotes: GatedLink<(resourceType: String, resourceId: Int) -> Unit>,
)

/**
 * Registered ONCE, by `ForkFeatureRegistry` with [LoanLinks] — the client's loan list and group detail
 * both open it. Not `@FeatureDestination`, because it opens charges, documents, datatables and notes.
 */
fun NavGraphBuilder.loanDestinations(navController: NavController, links: LoanLinks) {
    composableWithPushTransitions<LoanProfileRoute> {
        val access = LocalAccess.current
        LoanProfileScreen(
            onBackPressed = navController::popBackStackSafely,
            onDetail = { item, loanId -> navController.navigateToProfileDetail(item, loanId, links) },
            // Only the rows whose destination exists are drawn. The other eleven arrive with the
            // rest of S4; until then they are ABSENT rather than tappable-and-dead.
            // ...and of those, only the ones the signed-in user may open or do.
            availableDetails = remember(access) { PORTED_DETAILS.filter { access.isAllowed(it.entry(links)) } },
            onPrimaryAction = navController::navigateToProfilePrimaryAction,
            availableActions = remember(access) {
                PORTED_ACTIONS.filterTo(mutableSetOf()) { access.isAllowed(it.entry) }
            },
            // The account-details screen is the rest of S4; the card is not clickable until then.
            onAccountDetails = null,
            onRecoverGuarantees = navController::navigateToLoanRecoverGuarantees,
            recoverGuaranteesAvailable = remember(access) {
                access.isAllowed(FlowEntry(AppFeature.LOAN, UserAction.RECOVERGUARANTEES))
            },
        )
    }

    composableWithPushTransitions<LoanRecoverGuaranteesRoute> {
        LoanRecoverGuaranteesScreen(onBackPressed = navController::popBackStackSafely)
    }

    composableWithPushTransitions<LoanScheduleRoute> {
        LoanScheduleScreen(onBackPressed = navController::popBackStackSafely)
    }

    composableWithPushTransitions<LoanTransactionsRoute> {
        LoanTransactionsScreen(onBackPressed = navController::popBackStackSafely)
    }

    composableWithPushTransitions<LoanApprovalRoute> {
        LoanApprovalScreen(onBackPressed = navController::popBackStackSafely)
    }

    composableWithPushTransitions<LoanRepaymentRoute> {
        LoanRepaymentScreen(onBackPressed = navController::popBackStackSafely)
    }

    composableWithPushTransitions<LoanDisbursementRoute> {
        LoanDisbursementScreen(onBackPressed = navController::popBackStackSafely)
    }

    composableWithPushTransitions<LoanTransferRoute> {
        LoanTransferScreen(onBackPressed = navController::popBackStackSafely)
    }

    composableWithPushTransitions<LoanReschedulesRoute> {
        LoanReschedulesScreen(
            onBackPressed = navController::popBackStackSafely,
            onPropose = { loanId -> navController.navigate(LoanRescheduleFormRoute(loanId)) },
        )
    }

    composableWithPushTransitions<LoanRescheduleFormRoute> {
        LoanRescheduleFormScreen(onBackPressed = navController::popBackStackSafely)
    }

    composableWithPushTransitions<GroupLoanApplicationRoute> {
        GroupLoanApplicationScreen(onBackPressed = navController::popBackStackSafely)
    }

    composableWithPushTransitions<LoanApplicationRoute> {
        LoanApplicationScreen(
            onBackPressed = navController::popBackStackSafely,
            // "View application" opens the just-created/modified loan, replacing the wizard so Back
            // from the profile returns to the loan list rather than the (spent) result screen.
            onViewLoan = { loanId ->
                navController.navigateToLoanProfile(
                    loanId = loanId,
                    navOptions = navOptions { popUpTo<LoanApplicationRoute> { inclusive = true } },
                )
            },
        )
    }

    composableWithPushTransitions<LoanSummaryRoute> {
        val access = LocalAccess.current
        LoanSummaryScreen(
            onBackPressed = navController::popBackStackSafely,
            onMenuItem = { item, loanId -> navController.navigateToSummaryMenuItem(item, loanId, links) },
            availableMenuItems = remember(access) { SUMMARY_MENU_ITEMS.filter { access.isAllowed(it.entry(links)) } },
            onAction = navController::navigateToSummaryAction,
            availableActions = remember(access) {
                SUMMARY_ACTIONS.filterTo(mutableSetOf()) { access.isAllowed(it.entry) }
            },
        )
    }
}

private fun NavController.navigateToProfileDetail(item: LoanProfileActionItem, loanId: Int, links: LoanLinks) {
    when (item) {
        // The "Details" drill-down into the fuller loan summary.
        LoanProfileActionItem.Details ->
            navigateToLoanSummary(loanId)
        LoanProfileActionItem.RepaymentSchedule ->
            navigate(LoanScheduleRoute(loanId))
        LoanProfileActionItem.Transactions ->
            navigate(LoanTransactionsRoute(loanId))
        // The ONE charge module, scoped to this loan — list, add, edit, delete.
        LoanProfileActionItem.Charges ->
            links.openCharges.open(ChargeResource.LOAN, loanId)
        LoanProfileActionItem.Reschedules ->
            navigate(LoanReschedulesRoute(loanId))
        // The GENERIC document list, which is entity-agnostic and already ported —
        // the original passed `Constants.ENTITY_TYPE_LOANS` to the same screen.
        LoanProfileActionItem.Documents ->
            links.openDocumentList.open(Constants.ENTITY_TYPE_LOANS, loanId)
        // The original's `navigateToNotes(loanId)` — the generic note module, owner `loans`.
        LoanProfileActionItem.Notes ->
            links.openNotes.open(Constants.ENTITY_TYPE_LOANS, loanId)
        // Folded in from the loan summary: the loan's datatables ("More Loan Info").
        LoanProfileActionItem.MoreInfo ->
            links.openDataTableList.open(Constants.DATA_TABLE_NAME_LOANS, loanId)
        // The loan-application lifecycle triggers — reopen the wizard pre-filled for this pending
        // application (the ViewModel reads the client from the loan); delete opens on the confirm.
        LoanProfileActionItem.ModifyApplication ->
            navigateToLoanApplication(loanId = loanId)
        LoanProfileActionItem.DeleteApplication ->
            navigateToLoanApplication(loanId = loanId, startDelete = true)
        // Unreachable: only the items in `PORTED_DETAILS` are drawn as rows.
        else -> Unit
    }
}

private fun NavController.navigateToProfilePrimaryAction(action: LoanPrimaryAction, loanId: Int) {
    when (action) {
        LoanPrimaryAction.Approve -> navigate(LoanApprovalRoute(loanId))
        LoanPrimaryAction.Repayment -> navigate(LoanRepaymentRoute(loanId))
        LoanPrimaryAction.Transfer -> navigate(LoanTransferRoute(loanId))
        LoanPrimaryAction.Disburse -> navigate(LoanDisbursementRoute(loanId))
    }
}

private fun NavController.navigateToSummaryMenuItem(item: LoanSummaryMenuItem, loanId: Int, links: LoanLinks) {
    when (item) {
        LoanSummaryMenuItem.Transactions ->
            navigate(LoanTransactionsRoute(loanId))
        LoanSummaryMenuItem.RepaymentSchedule ->
            navigate(LoanScheduleRoute(loanId))
        LoanSummaryMenuItem.Charges ->
            links.openCharges.open(ChargeResource.LOAN, loanId)
        LoanSummaryMenuItem.Documents ->
            links.openDocumentList.open(Constants.ENTITY_TYPE_LOANS, loanId)
        // The loan's datatables — the original's "More Loan Info" (`DATA_TABLE_NAME_LOANS`).
        LoanSummaryMenuItem.MoreInfo ->
            links.openDataTableList.open(Constants.DATA_TABLE_NAME_LOANS, loanId)
        // Reopen the wizard pre-filled for this pending application (the ViewModel reads the client
        // from the loan); delete opens straight on the confirm.
        LoanSummaryMenuItem.ModifyApplication ->
            navigateToLoanApplication(loanId = loanId)
        LoanSummaryMenuItem.DeleteApplication ->
            navigateToLoanApplication(loanId = loanId, startDelete = true)
    }
}

private fun NavController.navigateToSummaryAction(action: LoanSummaryAct, loanId: Int) {
    when (action) {
        LoanSummaryAct.Approve -> navigate(LoanApprovalRoute(loanId))
        LoanSummaryAct.MakeRepayment -> navigate(LoanRepaymentRoute(loanId))
        LoanSummaryAct.Disburse -> navigate(LoanDisbursementRoute(loanId))
        LoanSummaryAct.Transfer -> navigate(LoanTransferRoute(loanId))
    }
}

/**
 * The detail rows that have somewhere to go, in the profile's declared order.
 *
 * This list IS the gate — the profile draws exactly these. Porting a detail screen means adding
 * its route above and its item here; nothing else in the profile changes.
 */
private val PORTED_DETAILS = listOf(
    // The "Details" drill-down into the fuller loan summary.
    LoanProfileActionItem.Details,
    LoanProfileActionItem.RepaymentSchedule,
    LoanProfileActionItem.Transactions,
    LoanProfileActionItem.Charges,
    LoanProfileActionItem.Reschedules,
    LoanProfileActionItem.Documents,
    LoanProfileActionItem.Notes,
    // Folded in from the loan summary when the two screens were unified onto the profile.
    LoanProfileActionItem.MoreInfo,
    LoanProfileActionItem.ModifyApplication,
    LoanProfileActionItem.DeleteApplication,
)

/**
 * The primary-button actions that have somewhere to go. Approve landed in S4b, Repayment in S4c.
 *
 * Repayment is the one that matters most: ACTIVE is the common loan status, so this is the button
 * a field officer presses on nearly every visit.
 */
private val PORTED_ACTIONS = setOf(
    LoanPrimaryAction.Approve,
    LoanPrimaryAction.Repayment,
    LoanPrimaryAction.Transfer,
    // Folded in with the summary — the profile now offers Disburse for an awaiting-disbursal loan.
    LoanPrimaryAction.Disburse,
)

/** The summary's overflow entries that have somewhere to go, in the original's order. */
private val SUMMARY_MENU_ITEMS = listOf(
    LoanSummaryMenuItem.MoreInfo,
    LoanSummaryMenuItem.Transactions,
    LoanSummaryMenuItem.RepaymentSchedule,
    LoanSummaryMenuItem.Charges,
    LoanSummaryMenuItem.Documents,
    LoanSummaryMenuItem.ModifyApplication,
    LoanSummaryMenuItem.DeleteApplication,
)

/** The summary's primary actions that have somewhere to go. */
private val SUMMARY_ACTIONS = setOf(
    LoanSummaryAct.Approve,
    LoanSummaryAct.MakeRepayment,
    LoanSummaryAct.Disburse,
    LoanSummaryAct.Transfer,
)

// ── Access ───────────────────────────────────────────────────────────────────────────────────────
// What each row and button needs. A row that opens another feature needs what its link needs
// (`AppFlow`, through [LoanLinks]); the rest are this feature's own catalogue actions.

private fun LoanProfileActionItem.entry(links: LoanLinks): FlowEntry = when (this) {
    LoanProfileActionItem.Charges -> links.openCharges.entry
    LoanProfileActionItem.Documents -> links.openDocumentList.entry
    LoanProfileActionItem.Notes -> links.openNotes.entry
    LoanProfileActionItem.MoreInfo -> links.openDataTableList.entry
    LoanProfileActionItem.Reschedules -> FlowEntry(AppFeature.RESCHEDULELOAN)
    // The loan-application lifecycle triggers (the pending-status gate is applied in the screen).
    LoanProfileActionItem.ModifyApplication -> FlowEntry(AppFeature.LOAN, UserAction.UPDATE)
    LoanProfileActionItem.DeleteApplication -> FlowEntry(AppFeature.LOAN, UserAction.DELETE)
    else -> FlowEntry(AppFeature.LOAN)
}

private val LoanPrimaryAction.entry: FlowEntry
    get() = when (this) {
        LoanPrimaryAction.Approve -> FlowEntry(AppFeature.LOAN, UserAction.APPROVE)
        LoanPrimaryAction.Repayment -> FlowEntry(AppFeature.LOAN, UserAction.REPAYMENT)
        LoanPrimaryAction.Disburse -> FlowEntry(AppFeature.LOAN, UserAction.DISBURSE)
        // An overpaid loan's credit is moved to another account: an account transfer.
        LoanPrimaryAction.Transfer -> FlowEntry(AppFeature.ACCOUNTTRANSFER, UserAction.CREATE)
    }

private fun LoanSummaryMenuItem.entry(links: LoanLinks): FlowEntry = when (this) {
    LoanSummaryMenuItem.Charges -> links.openCharges.entry
    LoanSummaryMenuItem.Documents -> links.openDocumentList.entry
    LoanSummaryMenuItem.MoreInfo -> links.openDataTableList.entry
    LoanSummaryMenuItem.Transactions, LoanSummaryMenuItem.RepaymentSchedule -> FlowEntry(AppFeature.LOAN)
    // The loan-application lifecycle triggers (the pending-status gate is applied in the screen).
    LoanSummaryMenuItem.ModifyApplication -> FlowEntry(AppFeature.LOAN, UserAction.UPDATE)
    LoanSummaryMenuItem.DeleteApplication -> FlowEntry(AppFeature.LOAN, UserAction.DELETE)
}

private val LoanSummaryAct.entry: FlowEntry
    get() = when (this) {
        LoanSummaryAct.Approve -> FlowEntry(AppFeature.LOAN, UserAction.APPROVE)
        LoanSummaryAct.MakeRepayment -> FlowEntry(AppFeature.LOAN, UserAction.REPAYMENT)
        LoanSummaryAct.Disburse -> FlowEntry(AppFeature.LOAN, UserAction.DISBURSE)
        LoanSummaryAct.Transfer -> FlowEntry(AppFeature.ACCOUNTTRANSFER, UserAction.CREATE)
    }
