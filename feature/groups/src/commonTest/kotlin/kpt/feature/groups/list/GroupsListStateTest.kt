/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.groups.list

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kpt.core.base.store.screen.ScreenState
import kpt.core.model.group.Group
import kpt.core.ui.portfolio.StatusFilter
import kpt.feature.groups.testing.group
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The derived view is the whole of this screen's logic, so it is tested directly rather than
 * through the ViewModel — there is no stream behaviour here to exercise.
 */
class GroupsListStateTest {

    private val rows = listOf(
        group(1, name = "Zeta", accountNo = "C9", officeName = "Branch A"),
        group(2, name = "alpha", accountNo = "C1", officeName = "Branch B", externalId = "GRP-007"),
        group(3, name = "Mid", accountNo = "C5", officeName = "Branch A"),
    )

    private fun visible(ui: GroupsListState, from: List<Group> = rows) = from.viewFor(ui).rows.map { it.name }

    /** The state the screen renders: the ViewModel's exact Flow pipeline, over one emission. */
    private suspend fun ScreenState<List<Group>>.rendered(ui: GroupsListState) =
        flowOf(this).applyFilters(flowOf(ui)).first()

    @Test
    fun sortByNameIsCaseInsensitive() {
        // "alpha" lowercase must sort BEFORE "Mid" and "Zeta"; a raw sort buries lowercase names.
        assertEquals(listOf("alpha", "Mid", "Zeta"), visible(GroupsListState(sort = GroupsSort.Name)))
    }

    @Test
    fun searchMatchesNameAccountNumberOrExternalId() {
        assertEquals(listOf("Zeta"), visible(GroupsListState(query = "zet")))
        assertEquals(listOf("alpha"), visible(GroupsListState(query = "C1")))
        assertEquals(listOf("alpha"), visible(GroupsListState(query = "grp-007")))
    }

    @Test
    fun officeFilterAndSearchCompose() {
        val ui = GroupsListState(selectedOffices = setOf("Branch A"), query = "mid")
        assertEquals(listOf("Mid"), visible(ui))
    }

    @Test
    fun theStatusChipFiltersButItsCountsFollowOnlySearchAndOffice() {
        val mixed = listOf(
            group(1, name = "Ana", status = "active"),
            group(2, name = "Bea", status = "active"),
            group(3, name = "Carmen", status = "pending"),
            group(4, name = "Dora", status = "closed", officeName = "Branch B"),
        )
        val view = mixed.viewFor(GroupsListState(status = StatusFilter.Pending))
        assertEquals(listOf("Carmen"), view.rows.map { it.name })
        // Picking Pending never zeroes Active: a chip always predicts what tapping it shows.
        assertEquals(
            mapOf(StatusFilter.All to 4, StatusFilter.Active to 2, StatusFilter.Pending to 1, StatusFilter.Closed to 1),
            view.counts,
        )
        val narrowed = mixed.viewFor(GroupsListState(selectedOffices = setOf("Branch B")))
        assertEquals(1, narrowed.counts[StatusFilter.All])
        assertEquals(1, narrowed.counts[StatusFilter.Closed])
    }

    @Test
    fun activationDateSortPutsTheNewestFirstAndPendingLast() {
        val dated = listOf(
            group(1, name = "Feb 2024", activationDate = listOf(2024, 2, 12)),
            group(2, name = "Pending", status = "pending"),
            group(3, name = "Sep 2024", activationDate = listOf(2024, 9, 10)),
        )
        assertEquals(
            listOf("Sep 2024", "Feb 2024", "Pending"),
            visible(GroupsListState(sort = GroupsSort.ActivationDate), dated),
        )
    }

    @Test
    fun officesComeFromEveryLoadedRowAndTheOfficeLineNeedsMoreThanOne() {
        val view = rows.viewFor(GroupsListState(selectedOffices = setOf("Branch A")))
        assertEquals(listOf("Branch A", "Branch B"), view.offices)
        assertTrue(view.showOffice)
        assertFalse(rows.take(1).viewFor(GroupsListState()).showOffice)
    }

    @Test
    fun aFilterMatchingNothingIsContentWithNoRowsNotEmpty() = runTest {
        // "No groups at all" is ScreenState.Empty; "your filter excluded everyone" is Content with
        // zero rows and a total — so the screen can say "No groups match" and offer Clear filters.
        val rendered = ScreenState.Content(rows).rendered(GroupsListState(query = "no-such-group"))
        val view = assertIs<ScreenState.Content<GroupsListView>>(rendered).data
        assertTrue(view.rows.isEmpty())
        assertEquals(3, view.total)

        val nothingLoaded: ScreenState<List<Group>> = ScreenState.Empty
        assertIs<ScreenState.Empty>(nothingLoaded.rendered(GroupsListState()))
    }

    @Test
    fun loadingAndErrorPassThroughUntouched() = runTest {
        val ui = GroupsListState(query = "x")
        val loading: ScreenState<List<Group>> = ScreenState.Loading
        assertIs<ScreenState.Loading>(loading.rendered(ui))
        val boom: ScreenState<List<Group>> = ScreenState.Error(RuntimeException("boom"))
        // A filter must not turn a failed load into "Empty" — that would hide the failure.
        assertIs<ScreenState.Error>(boom.rendered(ui))
    }

    @Test
    fun isFilteringCountsStatusButNotSort() {
        assertFalse(GroupsListState(sort = GroupsSort.Name).isFiltering)
        assertTrue(GroupsListState(status = StatusFilter.Closed).isFiltering)
    }
}
