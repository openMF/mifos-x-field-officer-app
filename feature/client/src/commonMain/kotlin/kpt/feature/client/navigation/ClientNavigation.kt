/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.client.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navigation
import androidx.navigation.toRoute
import co.touchlab.kermit.Logger
import kotlinx.serialization.Serializable
import kpt.core.base.ui.nav.composableWithPushTransitions
import kpt.core.base.ui.nav.composableWithStayTransitions
import kpt.core.base.ui.nav.popBackStackSafely
import kpt.core.common.utils.Constants
import kpt.core.model.access.AppFeature
import kpt.core.model.access.GatedLink
import kpt.core.model.access.UserAction
import kpt.core.model.objects.charge.ChargeResource
import kpt.core.model.objects.searchrecord.GenericSearchRecord
import kpt.core.model.objects.searchrecord.RecordType
import kpt.core.ui.access.ifAllowed
import kpt.core.ui.access.isAllowed
import kpt.feature.client.addaddress.ClientAddAddressScreen
import kpt.feature.client.addidentifier.ClientAddIdentifierScreen
import kpt.feature.client.address.ClientAddressScreen
import kpt.feature.client.applynew.ClientApplyNewScreen
import kpt.feature.client.closure.ClientClosureScreen
import kpt.feature.client.collateral.ClientCollateralScreen
import kpt.feature.client.collateraldetails.ClientCollateralDetailsScreen
import kpt.feature.client.createnew.CreateNewClientScreen
import kpt.feature.client.defaultaccount.ClientDefaultAccountScreen
import kpt.feature.client.depositaccounts.ClientDepositAccountsScreen
import kpt.feature.client.depositaccounts.DepositAccountKind
import kpt.feature.client.details.ClientDetailsScreen
import kpt.feature.client.directory.ClientDirectoryScreen
import kpt.feature.client.directory.DirectoryTab
import kpt.feature.client.documentpreview.ClientDocumentPreviewScreen
import kpt.feature.client.documentpreview.NO_DOCUMENT_ID
import kpt.feature.client.editdetails.ClientEditDetailsScreen
import kpt.feature.client.editprofile.ClientEditProfileScreen
import kpt.feature.client.fixeddepositapplication.FixedDepositApplicationScreen
import kpt.feature.client.general.ClientGeneralScreen
import kpt.feature.client.identifiers.ClientIdentifiersScreen
import kpt.feature.client.loanaccounts.ClientLoanAccountsScreen
import kpt.feature.client.profile.ClientProfileScreen
import kpt.feature.client.shareaccounts.ClientShareAccountsScreen
import kpt.feature.client.shareapplication.ShareApplicationScreen
import kpt.feature.client.signature.ClientSignatureScreen
import kpt.feature.client.staff.ClientStaffScreen
import kpt.feature.client.transfer.ClientTransferScreen

/** The tab's graph. Mirrors `HomeDestination` — the tab points at the graph, not at a screen. */
@Serializable
data object ClientDestination

/** The client list inside the client graph (its start destination). */
@Serializable
data object ClientListRoute

/**
 * The client PROFILE — what tapping a client in the list opens.
 *
 * Named for the original's `ClientProfileRoute`, which is what `clientListScreenRoute(onClientSelect
 * = navController::navigateToClientProfileRoute)` pointed at. An earlier pass of this port called it
 * `ClientDetailRoute` and pointed it at a rebuilt screen; the original's `clientDetails` (884 lines)
 * is a SEPARATE, legacy destination the list never opened.
 *
 * `clientId` is a type-safe route argument, not a SavedStateHandle default.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientProfileRoute(val clientId: Int)

/**
 * Assign a loan officer to a client.
 *
 * `clientId`, not the original's bare `id: Int = -1`. The default existed because the original read
 * the route through `savedStateHandle.toRoute<ClientStaffRoute>()` and needed a value when the key
 * was absent — a screen reachable with id `-1` that would then ask Fineract for client -1. A
 * type-safe route with no default makes the caller supply it.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientStaffRoute(val clientId: Int)

/**
 * Close a client. Same `clientId`-without-a-default reasoning as [ClientStaffRoute].
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientClosureRoute(val clientId: Int)

/**
 * Propose transferring a client to another office.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientTransferRoute(val clientId: Int)

/**
 * Pledge collateral against a client.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientCollateralRoute(val clientId: Int)

/**
 * The client's GENERAL view — performance history + linked-account actions. Reached from the
 * profile's "General" row, and where the client's accounts actually live.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientGeneralRoute(val clientId: Int)

/**
 * The client's identity documents. Reached from the profile's "Identifiers" row.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientIdentifiersRoute(val clientId: Int)

/**
 * "Apply for a new account" — the client-side chooser.
 *
 * `clientId` only. The original's route also carried `status` and `accountNo`; the status is read
 * from the client instead (a nav-arg status is a snapshot that goes stale — see
 * `ClientApplyNewViewModel`).
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientApplyNewRoute(val clientId: Int)

/**
 * The client's DETAIL fields + its eight actions — what the profile's ProfileCard taps through to.
 *
 * Named for the original's `clientDetailsProfile`. Not to be confused with the original's separate
 * legacy `clientDetails` screen, which nothing navigates to (see [ClientProfileRoute]).
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientDetailsRoute(val clientId: Int)

/**
 * The client's postal addresses. Reached from the profile's "Address" row.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientAddressRoute(val clientId: Int)

/**
 * The collateral a client has already PLEDGED — read-only. Reached from client-general's
 * "Collateral Data" row.
 *
 * Distinct from [ClientCollateralRoute], which is the ADD form reached from client details'
 * "Create Collateral". An earlier pass pointed General's row at the form; the original points it
 * here.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientCollateralDetailsRoute(val clientId: Int)

/**
 * The client's LOAN ACCOUNTS list.
 *
 * In the original this is the only caller of the loan account PROFILE
 * (`clientLoanAccountsDestination(navigateToViewAccount = navigateToLoanAccountProfileScreen)`),
 * which is why it is ported here rather than later: `feature/loan`'s profile had no caller at all
 * until S4d wired search to the loan SUMMARY, and this is its own path in. See the spec's
 * "Verify the PATH into the screen" rule.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientLoanAccountsRoute(val clientId: Int)

/**
 * A client's deposit accounts of ONE kind — savings, fixed deposit or recurring deposit.
 *
 * [kind] is a [DepositAccountKind] name. The original had three separate routes over three
 * near-identical screens reading the same list; see [ClientDepositAccountsViewModel] for why they
 * collapsed into one parameterised destination.
 *
 * @property clientId the Fineract client id
 * @property kind the `DepositAccountKind` name to list
 */
