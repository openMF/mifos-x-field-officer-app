/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
@file:OptIn(
    kpt.core.base.store.screen.ExperimentalScreenDataStreamTestingApi::class,
    kpt.core.data.testing.ExperimentalDataTestingApi::class,
)

package kpt.feature.client.createnew

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kpt.core.base.store.screen.ScreenState
import kpt.core.data.testing.FakeClientCommandRepository
import kpt.core.data.testing.FakeClientRepository
import kpt.core.data.testing.FakeFormDraftRepository
import kpt.core.data.testing.FakeSessionRepository
import kpt.core.model.client.AddressConfiguration
import kpt.core.model.client.AddressTemplate
import kpt.core.model.client.ClientsTemplate
import kpt.core.model.client.OfficeOptions
import kpt.core.model.client.StaffOptions
import kpt.core.model.objects.users.User
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The create form pre-selects the signed-in officer's OWN office and staff from the client template
 * — exactly like the Mifos web Create Client form. Without it a client created in the natural flow
 * is filed unassigned (`staffId = null`) and never appears in the officer's own staff-scoped roster.
 */
class CreateNewClientPrefillTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    // officeId = 1 is the signed-in user's own office; staff id 2 is the signed-in Field Officer.
    private val template = ClientsTemplate(
        officeId = 1,
        officeOptions = listOf(OfficeOptions(id = 1, name = "CENTRAL"), OfficeOptions(id = 5, name = "Bhopal")),
        staffOptions = listOf(
            StaffOptions(id = 2, displayName = "Mifos Bank 1, Field Officer"),
            StaffOptions(id = 3, displayName = "Mifos Bank 1, Teller"),
        ),
    )

    private fun viewModel(user: User) = CreateNewClientViewModel(
        clients = FakeClientRepository(
            clientsTemplate = MutableStateFlow(ScreenState.Content(template)),
            // Address block off — not under test, but the VM reads both streams.
            addressConfiguration = MutableStateFlow(ScreenState.Content(AddressConfiguration(enabled = false))),
            addressTemplate = MutableStateFlow(ScreenState.Content(AddressTemplate())),
        ),
        commands = FakeClientCommandRepository(),
        drafts = FakeFormDraftRepository(),
        sessionRepository = FakeSessionRepository(user),
    )

    @Test
    fun aStaffLinkedOfficerPrefillsOwnOfficeAndStaff() = runTest {
        val vm = viewModel(User(userId = 10, officeId = 1, staffId = 2))
        advanceUntilIdle()

        val choices = vm.stateFlow.value.choices
        assertEquals(1, choices[CreateClientField.OFFICE]?.id, "office defaults to template.officeId")
        assertEquals(2, choices[CreateClientField.STAFF]?.id, "staff defaults to the signed-in officer")
    }

    @Test
    fun anAdminWithNoStaffLinkPrefillsOfficeOnly() = runTest {
        val vm = viewModel(User(userId = 10, officeId = 1, staffId = null))
        advanceUntilIdle()

        val choices = vm.stateFlow.value.choices
        assertEquals(1, choices[CreateClientField.OFFICE]?.id)
        assertNull(choices[CreateClientField.STAFF], "no staff link → no staff default")
    }

    @Test
    fun aManualPickIsNotOverwritten() = runTest {
        val vm = viewModel(User(userId = 10, officeId = 1, staffId = 2))
        // Pick a different staff BEFORE the seed resolves; the officer default must not clobber it.
        vm.trySendAction(CreateNewClientAction.OnOptionSelected(CreateClientField.STAFF, ClientOption(3, "Teller")))
        advanceUntilIdle()

        assertEquals(3, vm.stateFlow.value.choices[CreateClientField.STAFF]?.id, "manual pick wins")
    }
}
