/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.appflow

import kpt.core.model.access.Access
import kpt.core.model.access.AppFeature
import kpt.core.model.access.PermissionCatalogue
import kpt.core.model.access.ProductScope
import kpt.core.model.access.UserAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppFlowMapTest {

    private fun visible(vararg granted: String) =
        AppFlowMap.visibleTo(Access(granted.toSet())).associateBy { it.flow.feature }

    @Test
    fun everyCataloguePermissionIsInTheFlow() {
        // The whole catalogue — built or not, field or back office — so a user's permissions are
        // always a subset of the flow.
        val flow = AppFlowMap.features.flatMap { f -> f.actions.map { f.feature to it.first } }.toSet()
        val catalogue = PermissionCatalogue.rows.map { it.feature to it.action }.toSet()
        assertEquals(catalogue, flow)
        assertEquals(PermissionCatalogue.rows.size, flow.size)
    }

    @Test
    fun eachActionCarriesItsScopeListStatus() {
        AppFlowMap.features.forEach { flow ->
            flow.actions.forEach { (action, status) ->
                assertEquals(ProductScope.status(flow.feature, action), status, "${flow.feature} $action")
            }
        }
    }

    @Test
    fun aUserSeesOnlyWhatTheirRoleAllows() {
        val shown = visible("READ_CLIENT", "CREATE_CLIENTNOTE")
        assertEquals(listOf(UserAction.READ), shown.getValue(AppFeature.CLIENT).available)
        assertEquals(listOf(UserAction.CREATE), shown.getValue(AppFeature.CLIENTNOTE).available)
        assertNull(shown[AppFeature.LOAN])
        assertNull(shown[AppFeature.GROUPNOTE])
    }

    @Test
    fun anUnbuiltActionTheRoleAllowsIsComingSoon() {
        // Guarantors are not built yet: a user who may create one sees it as coming soon.
        val guarantor = visible("CREATE_GUARANTOR").getValue(AppFeature.GUARANTOR)
        assertTrue(guarantor.available.isEmpty())
        assertEquals(listOf(UserAction.CREATE), guarantor.comingSoon)
    }

    @Test
    fun aBackOfficePermissionIsShownAsInTheWebApp() {
        val gl = visible("READ_GLACCOUNT").getValue(AppFeature.GLACCOUNT)
        assertEquals(listOf(UserAction.READ), gl.webApp)
        assertTrue(gl.available.isEmpty() && gl.comingSoon.isEmpty())
    }

    @Test
    fun anAdministratorHoldsTheWholeCatalogue() {
        val all = AppFlowMap.visibleTo(Access(setOf("ALL_FUNCTIONS")))
        assertEquals(PermissionCatalogue.rows.size, AppFlowMap.summary(all).total)
    }

    @Test
    fun eachReportIsItsOwnRowNamedByTheServer() {
        val report = visible("READ_REPORT", "READ_Balance Sheet")
        assertEquals(listOf(UserAction.READ), report.getValue(AppFeature.REPORT).available)
        val sheet = report.getValue(AppFeature.BALANCE_SHEET)
        assertEquals("Balance Sheet", sheet.flow.serverName)
        assertEquals(listOf(UserAction.READ), sheet.available)
        assertNull(report[AppFeature.TRIAL_BALANCE])
        // READ_REPORT alone runs nothing: no Reports row.
        assertNull(visible("READ_REPORT")[AppFeature.REPORT])
    }

    @Test
    fun theSummaryCountsEveryHeldPermissionOnce() {
        val shown = AppFlowMap.visibleTo(Access(setOf("READ_CLIENT", "CREATE_GUARANTOR", "READ_GLACCOUNT")))
        assertEquals(FlowSummary(available = 1, comingSoon = 1, webApp = 1), AppFlowMap.summary(shown))
    }

    @Test
    fun featuresKeepTheScreensAreaOrder() {
        val areas = AppFlowMap.features.map { it.area }
        assertEquals(areas.sortedBy { it.ordinal }, areas)
    }
}