@Serializable
data class ClientDepositAccountsRoute(val clientId: Int, val kind: String)

/**
 * Create a new client. Takes NO arguments — the form reads the tenant template itself.
 *
 * The original had this screen with no caller at all; the ported client list already carried a
 * null-gated create FAB waiting for it, so the port is what makes it reachable.
 */
@Serializable
data object CreateNewClientRoute

/**
 * Edit a client's details. Same `clientId`-without-a-default reasoning as [ClientStaffRoute].
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientEditDetailsRoute(val clientId: Int)

/**
 * The client's profile PHOTO. Reached from client details' "Update Photo".
 *
 * Carries `clientName` + `accountNo` for the same reason [ClientSignatureRoute] does: the screen
 * shows them in its header and has no client read of its own.
 */
@Serializable
data class ClientEditProfileRoute(
    /** The Fineract client id. */
    val clientId: Int,
    /** The client's display name, shown in the header. */
    val clientName: String,
    /** The client's account number, shown in the header. */
    val accountNo: String,
)

/**
 * Nominate a client's default savings account. Same no-default reasoning as [ClientStaffRoute].
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientDefaultAccountRoute(val clientId: Int)

/**
 * Add a postal address to a client. Reached from the client address screen's "+".
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientAddAddressRoute(val clientId: Int)

/**
 * Add an identity document to a client. Reached from the client identifiers screen's "+".
 *
 * `clientId` is a Long here because the identifier commands and the template store are keyed by
 * Long, unlike every other client route.
 *
 * @property clientId the Fineract client id, as a Long like the identifier commands
 */
@Serializable
data class ClientAddIdentifierRoute(val clientId: Long)

/**
 * A client's SHARE accounts. Reached from client-general's "Share Accounts" row.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ClientShareAccountsRoute(val clientId: Int)

/**
 * Open a SHARE account. Reached from the apply-new chooser and from the share-accounts list.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class ShareApplicationRoute(val clientId: Int)

/**
 * Open a FIXED DEPOSIT account. Reached from the apply-new chooser and from the deposit-accounts
 * list when it is showing the FIXED kind.
 *
 * @property clientId the Fineract client id
 */
@Serializable
data class FixedDepositApplicationRoute(val clientId: Int)

/**
 * The client's signature. Reached from client details' "Update Signature".
 *
 * Carries `clientName` + `accountNo` because the screen shows them in its header and has no
 * client read of its own — it reads the DOCUMENT list. The original threaded the same two values
 * through its route for the same reason.
 */
@Serializable
data class ClientSignatureRoute(
    /** The Fineract client id. */
    val clientId: Int,
    /** The client's display name, shown in the header. */
    val clientName: String,
    /** The client's account number, shown in the header. */
    val accountNo: String,
)

/**
 * One saved document, shown in the app. Reached from the documents list's "View" (by
 * [documentId]) and the identifiers list's "View document" (by [matchKey] / [matchPrefix], because
 * an identifier does not know its document's id — see `findIdentifierDocument`).
 */
