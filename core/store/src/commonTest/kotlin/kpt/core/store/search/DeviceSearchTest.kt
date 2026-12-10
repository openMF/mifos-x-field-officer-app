/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.search

import kpt.core.model.center.Center
import kpt.core.model.client.Client
import kpt.core.model.client.ClientAccounts
import kpt.core.model.client.ClientStatus
import kpt.core.model.group.Group
import kpt.core.model.loan.LoanAccount
import kpt.core.model.loan.LoanStatus
import kpt.core.model.savings.SavingsAccount
import kpt.core.model.savings.SavingsAccountStatus
import kpt.core.model.search.GlobalSearchKey
import kpt.core.model.search.SearchHit
import kpt.core.model.search.SearchStatus
import kpt.core.model.search.SearchType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeviceSearchTest {

    private val lakshmi = Client(
        id = 12,
        accountNo = "000000012",
        displayName = "Lakshmi Devi",
        groupName = "Rampur Centre",
        officeName = "CENTRAL",
        mobileNo = "9876501234",
        status = ClientStatus(code = "clientStatusType.active"),
    )
    private val meena = Client(id = 13, accountNo = "000000013", displayName = "Meena Kumari")
    private val accounts = mapOf(
        12 to ClientAccounts(
            loanAccounts = listOf(
                LoanAccount(
                    id = 4521,
                    accountNo = "000004521",
                    productName = "Business loan",
                    status = LoanStatus(code = "loanStatusType.active"),
                ),
            ),
            savingsAccounts = listOf(
                SavingsAccount(
                    id = 7812,
                    accountNo = "000007812",
                    productName = "Voluntary savings",
                    status = SavingsAccountStatus(code = "savingsAccountStatusType.submitted.and.pending.approval"),
                ),
            ),
        ),
    )
    private val shg = Group(
        id = 203,
        accountNo = "000000203",
        name = "Lakshmi Self-Help Group",
        centerName = "Rampur Centre",
    )
    private val rampur = Center(id = 3, accountNo = "000000003", name = "Rampur Centre", officeName = "CENTRAL")

    private fun search(query: String, vararg types: SearchType) =
        deviceHits(GlobalSearchKey(query, types.toSet()), listOf(lakshmi, meena), accounts, listOf(shg), listOf(rampur))

    @Test
    fun clientsAndGroupsMatchByNameAnyCaseAndCarryWhatTheDeviceKnows() {
        assertEquals(
            listOf(
                SearchHit(
                    SearchType.CLIENT,
                    12,
                    "Lakshmi Devi",
                    "000000012",
                    "Rampur Centre",
                    "CENTRAL",
                    SearchStatus.ACTIVE,
                    onDevice = true,
                ),
                SearchHit(
                    SearchType.GROUP,
                    203,
                    "Lakshmi Self-Help Group",
                    "000000203",
                    "Rampur Centre",
                    onDevice = true,
                ),
            ),
            search("laks", SearchType.CLIENT, SearchType.GROUP),
        )
    }

    @Test
    fun accountNumbersAndPhonesMatchToo() {
        assertEquals(listOf("Lakshmi Devi"), search("98765", SearchType.CLIENT).map { it.name })
        assertEquals(listOf("Business loan"), search("4521", SearchType.LOAN).map { it.name })
        assertEquals(listOf("Rampur Centre"), search("000000003", SearchType.CENTRE).map { it.name })
    }

    @Test
    fun aClientsAccountsAnswerToTheirClientsName() {
        assertEquals(
            listOf(
                SearchHit(
                    SearchType.LOAN,
                    4521,
                    "Business loan",
                    "000004521",
                    "Lakshmi Devi",
                    "CENTRAL",
                    SearchStatus.ACTIVE,
                    onDevice = true,
                ),
                SearchHit(
                    SearchType.SAVINGS,
                    7812,
                    "Voluntary savings",
                    "000007812",
                    "Lakshmi Devi",
                    "CENTRAL",
                    SearchStatus.PENDING,
                    onDevice = true,
                ),
            ),
            search("Lakshmi", SearchType.LOAN, SearchType.SAVINGS),
        )
    }

    @Test
    fun unaskedTypesAndShortQueriesFindNothing() {
        val clientsAndGroups = search("Rampur", SearchType.CLIENT, SearchType.GROUP)
        assertEquals(emptyList(), clientsAndGroups.filter { it.type == SearchType.CENTRE })
        assertEquals(emptyList(), search("L", *SearchType.entries.toTypedArray()))
    }

    @Test
    fun fineractStatusCodesBecomeTheThreeChips() {
        assertEquals(SearchStatus.ACTIVE, SearchStatus.of("clientStatusType.active"))
        assertEquals(SearchStatus.PENDING, SearchStatus.of("loanStatusType.approved"))
        assertEquals(SearchStatus.CLOSED, SearchStatus.of("loanStatusType.closed.obligations.met"))
        assertEquals(SearchStatus.CLOSED, SearchStatus.of("clientStatusType.rejected"))
        assertNull(SearchStatus.of("loanStatusType.invalid"))
    }
}
