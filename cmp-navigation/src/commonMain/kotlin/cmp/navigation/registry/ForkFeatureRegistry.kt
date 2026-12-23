/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package cmp.navigation.registry

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import kpt.core.base.store.infra.DraftRecord
import kpt.core.base.ui.nav.popBackStackSafely
import kpt.core.data.di.ForkRepositoryModule
import kpt.core.database.di.ForkDatabaseModule
import kpt.core.datastore.di.ForkDatastoreModule
import kpt.core.network.di.ForkNetworkModule
import kpt.core.store.di.ForkStoreModule
import kpt.feature.activate.navigation.navigateToActivateCenter
import kpt.feature.activate.navigation.navigateToActivateClient
import kpt.feature.activate.navigation.navigateToActivateGroup
import kpt.feature.appflow.navigation.AppFlowLinks
import kpt.feature.appflow.navigation.allFeaturesDestination
import kpt.feature.center.navigation.CenterLinks
import kpt.feature.center.navigation.centerListDestination
import kpt.feature.center.navigation.navigateToCenterDetail
import kpt.feature.charge.navigation.navigateToAddCharge
import kpt.feature.charge.navigation.navigateToCharges
import kpt.feature.checkerinbox.navigation.CheckerInboxLinks
import kpt.feature.checkerinbox.navigation.checkerInboxDestinations
import kpt.feature.client.navigation.ClientLinks
import kpt.feature.client.navigation.clientListDestination
import kpt.feature.client.navigation.navigateToClientProfile
import kpt.feature.client.navigation.openClientRecord
import kpt.feature.collectionsheet.navigation.CollectLinks
import kpt.feature.collectionsheet.navigation.collectDestinations
import kpt.feature.collectionsheet.navigation.navigateToIndividualCollectionSheet
import kpt.feature.datatable.navigation.navigateToDataTableList
import kpt.feature.documents.navigation.navigateToDocumentList
import kpt.feature.groups.navigation.GroupLinks
import kpt.feature.groups.navigation.groupsListDestination
import kpt.feature.groups.navigation.navigateToGroupsDetail
import kpt.feature.loan.navigation.LoanLinks
import kpt.feature.loan.navigation.loanDestinations
import kpt.feature.loan.navigation.navigateToGroupLoanApplication
import kpt.feature.loan.navigation.navigateToLoanApplication
import kpt.feature.loan.navigation.navigateToLoanProfile
import kpt.feature.loan.navigation.navigateToLoanRepayment
import kpt.feature.loan.navigation.navigateToLoanReschedules
import kpt.feature.note.navigation.navigateToClientNotes
import kpt.feature.note.navigation.navigateToNotes
import kpt.feature.notification.navigation.NotificationLinks
import kpt.feature.notification.navigation.notificationsDestination
import kpt.feature.offlinesync.navigation.OfflineSyncLinks
import kpt.feature.offlinesync.navigation.offlineSyncDestination
import kpt.feature.offlinesync.sync.ChangeRowExtras
import kpt.feature.offlinesync.sync.SyncLinks
import kpt.feature.offlinesync.sync.navigateToSyncDrafts
import kpt.feature.offlinesync.sync.syncDestinations
import kpt.feature.report.navigation.navigateToReports
import kpt.feature.savings.navigation.SavingsLinks
import kpt.feature.savings.navigation.navigateToRecurringDepositApplication
import kpt.feature.savings.navigation.navigateToSavingsApplication
import kpt.feature.savings.navigation.navigateToSavingsApproval
import kpt.feature.savings.navigation.navigateToSavingsSummary
import kpt.feature.savings.navigation.savingsDestination
import kpt.feature.searchrecord.navigation.navigateToSearchRecord
import kpt.feature.searchrecord.navigation.searchRecordDestination
import kpt.feature.standinginstruction.navigation.navigateToStandingInstructions
import org.koin.core.module.Module

/**
 * ForkFeatureRegistry — the FORK-OWNED white-label seam for feature contributions.
 *
 * The template infra modules READ from this registry; a fork extends the app by editing THIS ONE file
 * (+ its build.gradle deps + settings.gradle include), never the template infra files:
 *   - `cmp-navigation/di/KoinModules.kt` includes [featureKoinModules] into the app DI graph.
 *   - `cmp-navigation/.../AuthenticatedNavigation.kt` invokes [featureDestinations] to register routes.
 *
 * Ownership: `owner: fork` in customization-surface.yaml — `sync-dirs`/`white-label-doctor` NEVER
 * overwrite it, so a template sync full-copies the infra modules while your features survive. The
 * template ships this file pre-populated with its demo feature set as the default; a fork replaces the
 * contents with its own (the customizer `--clean` empties both lists).
 */