@Serializable
data class ClientDocumentPreviewRoute(
    /** The Fineract entity the document is attached to (`clients`, `loans`, …). */
    val entityType: String,
    /** The id of that entity. */
    val entityId: Int,
    /** The title shown above the document. */
    val title: String,
    /** The document to show, or `NO_DOCUMENT_ID` to find it by key. */
    val documentId: Int = NO_DOCUMENT_ID,
    /** The identifier key the document's name must equal. */
    val matchKey: String = "",
    /** The prefix the document's name must start with. */
    val matchPrefix: String = "",
)

/**
 * Where the client screens lead outside this feature. A feature never depends on another, so these are
 * callbacks; `ForkFeatureRegistry` fills each with the owning feature's `navigateTo…` of the same shape.
 *
 * @property openClientNotes opens a client's notes
 * @property openGroup opens a group's details
 * @property openCenter opens a centre's details
 * @property openCharges opens the charges of an entity (`resource`, `resourceId`)
 * @property openAddCharge opens the add-charge form for an entity (`resource`, `resourceId`)
 * @property openSearchRecord opens the record search for one record type
 * @property openNewLoanApplication opens a new individual loan application for a client
 * @property openSavingsApplication opens a savings application (`ownerId`, `isGroup`)
 * @property openRecurringDepositApplication opens a recurring-deposit application for a client
 * @property activateClient opens the activation form for a client
 * @property openLoanProfile opens a loan's profile
 * @property openLoanRepayment opens a loan's repayment form
 * @property openSavingsSummary opens a savings account's summary (`accountId`, deposit-type endpoint)
 * @property openSavingsApproval opens the approval of a savings account
 */
data class ClientLinks(
    val openClientNotes: GatedLink<(clientId: Int) -> Unit>,
    val openGroup: GatedLink<(groupId: Int) -> Unit>,
    val openCenter: GatedLink<(centerId: Int) -> Unit>,
    val openCharges: GatedLink<(resource: ChargeResource, resourceId: Int) -> Unit>,
    val openAddCharge: GatedLink<(resource: ChargeResource, resourceId: Int) -> Unit>,
    val openSearchRecord: (type: RecordType) -> Unit,
    val openNewLoanApplication: GatedLink<(clientId: Int) -> Unit>,
    val openSavingsApplication: GatedLink<(ownerId: Int, isGroup: Boolean) -> Unit>,
    val openRecurringDepositApplication: GatedLink<(clientId: Int) -> Unit>,
    val activateClient: GatedLink<(clientId: Int) -> Unit>,
    val openLoanProfile: GatedLink<(loanId: Int) -> Unit>,
    val openLoanRepayment: GatedLink<(loanId: Int) -> Unit>,
    val openSavingsSummary: GatedLink<(accountId: Int, accountType: String) -> Unit>,
    val openSavingsApproval: GatedLink<(accountId: Int) -> Unit>,
    /** The shared documents screen (feature/documents) — the same one loans, savings and groups open. */
    val openDocumentList: GatedLink<(entityType: String, entityId: Int) -> Unit>,
)

/**
 * The client list — a TOP-LEVEL destination on the authenticated graph. Not `@FeatureDestination`:
 * client screens open loans, savings, charges, notes, groups and record search, so
 * `ForkFeatureRegistry` registers this graph with [ClientLinks].
 *
 * The original registered ~38 client destinations through one `clientNavGraph`. Those arrive with
 * their screens across S3a–S3d; nested drill-downs stay nested and are NOT annotated — only
 * top-level entries are (spec §4).
 *
 * Create-client does not exist yet, so it is passed as `null` rather than as an empty lambda — the
 * screen then omits the FAB entirely instead of drawing one that does nothing. S3c supplies it.
 */
