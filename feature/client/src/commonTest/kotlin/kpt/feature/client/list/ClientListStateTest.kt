/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.client.list

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kpt.core.base.store.screen.ScreenState
import kpt.core.model.client.Client
import kpt.core.model.client.ClientStatus
import kpt.core.ui.portfolio.StatusFilter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Locks the derived list view.
 *
 * The original kept `clients` and `unfilteredClients` side by side, sorted the former and filtered the
 * latter. These tests pin the behaviour that arrangement could not give: filter and sort composing in
 * one direction, and an empty RESULT being distinguishable from an empty DATASET.
 */
class ClientListStateTest {

    private fun client(
        id: Int,
        name: String,
        account: String? = null,
        office: String? = "Head Office",
        status: String = "active",
        externalId: String? = null,
        activation: List<Int?> = emptyList(),
    ) = Client(
        id = id,
        displayName = name,
        accountNo = account,
        officeName = office,
        externalId = externalId,
        activationDate = activation,
        status = ClientStatus(code = "clientStatusType.$status", value = status),
    )

    private fun visible(vararg clients: Client, ui: ClientListState = ClientListState()) =
        clients.toList().viewFor(ui).rows.map { it.displayName }

    /** The state the screen renders: the ViewModel's exact Flow pipeline, over one emission. */
    private suspend fun ScreenState<List<Client>>.rendered(ui: ClientListState) =
        flowOf(this).applyFilters(flowOf(ui)).first()

    @Test
    fun filterAndSortCompose() {
        // The original applied sort to the filtered list and filter to the unfiltered one, so doing
        // both silently dropped the sort. Here one derived view does both, in a fixed order.
        val rows = arrayOf(
            client(1, "Zara", office = "Branch A"),
            client(2, "Amit", office = "Branch B"),
            client(3, "Meera", office = "Branch A"),
        )
        val ui = ClientListState(selectedOffices = setOf("Branch A"), sort = ClientSort.Name)
        assertEquals(listOf("Meera", "Zara"), visible(*rows, ui = ui))
    }

    @Test
    fun aFilterThatMatchesNothingIsContentWithNoRowsNotEmpty() = runTest {
        // "No clients at all" is ScreenState.Empty; "your filter excluded everyone" is Content with
        // zero rows and a total — so the screen can say "No clients match" and offer Clear filters.
        val rendered = ScreenState.Content(listOf(client(1, "Zara"))).rendered(
            ClientListState(selectedOffices = setOf("Nowhere")),
        )
        val view = assertIs<ScreenState.Content<ClientListView>>(rendered).data
        assertTrue(view.rows.isEmpty())
        assertEquals(1, view.total)

        val nothingLoaded: ScreenState<List<Client>> = ScreenState.Empty
        assertIs<ScreenState.Empty>(nothingLoaded.rendered(ClientListState()))
    }

    @Test
    fun searchMatchesNameAccountNumberOrExternalIdCaseInsensitively() {
        val rows = arrayOf(
            client(1, "María Guadalupe Hernández López", account = "000000001", externalId = "HELM850312MDFRPR01"),
            client(2, "Rosa Martínez Cruz", account = "000000002"),
        )
        assertEquals(listOf("Rosa Martínez Cruz"), visible(*rows, ui = ClientListState(query = "martínez")))
        assertEquals(listOf("Rosa Martínez Cruz"), visible(*rows, ui = ClientListState(query = "002")))
        assertEquals(
            listOf("María Guadalupe Hernández López"),
            visible(*rows, ui = ClientListState(query = "helm850312")),
        )
    }

    @Test
    fun theStatusChipFiltersButItsCountsFollowOnlySearchAndOffice() {
        val rows = listOf(
            client(1, "Ana", status = "active"),
            client(2, "Bea", status = "active"),
            client(3, "Carmen", status = "pending"),
            client(4, "Dora", status = "closed", office = "Branch B"),
        )
        val view = rows.viewFor(ClientListState(status = StatusFilter.Pending))
        assertEquals(listOf("Carmen"), view.rows.map { it.displayName })
        // Picking Pending never zeroes Active: a chip always predicts what tapping it shows.
        assertEquals(
            mapOf(StatusFilter.All to 4, StatusFilter.Active to 2, StatusFilter.Pending to 1, StatusFilter.Closed to 1),
            view.counts,
        )

        val narrowed = rows.viewFor(ClientListState(selectedOffices = setOf("Branch B")))
        assertEquals(1, narrowed.counts[StatusFilter.All])
        assertEquals(1, narrowed.counts[StatusFilter.Closed])
    }

    @Test
    fun activationDateSortPutsTheNewestFirstAndPendingLast() {
        val rows = arrayOf(
            client(1, "Feb 2024", activation = listOf(2024, 2, 12)),
            client(2, "Pending", status = "pending"),
            client(3, "Sep 2024", activation = listOf(2024, 9, 10)),
        )
        assertEquals(
            listOf("Sep 2024", "Feb 2024", "Pending"),
            visible(*rows, ui = ClientListState(sort = ClientSort.ActivationDate)),
        )
    }

    @Test
    fun officesComeFromEveryLoadedRowSoAFilterNeverHidesItsOwnChips() {
        val rows = listOf(
            client(1, "A", office = "Branch B"),
            client(2, "B", office = "Branch A"),
            client(3, "C", office = "Branch A"),
        )
        val view = rows.viewFor(ClientListState(selectedOffices = setOf("Branch A")))
        assertEquals(listOf("Branch A", "Branch B"), view.offices)
        assertTrue(view.showOffice)
        assertFalse(rows.take(1).viewFor(ClientListState()).showOffice)
    }

    @Test
    fun loadingAndErrorPassThroughUntouchedByFilters() = runTest {
        // A filter must not turn a failed load into "Empty" — that would hide the failure.
        val error: ScreenState<List<Client>> = ScreenState.Error(RuntimeException("boom"))
        assertIs<ScreenState.Error>(error.rendered(ClientListState(selectedOffices = setOf("Branch A"))))

        val loading: ScreenState<List<Client>> = ScreenState.Loading
        assertIs<ScreenState.Loading>(loading.rendered(ClientListState(query = "x")))
    }

    @Test
    fun aMexicanMobileIsGroupedTwoFourFour() {
        assertEquals("55 1234 5678", formatMobile("5512345678"))
        assertEquals("+1 202 555 0100", formatMobile("+1 202 555 0100"))
    }
}