object ForkFeatureRegistry {
    /**
     * Feature Koin modules the app installs. The framework SHELL modules (Home, Settings) live in
     * [cmp.navigation.di.KoinModules] and are always present; this is the fork's own features.
     */
    /**
     * The four per-layer fork seams, plus every `feature/<f>/di` Koin module.
     *
     * The feature half is DERIVED — `:cmp-navigation:generateFeatureKoinBindings` reads each
     * feature module's `di` package and emits [GeneratedFeatureKoinBindings]. Adding a
     * feature no longer means editing this file: previously it took an import AND a list entry
     * here, and forgetting either compiled cleanly while the feature's ViewModels failed to
     * resolve at runtime.
     *
     * The `Project*Module` seams stay listed BY HAND on purpose — they are core-layer fork seams,
     * not features, and nothing under `feature/` declares them.
     */
    val featureKoinModules: List<Module> = listOf(
        ForkRepositoryModule,
        ForkNetworkModule,
        ForkDatabaseModule,
        ForkDatastoreModule,
        ForkStoreModule,
        GeneratedFeatureKoinBindings,
    )

    /**
     * Every destination of the signed-in graph.
     *
     * A feature whose screens only open each other declares a `@FeatureDestination` graph in its
     * `navigation` package; `:cmp-navigation:generateFeatureDestinations` collects those into
     * [GeneratedFeatureDestinations]. A graph that opens ANOTHER feature's screen takes those links as a
     * `<Feature>Links` of callbacks and is registered below — features never depend on each other, so
     * this registry is the one place that connects them. Each link is the target feature's own
     * `navigateTo…`.
     */
    val featureDestinations: NavGraphBuilder.(NavController) -> Unit = { navController ->
        GeneratedFeatureDestinations(navController)
        centerListDestination(
            navController = navController,
            links = CenterLinks(
                openGroup = AppFlow.OPEN_GROUP.gate { navController.navigateToGroupsDetail(it) },
                activateCenter = AppFlow.ACTIVATE_CENTER.gate { navController.navigateToActivateCenter(it) },
                addSavingsApplication = AppFlow.NEW_SAVINGS.gate {
                    navController.navigateToSavingsApplication(ownerId = it, isGroup = true)
                },
            ),
        )
        checkerInboxDestinations(
            navController = navController,
            links = checkerInboxLinks(navController),
        )
        groupsListDestination(
            navController = navController,
            links = GroupLinks(
                activateGroup = AppFlow.ACTIVATE_GROUP.gate { navController.navigateToActivateGroup(it) },
                openDocumentList = AppFlow.DOCUMENTS.gate { type, id ->
                    navController.navigateToDocumentList(type, id)
                },
                openDataTableList = AppFlow.DATA_TABLES.gate { table, id ->
                    navController.navigateToDataTableList(table, id)
                },
                openGroupLoanApplication = AppFlow.NEW_LOAN.gate { navController.navigateToGroupLoanApplication(it) },
                openSavingsApplication = AppFlow.NEW_SAVINGS.gate { owner, isGroup ->
                    navController.navigateToSavingsApplication(owner, isGroup)
                },
                openNotes = AppFlow.GROUP_NOTES.gate { type, id -> navController.navigateToNotes(type, id) },
                // The loan summary and profile were unified onto the profile: this opens it too.
                openLoanSummary = AppFlow.OPEN_LOAN.gate { navController.navigateToLoanProfile(it) },
                openSavingsSummary = AppFlow.OPEN_SAVINGS.gate { id, type ->
                    navController.navigateToSavingsSummary(id, type)
                },
                openClientProfile = AppFlow.OPEN_CLIENT.gate { navController.navigateToClientProfile(it) },
            ),
        )
        loanDestinations(
            navController = navController,
            links = LoanLinks(
                openCharges = AppFlow.LOAN_CHARGES.gate { resource, id ->
                    navController.navigateToCharges(resource, id)
                },
                openDocumentList = AppFlow.DOCUMENTS.gate { type, id ->
                    navController.navigateToDocumentList(type, id)
                },
                openDataTableList = AppFlow.DATA_TABLES.gate { table, id ->
                    navController.navigateToDataTableList(table, id)
                },
                openNotes = AppFlow.LOAN_NOTES.gate { type, id -> navController.navigateToNotes(type, id) },
            ),
        )
        savingsDestination(
            navController = navController,
            links = SavingsLinks(
                openCharges = AppFlow.SAVINGS_CHARGES.gate { resource, id ->
                    navController.navigateToCharges(resource, id)
                },
                openStandingInstructions = AppFlow.STANDING_INSTRUCTIONS.gate {
                        clientId,
                        accountId,
                        accountType,
                        currencyCode,
                        decimalPlaces,
                    ->
                    navController.navigateToStandingInstructions(
                        clientId = clientId,
                        accountId = accountId,
                        accountType = accountType,
                        currencyCode = currencyCode,
                        decimalPlaces = decimalPlaces,
                    )
                },
                openDocumentList = AppFlow.DOCUMENTS.gate { type, id ->
                    navController.navigateToDocumentList(type, id)
                },
                openDataTableList = AppFlow.DATA_TABLES.gate { table, id ->
                    navController.navigateToDataTableList(table, id)
                },
            ),
        )
        notificationsDestination(
            navController = navController,
            links = NotificationLinks(
                openLoan = AppFlow.OPEN_LOAN.gate { navController.navigateToLoanProfile(it) },
                openClient = AppFlow.OPEN_CLIENT.gate { navController.navigateToClientProfile(it) },
                openGroup = AppFlow.OPEN_GROUP.gate { navController.navigateToGroupsDetail(it) },
                openCenter = AppFlow.OPEN_CENTER.gate { navController.navigateToCenterDetail(it) },
                openSavings = AppFlow.OPEN_SAVINGS.gate { navController.navigateToSavingsSummary(it) },
            ),
        )
        // Collect (D12/D13): Today pushed from Home, and the run. A run kept on this phone opens Sync & drafts.
        collectDestinations(
            navController = navController,
            links = CollectLinks(openDrafts = { navController.navigateToSyncDrafts() }),
        )
        offlineSyncDestination(
            navController = navController,
            links = OfflineSyncLinks(
                openCenter = AppFlow.OPEN_CENTER.gate { navController.navigateToCenterDetail(it) },
                openGroup = AppFlow.OPEN_GROUP.gate { navController.navigateToGroupsDetail(it) },
                openClient = AppFlow.OPEN_CLIENT.gate { navController.navigateToClientProfile(it) },
                openDrafts = { navController.navigateToSyncDrafts() },
            ),
        )
        // D6: the Sync & offline sheet (Home's sync icon), Sync & drafts and Conflict. Changes are named, and reopen
        // their form, through the same create-draft routing the template's Sync & Drafts screen used.
        syncDestinations(
            navController = navController,
            links = SyncLinks(
                extras = {
                    val named = rememberCreateDraftExtras(navController)
                    val toRow: (DraftRecord) -> ChangeRowExtras? = { record ->
                        named(record)?.let { ChangeRowExtras(it.title, it.subtitle, it.onOpen) }
                    }
                    toRow
                },
                openForm = { route -> navController.navigate(route) },
            ),
        )
        clientListDestination(
            navController = navController,
            links = ClientLinks(
                openClientNotes = AppFlow.CLIENT_NOTES.gate { navController.navigateToClientNotes(it) },
                openGroup = AppFlow.OPEN_GROUP.gate { navController.navigateToGroupsDetail(it) },
                openCenter = AppFlow.OPEN_CENTER.gate { navController.navigateToCenterDetail(it) },
                openCharges = AppFlow.CLIENT_CHARGES.gate { resource, id ->
                    navController.navigateToCharges(resource, id)
                },
                openAddCharge = AppFlow.ADD_CLIENT_CHARGE.gate { resource, id ->
                    navController.navigateToAddCharge(resource, id)
                },
                openSearchRecord = { navController.navigateToSearchRecord(it) },
                openNewLoanApplication = AppFlow.NEW_LOAN.gate {
                    navController.navigateToLoanApplication(clientId = it)
                },
                openSavingsApplication = AppFlow.NEW_SAVINGS.gate { owner, isGroup ->
                    navController.navigateToSavingsApplication(owner, isGroup)
                },
                openRecurringDepositApplication = AppFlow.NEW_RECURRING_DEPOSIT.gate {
                    navController.navigateToRecurringDepositApplication(it)
                },
                activateClient = AppFlow.ACTIVATE_CLIENT.gate { navController.navigateToActivateClient(it) },
                openLoanProfile = AppFlow.OPEN_LOAN.gate { navController.navigateToLoanProfile(it) },
                openLoanRepayment = AppFlow.LOAN_REPAYMENT.gate { navController.navigateToLoanRepayment(it) },
                openSavingsSummary = AppFlow.OPEN_SAVINGS.gate { id, type ->
                    navController.navigateToSavingsSummary(id, type)
                },
                openSavingsApproval = AppFlow.SAVINGS_APPROVAL.gate { navController.navigateToSavingsApproval(it) },
                openDocumentList = AppFlow.DOCUMENTS.gate { type, id ->
                    navController.navigateToDocumentList(type, id)
                },
            ),
            onOpenSearch = { tab -> navController.navigateToSearch(tab.toSearchType()) },
        )
        // All features: the whole app flow by role. A row opens its feature only through an AppFlow entry.
        allFeaturesDestination(
            navController = navController,
            links = AppFlowLinks(
                opens = listOf(
                    AppFlow.REPORTS.gate { navController.navigateToReports() },
                    AppFlow.COLLECTION_SHEET.gate { navController.navigateToIndividualCollectionSheet() },
                ).associateBy { it.entry.feature },
            ),
        )
        // Record search belongs to feature/searchrecord; both ends of a search are client screens.
        searchRecordDestination(
            onBackClick = { navController.popBackStackSafely() },
            onRecordSelected = { navController.openClientRecord(it) },
        )
    }
}

/** What the checker inbox opens outside itself — shared by its full-screen copy and the Inbox tab. */
internal fun checkerInboxLinks(navController: NavController) = CheckerInboxLinks(
    openLoanReschedules = AppFlow.LOAN_RESCHEDULES.gate { navController.navigateToLoanReschedules(it) },
)