fun NavGraphBuilder.clientListDestination(
    navController: NavController,
    links: ClientLinks,
    onOpenSearch: (DirectoryTab) -> Unit,
) {
    composableWithStayTransitions<ClientListRoute> {
        val canCreate = isAllowed(AppFeature.CLIENT, UserAction.CREATE)
        // The Clients tab root is the D8 directory (Clients · Groups · Centres). A client row opens the
        // profile; a group or centre row opens its detail (null when the officer may not — no dead tap).
        ClientDirectoryScreen(
            onClientClick = navController::navigateToClientProfile,
            onOpenSearch = onOpenSearch,
            onGroupClick = links.openGroup.ifAllowed(),
            onCenterClick = links.openCenter.ifAllowed(),
            onCreateClient = { navController.navigateToCreateNewClient() }.takeIf { canCreate },
        )
    }

    // Nested drill-down: registered inside the feature graph and deliberately NOT annotated. Only
    // TOP-LEVEL entries carry @FeatureDestination (spec §4) — annotating this one would register the
    // profile screen as its own root entry.
    composableWithPushTransitions<ClientProfileRoute> {
        val openDocumentList = links.openDocumentList.ifAllowed()
        val canReadIdentifiers = isAllowed(AppFeature.CLIENTIDENTIFIER, UserAction.READ)
        val canReadAddresses = isAllowed(AppFeature.ADDRESS, UserAction.READ)
        ClientProfileScreen(
            onNavigateBack = navController::popBackStackSafely,
            onNavigateToClientDetails = navController::navigateToClientDetails,
            // Live as of S3b/S5. The rest are null, so their ROWS are not drawn at all rather than
            // drawn inert (RULE-IMPL-DEAD-CLICKABLE-001).
            onNotes = links.openClientNotes.ifAllowed(),
            onIdentifiers = { id: Int -> navController.navigateToClientIdentifiers(id) }.takeIf { canReadIdentifiers },
            onDocuments = openDocumentList?.let { open -> { open(Constants.ENTITY_TYPE_CLIENTS, it) } },
            onViewAddress = { id: Int -> navController.navigateToClientAddress(id) }.takeIf { canReadAddresses },
            onViewAssociatedAccounts = navController::navigateToClientGeneral,
            // Blocked on Google Maps — see `client-pinpoint-blocked-on-maps-key`.
            onPinpointLocation = null,
            // The original's `navigateToGroupDetails` — group detail (feature/groups) has landed.
            onNavigateToGroupDetails = links.openGroup.ifAllowed(),
        )
    }

    // Assign staff. Nested drill-down — NOT annotated: only TOP-LEVEL entries carry
    // @FeatureDestination (spec §4), and annotating this would register it as its own root entry.
    composableWithPushTransitions<ClientStaffRoute> {
        ClientStaffScreen(
            onNavigateBack = navController::popBackStackSafely,
            // The original navigated FORWARD to client detail on success, which re-pushed detail on
            // top of the detail the officer came FROM. Popping returns to the live detail screen,
            // which re-reads the client and shows the new officer.
            onNavigateNext = { navController.popBackStackSafely() },
        )
    }

    // Close a client. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientClosureRoute> {
        ClientClosureScreen(
            onNavigateBack = navController::popBackStackSafely,
            // On success the client is CLOSED, so returning to its detail screen is right: the
            // detail re-reads and shows the closed status. The original navigated to the client
            // list instead, which discarded the back stack the officer came through.
            onNavigateNext = { navController.popBackStackSafely() },
        )
    }

    // Propose transfer. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientTransferRoute> {
        ClientTransferScreen(
            onNavigateBack = navController::popBackStackSafely,
            onNavigateNext = { navController.popBackStackSafely() },
        )
    }

    // Add collateral. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientCollateralRoute> {
        ClientCollateralScreen(
            onNavigateBack = navController::popBackStackSafely,
            onNavigateNext = { navController.popBackStackSafely() },
        )
    }

    clientDrillDownDestinations(navController, links)
    clientAccountDestinations(navController, links)
    clientFormDestinations(navController)
}

