/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.access

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionRulesTest {

    private fun allowed(granted: Set<String>, feature: AppFeature, action: UserAction, asChecker: Boolean = false) =
        PermissionRules.isAllowed(granted, feature, action, asChecker)

    @Test
    fun aDirectlyGrantedCodeIsAllowed() {
        assertTrue(allowed(setOf("APPROVE_LOAN"), AppFeature.LOAN, UserAction.APPROVE))
    }

    @Test
    fun aCodeThatIsNotGrantedIsDenied() {
        assertFalse(allowed(setOf("READ_LOAN", "CREATE_LOAN"), AppFeature.LOAN, UserAction.APPROVE))
    }

    @Test
    fun allFunctionsAllowsEveryAction() {
        assertTrue(allowed(setOf("ALL_FUNCTIONS"), AppFeature.LOAN, UserAction.APPROVE))
        assertTrue(allowed(setOf("ALL_FUNCTIONS"), AppFeature.SAVINGSACCOUNT, UserAction.WITHDRAWAL))
    }

    @Test
    fun allFunctionsReadAllowsReadButNothingElse() {
        assertTrue(allowed(setOf("ALL_FUNCTIONS_READ"), AppFeature.COLLECTIONSHEET, UserAction.READ))
        assertFalse(allowed(setOf("ALL_FUNCTIONS_READ"), AppFeature.COLLECTIONSHEET, UserAction.SAVE))
    }

    @Test
    fun aCheckerActionNeedsTheCheckerCodeNotTheMakerCode() {
        assertFalse(allowed(setOf("APPROVE_LOAN"), AppFeature.LOAN, UserAction.APPROVE, asChecker = true))
        assertTrue(allowed(setOf("APPROVE_LOAN_CHECKER"), AppFeature.LOAN, UserAction.APPROVE, asChecker = true))
    }

    @Test
    fun checkerSuperUserAndAllFunctionsCoverEveryCheckerAction() {
        assertTrue(allowed(setOf("CHECKER_SUPER_USER"), AppFeature.LOAN, UserAction.APPROVE, asChecker = true))
        assertTrue(allowed(setOf("ALL_FUNCTIONS"), AppFeature.LOAN, UserAction.APPROVE, asChecker = true))
    }

    @Test
    fun aPairTheServerDoesNotDefineIsDenied() {
        // The catalogue has no DEPOSIT for a loan, so no permission set can allow it.
        assertFalse(allowed(setOf("ALL_FUNCTIONS"), AppFeature.LOAN, UserAction.DEPOSIT))
    }

    @Test
    fun aFeatureIsVisibleOnlyWithItsReadPermission() {
        assertTrue(PermissionRules.canView(setOf("READ_COLLECTIONSHEET"), AppFeature.COLLECTIONSHEET))
        assertFalse(PermissionRules.canView(setOf("SAVE_COLLECTIONSHEET"), AppFeature.COLLECTIONSHEET))
    }

    @Test
    fun aFeatureTheServerGivesNoReadPermissionIsNotGatedOnRead() {
        // DISBURSEMENTDETAIL has only UPDATE in the catalogue: there is nothing to see it by.
        assertTrue(PermissionRules.canView(emptySet(), AppFeature.DISBURSEMENTDETAIL))
    }

    @Test
    fun anyCheckerRightComesFromACheckerCodeOrTheSuperPermissions() {
        assertFalse(PermissionRules.hasAnyCheckerRight(setOf("APPROVE_LOAN")))
        assertTrue(PermissionRules.hasAnyCheckerRight(setOf("APPROVE_LOAN_CHECKER")))
        assertTrue(PermissionRules.hasAnyCheckerRight(setOf("CHECKER_SUPER_USER")))
        assertTrue(PermissionRules.hasAnyCheckerRight(setOf("ALL_FUNCTIONS")))
    }

    @Test
    fun runningReportsNeedsReadReportAndAReportToRead() {
        assertFalse(PermissionRules.canRunReports(setOf("READ_REPORT")))
        assertTrue(PermissionRules.canRunReports(setOf("READ_REPORT", "READ_Active Loans - Summary")))
        assertTrue(PermissionRules.canRunReports(setOf("READ_REPORT", "REPORTING_SUPER_USER")))
        assertTrue(PermissionRules.canRunReports(setOf("ALL_FUNCTIONS")))
    }

    @Test
    fun checkingAMakerCheckerTaskNeedsItsCheckerCode() {
        // Fineract: approving someone else's command needs <ACTION>_<ENTITY>_CHECKER or a super grant.
        assertTrue(PermissionRules.canCheck(setOf("CREATE_CLIENT_CHECKER"), "CREATE", "CLIENT"))
        assertFalse(PermissionRules.canCheck(setOf("CREATE_CLIENT"), "CREATE", "CLIENT"))
        assertFalse(PermissionRules.canCheck(setOf("CREATE_CLIENT_CHECKER"), "APPROVE", "LOAN"))
        assertTrue(PermissionRules.canCheck(setOf("CHECKER_SUPER_USER"), "APPROVE", "LOAN"))
        assertTrue(PermissionRules.canCheck(setOf("ALL_FUNCTIONS"), "APPROVE", "LOAN"))
    }

    @Test
    fun aReportNeedsItsOwnReadPermission() {
        val report = "Active Loans - Summary"
        assertTrue(PermissionRules.canRunReport(setOf("READ_$report"), report))
        assertFalse(PermissionRules.canRunReport(setOf("READ_Balance Sheet"), report))
        assertFalse(PermissionRules.canRunReport(setOf("READ_REPORT"), report))
        assertTrue(PermissionRules.canRunReport(setOf("REPORTING_SUPER_USER"), report))
        assertTrue(PermissionRules.canRunReport(setOf("ALL_FUNCTIONS_READ"), report))
        assertTrue(PermissionRules.canRunReport(setOf("ALL_FUNCTIONS"), report))
    }

    @Test
    fun aDataTableActionNeedsTheTablesOwnCode() {
        // Fineract creates `<ACTION>_<table>` for every registered data table; they are per server.
        val table = "DATOS_CONTACTO"
        assertTrue(PermissionRules.isAllowedOnDataTable(setOf("CREATE_$table"), table, UserAction.CREATE))
        assertFalse(PermissionRules.isAllowedOnDataTable(setOf("READ_$table"), table, UserAction.CREATE))
        assertTrue(PermissionRules.isAllowedOnDataTable(setOf("ALL_FUNCTIONS_READ"), "DATOS_CONTACTO", UserAction.READ))
    }
}
