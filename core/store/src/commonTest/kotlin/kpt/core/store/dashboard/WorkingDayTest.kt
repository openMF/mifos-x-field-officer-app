/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.dashboard

import kotlinx.datetime.LocalDate
import kpt.core.network.mifos.dashboard.dto.BusinessDateDto
import kotlin.test.Test
import kotlin.test.assertEquals

class WorkingDayTest {

    private val stored = BusinessDateDto(type = "BUSINESS_DATE", date = listOf(2026, 3, 5))
    private val today = LocalDate(2026, 12, 10)

    @Test
    fun withBusinessDatesSwitchedOffTodayIsTheCalendarDayNotTheLeftoverStoredDate() {
        // mifos-bank-1, 2026-12-10: enable-business-date off, BUSINESS_DATE still 2026-03-05.
        assertEquals("2026-12-10", workingDay(enabled = false, stored = stored, today = today))
    }

    @Test
    fun withBusinessDatesSwitchedOnTodayIsTheStoredBusinessDate() {
        assertEquals("2026-03-05", workingDay(enabled = true, stored = stored, today = today))
    }

    @Test
    fun aUserWhoMayNotReadTheSettingKeepsTheStoredBusinessDate() {
        assertEquals("2026-03-05", workingDay(enabled = null, stored = stored, today = today))
    }
}