private fun NavGraphBuilder.clientDrillDownDestinations(navController: NavController, links: ClientLinks) {
    // The client's general view. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientGeneralRoute> {
        val openCharges = links.openCharges.ifAllowed()
        val canReadCollateral = isAllowed(AppFeature.CLIENT_COLLATERAL_PRODUCT, UserAction.READ)
        val canReadLoans = isAllowed(AppFeature.LOAN, UserAction.READ)
        val canReadSavings = isAllowed(AppFeature.SAVINGSACCOUNT, UserAction.READ)
        val canReadFixed = isAllowed(AppFeature.FIXEDDEPOSITACCOUNT, UserAction.READ)
        val canReadRecurring = isAllowed(AppFeature.RECURRINGDEPOSITACCOUNT, UserAction.READ)
        val canReadShares = isAllowed(AppFeature.SHAREACCOUNT, UserAction.READ)
        ClientGeneralScreen(
            onNavigateBack = navController::popBackStackSafely,
            // The original's "Collateral Data" row opens the read-only PLEDGED list, not the add
            // form — `clientProfileGeneralDestination(collateralData =
            // navigateToClientCollateralDetailRoute)`. An earlier pass of this port had it on the
            // form; corrected. The add form is reached from client details' "Create Collateral".
            onCollateralData = { id: Int -> navController.navigateToClientCollateralDetails(id) }
                .takeIf { canReadCollateral },
            // The ONE charge list (`feature/charge`), scoped to this client — not a port of
            // `clientUpcomingCharges`. That original is a second screen over the SAME endpoint
            // (`getListOfPagingCharges` vs `getListOfClientCharges`, the same path with
            // `?offset=0&limit=0`); neither filters for anything "upcoming" — the name is a
            // misnomer (`upcoming-charges-is-the-same-list-as-charges`).
            onUpcomingCharges = openCharges?.let { open -> { clientId -> open(ChargeResource.CLIENT, clientId) } },
            // The client's loan accounts — and the loan PROFILE's only path in, which is why this
            // row is no longer null-gated. See `ClientLoanAccountsRoute`.
            onLoanAccounts = { id: Int -> navController.navigateToClientLoanAccounts(id) }.takeIf { canReadLoans },
            // The three deposit rows. `null` (so ABSENT, not drawn dead) until S6-A1 landed the
            // one parameterised destination that replaced the original's three near-identical
            // screens — see `ClientDepositAccountsRoute`.
            onSavingAccounts = { id: Int ->
                navController.navigateToClientDepositAccounts(id, DepositAccountKind.SAVINGS)
            }.takeIf { canReadSavings },
            onFixedDepositAccounts = { id: Int ->
                navController.navigateToClientDepositAccounts(id, DepositAccountKind.FIXED)
            }.takeIf { canReadFixed },
            onRecurringDepositAccounts = { id: Int ->
                navController.navigateToClientDepositAccounts(id, DepositAccountKind.RECURRING)
            }.takeIf { canReadRecurring },
            // Live as of cluster D. A separate screen over a different entity — share accounts
            // carry approved/pending COUNTS, not a balance — so it did not fold into the
            // parameterised deposit destination above.
            onSharesAccounts = { id: Int -> navController.navigateToClientShareAccounts(id) }.takeIf { canReadShares },
        )
    }

    // The client's identity documents. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientIdentifiersRoute> {
        val canAddIdentifier = isAllowed(AppFeature.CLIENTIDENTIFIER, UserAction.CREATE)
        ClientIdentifiersScreen(
            onBackPress = navController::popBackStackSafely,
            // Live as of cluster C — null (so the "+" was ABSENT, not inert) until the add form
            // landed.
            onAddNewIdentifier = { id: Long -> navController.navigateToClientAddIdentifier(id) }
                .takeIf { canAddIdentifier },
            onNavigateToSearch = { links.openSearchRecord(RecordType.IDENTIFIER) },
            // The original form's VIEW_DOCUMENT phase, now the shared in-app preview. The scan
            // is a `client_identifiers` document keyed by the CLIENT's id — the original's
            // storage convention, kept so scans it uploaded are still found.
            onViewDocument = { event ->
                navController.navigateToClientDocumentPreview(
                    ClientDocumentPreviewRoute(
                        entityType = Constants.ENTITY_TYPE_CLIENT_IDENTIFIERS,
                        entityId = event.clientId,
                        title = event.title,
                        matchKey = event.matchKey,
                        matchPrefix = event.matchPrefix,
                    ),
                )
            },
        )
    }

    // The client's detail fields + actions. This is what makes the four S3c action forms
    // reachable: Closure, Transfer, Assign Staff and Create Collateral all route from here.
    // Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientApplyNewRoute> {
        val openSavingsApplication = links.openSavingsApplication.ifAllowed()
        val canApplyShare = isAllowed(AppFeature.SHAREACCOUNT, UserAction.CREATE)
        val canApplyFixed = isAllowed(AppFeature.FIXEDDEPOSITACCOUNT, UserAction.CREATE)
        ClientApplyNewScreen(
            onBackPressed = navController::popBackStackSafely,
            // Every row is drawn: loan, savings, recurring deposit, share and fixed deposit all
            // have an application now, so the chooser finally offers every product type the
            // client's eligibility allows rather than the subset this port had reached.
            onApplyLoan = links.openNewLoanApplication.ifAllowed(),
            // This is what gives the savings wizard its CLIENT path — S5c wired only the group
            // path, from group detail, so `isGroup = false` was unreachable.
            onApplySavings = openSavingsApplication?.let { open -> { clientId -> open(clientId, false) } },
            onApplyRecurringDeposit = links.openRecurringDepositApplication.ifAllowed(),
            onApplyShare = { id: Int -> navController.navigateToShareApplication(id) }.takeIf { canApplyShare },
            onApplyFixedDeposit = { id: Int -> navController.navigateToFixedDepositApplication(id) }
                .takeIf { canApplyFixed },
        )
    }

    composableWithPushTransitions<ClientDetailsRoute> {
        val openAddCharge = links.openAddCharge.ifAllowed()
        val canClose = isAllowed(AppFeature.CLIENT, UserAction.CLOSE)
        val canTransfer = isAllowed(AppFeature.CLIENT, UserAction.PROPOSETRANSFER)
        val canAssignStaff = isAllowed(AppFeature.CLIENT, UserAction.ASSIGNSTAFF)
        val canAddCollateral = isAllowed(AppFeature.CLIENT_COLLATERAL_PRODUCT, UserAction.CREATE)
        val canUpdateDefaultAccount = isAllowed(AppFeature.CLIENT, UserAction.UPDATESAVINGSACCOUNT)
        val canUpdate = isAllowed(AppFeature.CLIENT, UserAction.UPDATE)
        val canUpdatePhoto = isAllowed(AppFeature.CLIENTIMAGE, UserAction.CREATE)
        val canUpdateSignature = isAllowed(AppFeature.DOCUMENT, UserAction.CREATE)
        // The chooser is worth opening only when at least one application can be made from it.
        val canApply = listOf(
            AppFeature.LOAN,
            AppFeature.SAVINGSACCOUNT,
            AppFeature.RECURRINGDEPOSITACCOUNT,
            AppFeature.FIXEDDEPOSITACCOUNT,
            AppFeature.SHAREACCOUNT,
        ).any { isAllowed(it, UserAction.CREATE) }
        ClientDetailsScreen(
            onNavigateBack = navController::popBackStackSafely,
            onClosureApplication = { id: Int -> navController.navigateToClientClosure(id) }.takeIf { canClose },
            onTransferClient = { id: Int -> navController.navigateToClientTransfer(id) }.takeIf { canTransfer },
            onAssignStaff = { id: Int -> navController.navigateToClientStaff(id) }.takeIf { canAssignStaff },
            onCreateCollateral = { id: Int -> navController.navigateToClientCollateral(id) }
                .takeIf { canAddCollateral },
            // Straight to the add form — the original's `navigateToChargesRoute(it, clients)`
            // opened on that same form. Was null (row absent) until feature/charge landed a
            // client-charge CREATE; before that it pointed at a read-only list.
            onAddCharge = openAddCharge?.let { open -> { clientId -> open(ChargeResource.CLIENT, clientId) } },
            onApplyNewApplication = { id: Int -> navController.navigateToClientApplyNew(id) }.takeIf { canApply },
            // Live as of cluster B — each was null (so the row was ABSENT, not inert) until its
            // destination landed.
            onUpdateDefaultAccount = { id: Int -> navController.navigateToClientDefaultAccount(id) }
                .takeIf { canUpdateDefaultAccount },
            onUpdateDetails = { id: Int -> navController.navigateToClientEditDetails(id) }.takeIf { canUpdate },
            onUpdatePhoto = { id: Int, a: String, b: String -> navController.navigateToClientEditProfile(id, a, b) }
                .takeIf { canUpdatePhoto },
            // Standing instructions has NO original at 6b66e8a43 — there is nothing to port, so
            // this row is permanently absent rather than pending.
            onCreateStandingInstructions = null,
            onUpdateSignature = { id: Int, a: String, b: String -> navController.navigateToClientSignature(id, a, b) }
                .takeIf { canUpdateSignature },
            // The original's `activateClient` → feature/activate (was a route with no caller).
            onActivate = links.activateClient.ifAllowed(),
        )
    }
}

