/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.collectionsheet

import kotlinx.serialization.json.Json
import kpt.core.model.objects.collectionsheets.LoanCollectionSheet
import kotlin.test.Test
import kotlin.test.assertEquals

class IndividualSheetDecodingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun theIndividualSheetHasNoTotalSoWhatIsOwedIsPrincipalInterestAndFees() {
        // Loan 3 of the mifos-bank-1 gateway's individual sheet for office 1 on 10 December 2026, as sent:
        // principalDue is already net of payments (it equals the loan's principalOverdue); there is no totalDue.
        val loan = json.decodeFromString<IndividualCollectionSheet>(
            """
            {"dueDate":"2026-12-10","clients":[{"clientId":5,"clientName":"Lakshmi","loans":[{
              "loanId":3,"accountId":"000000003","productShortName":"MT01","productId":1,"accountStatusId":300,
              "principalDue":19985.06,"principalPaid":1925.03,"interestDue":2664.94,"interestPaid":339.97,
              "feeDue":12.5,"feePaid":0.0,"currency":{"code":"MXN","displaySymbol":"$"}}]}]}
            """.trimIndent(),
        ).clients!!.single().loans!!.single()

        assertEquals(0.0, loan.totalDue)
        assertEquals(22662.5, loan.amountDue, 0.001)
    }

    @Test
    fun aCentreSheetsOwnTotalIsKept() {
        assertEquals(120.0, LoanCollectionSheet(totalDue = 120.0, principalDue = 90.0, interestDue = 20.0).amountDue)
    }
}
