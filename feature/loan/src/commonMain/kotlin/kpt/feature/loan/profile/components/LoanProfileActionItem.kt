/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.profile.components

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kpt.core.ui.generated.resources.account_details
import kpt.core.ui.generated.resources.autorenew
import kpt.core.ui.generated.resources.charges
import kpt.core.ui.generated.resources.collateral
import kpt.core.ui.generated.resources.dashboard
import kpt.core.ui.generated.resources.delete
import kpt.core.ui.generated.resources.design_services
import kpt.core.ui.generated.resources.documents
import kpt.core.ui.generated.resources.edit
import kpt.core.ui.generated.resources.more_info
import kpt.core.ui.generated.resources.notes
import kpt.core.ui.generated.resources.originators
import kpt.core.ui.generated.resources.repayment_schedule
import kpt.core.ui.generated.resources.reschedules
import kpt.core.ui.generated.resources.term_variations
import kpt.core.ui.generated.resources.transaction
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loan_more_info
import kpt.feature.loan.generated.resources.feature_loan_profile_item_account_details_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_account_details_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_charges_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_charges_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_collateral_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_collateral_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_dashboard_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_dashboard_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_delete_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_details_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_details_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_documents_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_documents_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_general_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_general_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_modify_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_more_info_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_notes_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_notes_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_originators_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_originators_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_reage_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_reage_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_repayment_schedule_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_repayment_schedule_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_reschedules_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_reschedules_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_standing_instructions_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_standing_instructions_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_term_variations_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_term_variations_title
import kpt.feature.loan.generated.resources.feature_loan_profile_item_transactions_subtitle
import kpt.feature.loan.generated.resources.feature_loan_profile_item_transactions_title
import kpt.feature.loan.generated.resources.feature_loanapp_delete
import kpt.feature.loan.generated.resources.feature_loanapp_modify_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import kpt.core.ui.generated.resources.Res as UiRes

/**
 * Ported verbatim from
 * `6b66e8a43:feature/loan/loanAccountProfile/components/LoanAccountProfileActionItem.kt` — all
 * thirteen items, same titles, subtitles and icons.
 *
 * The icons come from `core/ui`'s resources rather than this module's, exactly as the original
 * did (`UiRes.drawable.*`): they are the shared account-detail iconography that savings and
 * recurring-deposit profiles reuse when those slices land.
 */