private fun NavGraphBuilder.clientAccountDestinations(navController: NavController, links: ClientLinks) {
    // The client's postal addresses + attached documents. Nested drill-downs, NOT annotated.
    composableWithPushTransitions<ClientAddressRoute> {
        val canAddAddress = isAllowed(AppFeature.ADDRESS, UserAction.CREATE)
        ClientAddressScreen(
            onNavigateBack = navController::popBackStackSafely,
            // The add-address form is a 610-line screen (S3d) — null, so the "+" is absent.
            // Live as of cluster C — null (so the "+" was ABSENT) until the form landed.
            onAddAddress = { id: Int -> navController.navigateToClientAddAddress(id) }.takeIf { canAddAddress },
            onNavigateToSearch = { links.openSearchRecord(RecordType.ADDRESS) },
        )
    }

    // One saved document, shown in the app. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientDocumentPreviewRoute> {
        ClientDocumentPreviewScreen(onNavigateBack = navController::popBackStackSafely)
    }

    // The client's pledged collateral, read-only. Nested drill-down, NOT annotated.
    // The client's loan accounts. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientLoanAccountsRoute> {
        ClientLoanAccountsScreen(
            onNavigateBack = navController::popBackStackSafely,
            // The loan PROFILE, not the summary — this list is what the original points at the
            // profile, and the two are different screens over the same loan.
            onViewAccount = links.openLoanProfile.ifAllowed(),
            onMakeRepayment = links.openLoanRepayment.ifAllowed(),
            // `newLoanAccount` is a ~2,900-line five-page wizard and is not ported, so the "+"
            // and the empty state's create button are not drawn at all.
            // The new-application wizard in `feature/loan` — the original's
            // `clientLoanAccountsDestination(createAccount = …)`. This was `null` (so the "add
            // account" affordance was ABSENT rather than drawn dead) until S4l landed the screen.
            onAddAccount = links.openNewLoanApplication.ifAllowed(),
        )
    }

    // The client's deposit accounts of one kind. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientDepositAccountsRoute> { entry ->
        // Creating needs the permission of THIS list's kind; the route says which kind it is.
        val kind = DepositAccountKind.valueOf(entry.toRoute<ClientDepositAccountsRoute>().kind)
        val openSavingsSummary = links.openSavingsSummary.ifAllowed()
        val openSavingsApplication = links.openSavingsApplication.ifAllowed()
        val openRecurringDepositApplication = links.openRecurringDepositApplication.ifAllowed()
        val canCreateFixed = isAllowed(AppFeature.FIXEDDEPOSITACCOUNT, UserAction.CREATE)
        val canCreateKind = when (kind) {
            DepositAccountKind.SAVINGS -> openSavingsApplication != null
            DepositAccountKind.RECURRING -> openRecurringDepositApplication != null
            DepositAccountKind.FIXED -> canCreateFixed
        }
        // The route's `kind` is NOT read here any more.
        //
        // It used to be, because whether the create affordance existed was a navigation fact:
        // savings and recurring deposit had a ported wizard and fixed deposit did not, so FIXED
        // got `null` to keep the "+" ABSENT rather than inert. Since the fixed-deposit wizard
        // landed, all three kinds have a destination and the branch is uniform — the screen reads
        // the kind from its own `SavedStateHandle` for everything else.
        //
        // Worth recording how the stale version was found: an edit updated the INNER branch and
        // silently missed this outer one. Both forms compile, so the only symptom was a missing
        // "+" on an empty fixed-deposit list — caught on device, not by the build.
        ClientDepositAccountsScreen(
            onNavigateBack = navController::popBackStackSafely,
            // The account SUMMARY, addressed by the row's own deposit-type endpoint so a
            // recurring-deposit row opens `recurringdepositaccounts` rather than `savingsaccounts`.
            onViewAccount = openSavingsSummary?.let { open ->
                { accountId, endpoint -> open(accountId, endpoint) }
            },
            // The approval half of the status-change screen. The ACCOUNT id — the original passed
            // the CLIENT id here, which approved the wrong record.
            onApproveAccount = links.openSavingsApproval.ifAllowed(),
            // All three kinds have a create destination as of cluster D, so the "+" and the empty
            // state's create button are drawn for every one.
            //
            onAddAccount = { clientId: Int, which: DepositAccountKind ->
                when (which) {
                    // The savings wizard serves both owners; a client is not a group.
                    DepositAccountKind.SAVINGS ->
                        openSavingsApplication?.invoke(clientId, false)
                    DepositAccountKind.RECURRING ->
                        openRecurringDepositApplication?.invoke(clientId)
                    DepositAccountKind.FIXED ->
                        navController.navigateToFixedDepositApplication(clientId)
                }
                Unit
            }.takeIf { canCreateKind },
        )
    }
}

