/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.home.dashboard

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.testing.FakeDashboardRepository
import kpt.core.data.testing.FakeSessionRepository
import kpt.core.model.dashboard.DashboardClient
import kpt.core.model.dashboard.DashboardUser
import kpt.core.model.objects.users.User
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PendingClientsTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val pending = listOf(
        DashboardClient(7, "Ana Ruiz", "000000007", "CENTRAL"),
        DashboardClient(9, "Luis Paz", "000000009", "CENTRAL"),
    )

    @Test
    fun listsTheOfficesClientsPendingActivation() = runTest(dispatcher) {
        val dashboard = FakeDashboardRepository(clientsByStatus = mapOf("pending" to pending))
        val vm = PendingClientsViewModel(FakeSessionRepository(User(userId = 32, officeId = 1)), dashboard)
        val state = vm.state.first { it is ScreenState.Content }
        assertEquals(pending, (state as ScreenState.Content).data)
        // The same list the Home count reads: the user's office, status "pending".
        assertTrue("clientList:pending" in dashboard.requested)
    }

    @Test
    fun noPendingClientIsAnEmptyListNotAnError() = runTest(dispatcher) {
        val session = FakeSessionRepository(User(userId = 32, officeId = 1))
        val vm = PendingClientsViewModel(session, FakeDashboardRepository())
        assertEquals(ScreenState.Empty, vm.state.first { it !is ScreenState.Loading })
    }

    @Test
    fun missingKycListsTheOfficersClientsWithoutAnIdentifier() = runTest(dispatcher) {
        val dashboard = FakeDashboardRepository(user = DashboardUser(id = 32, staffId = 4), missingKyc = pending)
        val vm = MissingKycViewModel(FakeSessionRepository(User(userId = 32, officeId = 1)), dashboard)
        val state = vm.state.first { it is ScreenState.Content }
        assertEquals(pending, (state as ScreenState.Content).data)
        // The same book the Home count reads: this officer's clients in their office.
        assertTrue("missingKyc:1:4" in dashboard.requested)
    }
}
