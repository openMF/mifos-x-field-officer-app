/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.report

import kotlinx.coroutines.test.runTest
import kpt.core.model.objects.runreport.client.ClientReportTypeItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReportCatalogueTest {

    private fun row(id: Int, category: String) =
        ClientReportTypeItem(reportId = id, parameterId = id * 10, reportName = "R$id", reportCategory = category)

    @Test
    fun readsEveryCategoryAndJoinsThem() = runTest {
        val asked = mutableListOf<String>()
        val rows = fetchReportCatalogue { category ->
            asked += category
            if (category == "Loan") listOf(row(2, "Loan")) else listOf(row(1, category))
        }
        assertEquals(REPORT_CATEGORIES, asked)
        assertEquals(REPORT_CATEGORIES.size, rows.size)
        assertEquals("Loan", rows.single { it.reportId == 2 }.reportCategory)
    }

    @Test
    fun oneRefusedCategoryDoesNotCostTheOthers() = runTest {
        val rows = fetchReportCatalogue { category ->
            if (category == "XBRL") error("404") else listOf(row(category.length, category))
        }
        assertEquals(REPORT_CATEGORIES.size - 1, rows.size)
    }

    @Test
    fun everyCategoryRefusedIsTheFirstFailure() = runTest {
        val failure = assertFailsWith<IllegalStateException> { fetchReportCatalogue { error("offline") } }
        assertEquals("offline", failure.message)
    }
}