private fun NavGraphBuilder.clientFormDestinations(navController: NavController) {
    // Create a new client. Reached from the list's FAB. Nested drill-down, NOT annotated.
    composableWithPushTransitions<CreateNewClientRoute> {
        CreateNewClientScreen(
            onNavigateBack = navController::popBackStackSafely,
            // Open the client that was just created — the original's behaviour.
            onClientCreated = navController::navigateToClientProfile,
        )
    }

    // Edit client details. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientEditDetailsRoute> {
        ClientEditDetailsScreen(
            onNavigateBack = navController::popBackStackSafely,
            // POP on success rather than navigating forward. The original pushed a client detail
            // on top of the detail the officer came FROM; popping returns to the live screen,
            // which re-reads and shows the edit.
            onNavigateNext = navController::popBackStackSafely,
        )
    }

    // The client's profile photo. Nested drill-down, NOT annotated (same as signature).
    composableWithPushTransitions<ClientEditProfileRoute> { backStackEntry ->
        val route = backStackEntry.toRoute<ClientEditProfileRoute>()
        ClientEditProfileScreen(
            clientName = route.clientName,
            accountNo = route.accountNo,
            onNavigateBack = navController::popBackStackSafely,
        )
    }

    // Open a fixed deposit account. Nested drill-down, NOT annotated.
    composableWithPushTransitions<FixedDepositApplicationRoute> {
        FixedDepositApplicationScreen(
            onNavigateBack = navController::popBackStackSafely,
            onCreated = navController::popBackStackSafely,
        )
    }

    // Open a share account. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ShareApplicationRoute> {
        ShareApplicationScreen(
            onNavigateBack = navController::popBackStackSafely,
            // Pop on success — the list or chooser behind re-reads.
            onCreated = navController::popBackStackSafely,
        )
    }

    // A client's share accounts. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientShareAccountsRoute> {
        ClientShareAccountsScreen(
            onNavigateBack = navController::popBackStackSafely,
            // Live as of cluster D — the share wizard landed, so the "+" and the empty state's
            // create button are drawn. This is the original's own edge
            // (`ShareAccountsRoute` -> `navigateToCreateShareAccountRoute`).
            onAddAccount = navController::navigateToShareApplication,
        )
    }

    // Add an identity document to a client. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientAddIdentifierRoute> {
        ClientAddIdentifierScreen(
            onNavigateBack = navController::popBackStackSafely,
            // Pop whether a document was attached or skipped — the identifiers list behind
            // re-reads and shows the new row either way.
            onFinished = navController::popBackStackSafely,
        )
    }

    // Add a postal address to a client. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientAddAddressRoute> {
        ClientAddAddressScreen(
            onNavigateBack = navController::popBackStackSafely,
            // Pop on success: the address list behind re-reads and shows the new row.
            onSaved = navController::popBackStackSafely,
        )
    }

    // Nominate the client's default savings account. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientDefaultAccountRoute> {
        ClientDefaultAccountScreen(
            onNavigateBack = navController::popBackStackSafely,
            // Pop, for the same reason edit-details does.
            onNavigateNext = navController::popBackStackSafely,
        )
    }

    composableWithPushTransitions<ClientCollateralDetailsRoute> {
        ClientCollateralDetailsScreen(
            onNavigateBack = navController::popBackStackSafely,
        )
    }

    // The client's signature. Nested drill-down, NOT annotated.
    composableWithPushTransitions<ClientSignatureRoute> { entry ->
        val route = entry.toRoute<ClientSignatureRoute>()
        ClientSignatureScreen(
            clientName = route.clientName,
            accountNo = route.accountNo,
            onNavigateBack = navController::popBackStackSafely,
        )
    }
}

