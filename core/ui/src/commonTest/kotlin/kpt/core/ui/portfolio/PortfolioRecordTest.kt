/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.portfolio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Values are the real list responses audited 2026-11-30 (Fineract 1.17 sandbox). */
class PortfolioRecordTest {

    @Test
    fun statusIsReadFromTheCodeForClientsGroupsAndCenters() {
        assertEquals(RecordStatus.Active, recordStatusOf("clientStatusType.active"))
        assertEquals(RecordStatus.Pending, recordStatusOf("groupingStatusType.pending"))
        assertEquals(RecordStatus.Closed, recordStatusOf("clientStatusType.closed"))
        assertEquals(RecordStatus.Withdrawn, recordStatusOf("clientStatusType.withdrawn"))
        assertEquals(RecordStatus.Other, recordStatusOf("clientStatusType.transferInProgress"))
        assertEquals(RecordStatus.Other, recordStatusOf(null))
    }

    @Test
    fun closedCountsEveryEndStateAndOtherOnlyCountsUnderAll() {
        val rows = listOf(
            RecordStatus.Active,
            RecordStatus.Active,
            RecordStatus.Pending,
            RecordStatus.Closed,
            RecordStatus.Rejected,
            RecordStatus.Other,
        )
        val counts = statusCounts(rows) { it }
        assertEquals(6, counts[StatusFilter.All])
        assertEquals(2, counts[StatusFilter.Active])
        assertEquals(1, counts[StatusFilter.Pending])
        assertEquals(2, counts[StatusFilter.Closed])
    }

    @Test
    fun theOfficerIsShownFirstNameFirst() {
        assertEquals("Irving Zepeda", flipStaffName("Zepeda, Irving"))
        assertEquals("Lucía Ramírez Ortiz", flipStaffName("Ramírez Ortiz, Lucía"))
        assertEquals("Irving Zepeda", flipStaffName("Irving Zepeda"))
        assertNull(flipStaffName("  "))
        assertNull(flipStaffName(null))
    }

    @Test
    fun aPendingRecordShowsWhenItWasSubmitted() {
        val active = recordDateOf(listOf(2024, 2, 12), listOf(2024, 2, 12))
        assertTrue(active is RecordDate.ActiveSince)
        assertEquals("12 February 2024", active.date)

        val pending = recordDateOf(emptyList(), listOf(2025, 4, 2))
        assertTrue(pending is RecordDate.Submitted)
        assertEquals("02 April 2025", pending.date)

        assertNull(recordDateOf(null, null))
    }

    @Test
    fun aPendingRecordWithAPlannedActivationDateStillShowsSubmitted() {
        // Seen on the field gateway 2026-11-30: a Pending client carrying activationDate [2026, 3, 5].
        val date = recordDateOf(listOf(2026, 3, 5), listOf(2026, 3, 1), RecordStatus.Pending)
        assertTrue(date is RecordDate.Submitted)
        assertEquals("01 March 2026", date.date)
        // No submitted date at all: the activation date is still better than nothing.
        assertTrue(recordDateOf(listOf(2026, 3, 5), null, RecordStatus.Pending) is RecordDate.ActiveSince)
    }

    @Test
    fun activationSortPutsTheNewestFirstAndPendingLast() {
        val dates = listOf(listOf(2024, 2, 12), emptyList(), listOf(2025, 3, 8), listOf(2024, 5, 20))
        val sorted = dates.sortedBy(::activationSortKey)
        assertEquals(listOf(listOf(2025, 3, 8), listOf(2024, 5, 20), listOf(2024, 2, 12), emptyList()), sorted)
    }

    @Test
    fun initialsComeFromTheFirstAndLastNameElseTheDisplayName() {
        assertEquals("MH", initialsOf("María Guadalupe", "Hernández López", "María Guadalupe Hernández López"))
        assertEquals("ÁP", initialsOf("ángel", "pérez", null))
        assertEquals("AL", initialsOf(null, null, "Abarrotes La Esperanza SA de CV"))
        assertEquals("", initialsOf(null, null, null))
    }

    @Test
    fun theColumnCountFollowsTheWindowSizeClasses() {
        assertEquals(1, portfolioColumns(androidx.compose.ui.unit.Dp(400f)))
        assertEquals(2, portfolioColumns(androidx.compose.ui.unit.Dp(700f)))
        assertEquals(3, portfolioColumns(androidx.compose.ui.unit.Dp(1000f)))
    }
}