sealed class LoanProfileActionItem(
    /** The row's title. */
    val title: StringResource,
    /** The line under the title saying what the row opens. */
    val subTitle: StringResource,
    /** The row's leading icon. */
    val icon: DrawableResource,
) {
    /** The loan's general summary. */
    data object General : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_general_title,
        subTitle = Res.string.feature_loan_profile_item_general_subtitle,
        icon = UiRes.drawable.design_services,
    )

    /**
     * Opens the fuller loan SUMMARY — the detail screen search and group-detail launched before the
     * profile became the single entry point. Kept reachable from the profile as a "Details" drill-down.
     */
    data object Details : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_details_title,
        subTitle = Res.string.feature_loan_profile_item_details_subtitle,
        icon = UiRes.drawable.account_details,
    )

    /** The loan's dashboard: balances and arrears at a glance. */
    data object Dashboard : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_dashboard_title,
        subTitle = Res.string.feature_loan_profile_item_dashboard_subtitle,
        icon = UiRes.drawable.dashboard,
    )

    /** The loan's account details and terms. */
    data object AccountDetails : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_account_details_title,
        subTitle = Res.string.feature_loan_profile_item_account_details_subtitle,
        icon = UiRes.drawable.account_details,
    )

    /** The repayment schedule. */
    data object RepaymentSchedule : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_repayment_schedule_title,
        subTitle = Res.string.feature_loan_profile_item_repayment_schedule_subtitle,
        icon = UiRes.drawable.repayment_schedule,
    )

    /** The loan's transactions. */
    data object Transactions : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_transactions_title,
        subTitle = Res.string.feature_loan_profile_item_transactions_subtitle,
        icon = UiRes.drawable.transaction,
    )

    /** The charges on the loan. */
    data object Charges : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_charges_title,
        subTitle = Res.string.feature_loan_profile_item_charges_subtitle,
        icon = UiRes.drawable.charges,
    )

    /** The loan's originators. */
    data object Originators : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_originators_title,
        subTitle = Res.string.feature_loan_profile_item_originators_subtitle,
        icon = UiRes.drawable.originators,
    )

    /** The collateral held against the loan. */
    data object Collateral : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_collateral_title,
        subTitle = Res.string.feature_loan_profile_item_collateral_subtitle,
        icon = UiRes.drawable.collateral,
    )

    /** The loan's term variations. */
    data object TermVariations : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_term_variations_title,
        subTitle = Res.string.feature_loan_profile_item_term_variations_subtitle,
        icon = UiRes.drawable.term_variations,
    )

    /** Reschedule requests on the loan. */
    data object Reschedules : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_reschedules_title,
        subTitle = Res.string.feature_loan_profile_item_reschedules_subtitle,
        icon = UiRes.drawable.reschedules,
    )

    /** Re-age an active loan's repayment schedule. */
    data object ReAge : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_reage_title,
        subTitle = Res.string.feature_loan_profile_item_reage_subtitle,
        icon = UiRes.drawable.autorenew,
    )

    /** Documents attached to the loan. */
    data object Documents : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_documents_title,
        subTitle = Res.string.feature_loan_profile_item_documents_subtitle,
        icon = UiRes.drawable.documents,
    )

    /** Notes on the loan. */
    data object Notes : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_notes_title,
        subTitle = Res.string.feature_loan_profile_item_notes_subtitle,
        icon = UiRes.drawable.notes,
    )

    /** Standing instructions that pay into the loan. */
    data object StandingInstructions : LoanProfileActionItem(
        title = Res.string.feature_loan_profile_item_standing_instructions_title,
        subTitle = Res.string.feature_loan_profile_item_standing_instructions_subtitle,
        icon = UiRes.drawable.autorenew,
    )

    /** The loan's datatables (the original's "More Loan Info"). Folded in from the loan summary. */
    data object MoreInfo : LoanProfileActionItem(
        title = Res.string.feature_loan_more_info,
        subTitle = Res.string.feature_loan_profile_item_more_info_subtitle,
        icon = UiRes.drawable.more_info,
    )

    /** Reopen the wizard to modify this pending application — shown only while Submitted & pending. */
    data object ModifyApplication : LoanProfileActionItem(
        title = Res.string.feature_loanapp_modify_title,
        subTitle = Res.string.feature_loan_profile_item_modify_subtitle,
        icon = UiRes.drawable.edit,
    )

    /** Delete this pending application — shown only while Submitted & pending. */
    data object DeleteApplication : LoanProfileActionItem(
        title = Res.string.feature_loanapp_delete,
        subTitle = Res.string.feature_loan_profile_item_delete_subtitle,
        icon = UiRes.drawable.delete,
    )
}

/** The original's list and order — all thirteen. */
internal val loanProfileActionItems: ImmutableList<LoanProfileActionItem> = persistentListOf(
    LoanProfileActionItem.General,
    // The "Details" drill-down into the fuller loan summary, folded in when the two detail screens
    // were unified onto the profile.
    LoanProfileActionItem.Details,
    LoanProfileActionItem.Dashboard,
    LoanProfileActionItem.AccountDetails,
    LoanProfileActionItem.RepaymentSchedule,
    LoanProfileActionItem.Transactions,
    LoanProfileActionItem.Charges,
    LoanProfileActionItem.Originators,
    LoanProfileActionItem.Collateral,
    LoanProfileActionItem.TermVariations,
    LoanProfileActionItem.Reschedules,
    LoanProfileActionItem.ReAge,
    LoanProfileActionItem.Documents,
    LoanProfileActionItem.Notes,
    LoanProfileActionItem.MoreInfo,
    LoanProfileActionItem.StandingInstructions,
    // The loan-application lifecycle triggers sit last and draw only for a pending application.
    LoanProfileActionItem.ModifyApplication,
    LoanProfileActionItem.DeleteApplication,
)