/**
 * Opens what a record-search result points at: the client's address or identifier list, by the record's
 * type. The search screen belongs to `feature/searchrecord`; `ForkFeatureRegistry` registers it and
 * routes its results here, since both ends of the search are client screens.
 */
fun NavController.openClientRecord(record: GenericSearchRecord) {
    val clientId = record.metadata[Constants.CLIENT_ID]?.toIntOrNull()
    if (clientId == null) {
        Logger.w(TAG) { "search result ${record.type}/${record.id} has no client id; not navigating" }
    } else if (record.type.equals(RecordType.ADDRESS.name, ignoreCase = true)) {
        navigateToClientAddress(clientId)
    } else if (record.type.equals(RecordType.IDENTIFIER.name, ignoreCase = true)) {
        navigateToClientIdentifiers(clientId)
    }
}

/**
 * The client graph for the bottom-nav tab's INNER NavHost.
 *
 * Two NavHosts are in play and they want different things. [clientListDestination] registers the list
 * on the OUTER authenticated graph, where another feature can push it full-screen. This graph is what
 * the Clients TAB renders: the list is the tab's start destination, so the bottom bar stays visible and
 * the tab keeps its own back stack, while the detail drill-down pushes on the OUTER controller and
 * covers the bar — the standard affordance, and the shape `ForkTabRegistry.extraInlineTabDestinations`
 * documents.
 *
 * Not annotated: `@FeatureDestination` collects entries for the outer graph, and registering the same
 * routes there twice is a duplicate-destination crash at NavHost build.
 */
fun NavGraphBuilder.clientTabGraph(
    outerNav: NavController,
    onOpenSearch: (DirectoryTab) -> Unit,
    onOpenGroup: GatedLink<(groupId: Int) -> Unit>,
    onOpenCenter: GatedLink<(centerId: Int) -> Unit>,
    // The toolbar avatar + its account menu — the SAME one Home opens. Authored by the fork seam
    // (cmp-navigation), because a feature never depends on Home or Settings; opaque composable slots
    // here. The outer-graph copy ([clientListDestination]) leaves these at their null defaults.
    avatarInitials: (@Composable () -> String?)? = null,
    accountOverlay: (@Composable (expanded: Boolean, onDismiss: () -> Unit) -> Unit)? = null,
    // The group/centre Create actions — raw nav from the fork seam (feature/client cannot reach
    // feature/groups|center); each is gated here by its own CREATE permission so an un-permitted tab
    // draws no FAB (never a dead tap).
    onCreateGroup: () -> Unit = {},
    onCreateCenter: () -> Unit = {},
) {
    navigation<ClientDestination>(startDestination = ClientListRoute) {
        composableWithStayTransitions<ClientListRoute> {
            val canCreate = isAllowed(AppFeature.CLIENT, UserAction.CREATE)
            val canCreateGroup = isAllowed(AppFeature.GROUP, UserAction.CREATE)
            val canCreateCenter = isAllowed(AppFeature.CENTER, UserAction.CREATE)
            // The TAB-graph copy — the path a field officer actually takes from the bottom bar, so the
            // D8 directory must be here too, not only on the other call site. Group/centre drill-in is
            // gated the same way; the DETAIL pushes on the OUTER controller and covers the bottom bar.
            ClientDirectoryScreen(
                onClientClick = outerNav::navigateToClientProfile,
                onOpenSearch = onOpenSearch,
                onGroupClick = onOpenGroup.ifAllowed(),
                onCenterClick = onOpenCenter.ifAllowed(),
                onCreateClient = { outerNav.navigateToCreateNewClient() }.takeIf { canCreate },
                onCreateGroup = onCreateGroup.takeIf { canCreateGroup },
                onCreateCenter = onCreateCenter.takeIf { canCreateCenter },
                avatarInitials = avatarInitials,
                accountOverlay = accountOverlay,
            )
        }
    }
}

private const val TAG = "ClientNavigation"
