/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.center.list

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kpt.core.base.store.screen.ScreenState
import kpt.core.model.center.Center
import kpt.core.ui.portfolio.StatusFilter
import kpt.feature.center.testing.center
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The derived view is the whole of this screen's logic, so it is tested directly rather than
 * through the ViewModel — there is no stream behaviour here to exercise.
 */
class CenterListStateTest {

    private val rows = listOf(
        center(1, name = "Zeta", accountNo = "C9", officeName = "Branch A"),
        center(2, name = "alpha", accountNo = "C1", officeName = "Branch B", externalId = "CEN-002"),
        center(3, name = "Mid", accountNo = "C5", officeName = "Branch A", status = "pending"),
    )

    private fun visible(ui: CenterListState) = rows.filteredFor(ui).map { it.name }

    /** The state the screen renders: the ViewModel's exact Flow pipeline, over one emission. */
    private suspend fun ScreenState<List<Center>>.rendered(ui: CenterListState) =
        flowOf(this).applyFilters(flowOf(ui)).first()

    @Test
    fun sortByNameIsCaseInsensitive() {
        // "alpha" lowercase must sort BEFORE "Mid" and "Zeta"; a naive sort buries it at the bottom.
        assertEquals(listOf("alpha", "Mid", "Zeta"), visible(CenterListState(sort = CenterSort.Name)))
    }

    @Test
    fun searchMatchesNameAccountNumberOrExternalId() {
        assertEquals(listOf("Zeta"), visible(CenterListState(query = "zet")))
        assertEquals(listOf("alpha"), visible(CenterListState(query = "C1")))
        assertEquals(listOf("alpha"), visible(CenterListState(query = "cen-002")))
    }

    @Test
    fun officeFilterAndSearchCompose() {
        assertEquals(listOf("Mid"), visible(CenterListState(selectedOffices = setOf("Branch A"), query = "mid")))
    }

    @Test
    fun theStatusChipFiltersButItsCountsFollowOnlySearchAndOffice() {
        val view = rows.viewFor(CenterListState(status = StatusFilter.Pending))
        assertEquals(listOf("Mid"), view.rows.map { it.name })
        assertEquals(
            mapOf(StatusFilter.All to 3, StatusFilter.Active to 2, StatusFilter.Pending to 1, StatusFilter.Closed to 0),
            view.counts,
        )
        assertEquals(1, rows.viewFor(CenterListState(selectedOffices = setOf("Branch B"))).counts[StatusFilter.All])
    }

    @Test
    fun activationDateSortPutsTheNewestFirstAndPendingLast() {
        val dated = listOf(
            center(1, name = "Feb 2024", activationDate = listOf(2024, 2, 12)),
            center(2, name = "Pending", status = "pending"),
            center(3, name = "Sep 2024", activationDate = listOf(2024, 9, 10)),
        )
        assertEquals(
            listOf("Sep 2024", "Feb 2024", "Pending"),
            dated.filteredFor(CenterListState(sort = CenterSort.ActivationDate)).map { it.name },
        )
    }

    @Test
    fun theOfficeLineShowsOnlyWhenTheRowsSpanMoreThanOneOffice() {
        val view = rows.viewFor(CenterListState(selectedOffices = setOf("Branch A")))
        // Offices come from every loaded row, so a filter never hides its own chips.
        assertEquals(listOf("Branch A", "Branch B"), view.offices)
        assertTrue(view.showOffice)
        assertFalse(rows.take(1).viewFor(CenterListState()).showOffice)
    }

    @Test
    fun aFilterMatchingNothingIsContentWithNoRowsNotEmpty() = runTest {
        // "No centers at all" is ScreenState.Empty; "your filter excluded everyone" is Content with
        // zero rows and a total — so the screen says "No centers match" and offers Clear filters.
        val rendered = ScreenState.Content(rows).rendered(CenterListState(query = "no-such-center"))
        val view = assertIs<ScreenState.Content<CenterListView>>(rendered).data
        assertTrue(view.rows.isEmpty())
        assertEquals(3, view.total)

        val nothingLoaded: ScreenState<List<Center>> = ScreenState.Empty
        assertIs<ScreenState.Empty>(nothingLoaded.rendered(CenterListState()))
    }

    @Test
    fun loadingAndErrorPassThroughUntouched() = runTest {
        val ui = CenterListState(query = "x")
        val loading: ScreenState<List<Center>> = ScreenState.Loading
        assertIs<ScreenState.Loading>(loading.rendered(ui))
        val boom: ScreenState<List<Center>> = ScreenState.Error(RuntimeException("boom"))
        // A filter must not turn a failed load into anything else — that would hide the failure.
        assertIs<ScreenState.Error>(boom.rendered(ui))
    }
}
