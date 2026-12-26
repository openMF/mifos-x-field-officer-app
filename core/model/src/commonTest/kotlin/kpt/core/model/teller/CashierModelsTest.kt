/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.teller

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CashierModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun decodesFineract117SummaryAndPagedTransactions() {
        val wire = """
            {
              "sumCashAllocation": 7000.0,
              "sumInwardCash": 1200.0,
              "sumOutwardCash": 500.0,
              "sumCashSettlement": 50.0,
              "netCash": 7650.0,
              "officeName": "Head Office",
              "tellerId": 1,
              "tellerName": "Teller 1",
              "cashierId": 4,
              "cashierName": "Asha",
              "cashierTransactions": {
                "totalFilteredRecords": 2,
                "pageItems": [
                  {
                    "id": 10,
                    "cashierId": 4,
                    "txnType": { "id": 101, "value": "Allocate Cash" },
                    "txnAmount": 7000.0,
                    "txnDate": [2026, 12, 20],
                    "txnNote": "Opening float",
                    "currencyCode": "USD"
                  },
                  {
                    "id": 11,
                    "cashierId": 4,
                    "txnType": { "id": 104, "value": "Cash Out" },
                    "txnAmount": 500.0,
                    "txnDate": "2026-12-22",
                    "txnNote": "Loan disbursal",
                    "currencyCode": "USD"
                  }
                ]
              }
            }
        """.trimIndent()

        val decoded = json.decodeFromString<CashierTransactionsWithSummary>(wire)
        assertEquals(7000.0, decoded.sumCashAllocation)
        assertEquals(7650.0, decoded.netCash)
        assertEquals("Teller 1", decoded.tellerName)
        assertEquals(2, decoded.cashierTransactions.size)
        assertEquals("2026-12-20", decoded.cashierTransactions[0].txnDate)
        assertTrue(decoded.cashierTransactions[0].txnType!!.isInflow)
        assertFalse(decoded.cashierTransactions[0].txnType!!.isOutflow)
        assertEquals("2026-12-22", decoded.cashierTransactions[1].txnDate)
        assertTrue(decoded.cashierTransactions[1].txnType!!.isOutflow)
    }

    @Test
    fun decodesLegacyArrayTransactionsAndEpochMillisDate() {
        val wire = """
            {
              "sumCashAllocation": 1000.0,
              "netCash": 1000.0,
              "cashierTransactions": [
                {
                  "id": 2,
                  "txnType": { "id": 103, "value": "Cash In" },
                  "txnAmount": 250.5,
                  "txnDate": 1766188800000
                }
              ]
            }
        """.trimIndent()

        val decoded = json.decodeFromString<CashierTransactionsWithSummary>(wire)
        assertEquals(1, decoded.cashierTransactions.size)
        assertEquals("2025-12-20", decoded.cashierTransactions.single().txnDate)
        assertTrue(decoded.cashierTransactions.single().txnType!!.isInflow)
    }

    @Test
    fun decodesCashierTransactionPageFromBothObjectAndArray() {
        val pagedWire = """{"totalFilteredRecords":1,"pageItems":[{"id":1,"txnAmount":50.0,"txnDate":[2026,5,3]}]}"""
        val arrayWire = """[{"id":2,"txnAmount":75.0,"txnDate":[2026,5,4]}]"""

        val paged = json.decodeFromString<CashierTransactionPage>(pagedWire)
        val array = json.decodeFromString<CashierTransactionPage>(arrayWire)

        assertEquals(1, paged.transactions.size)
        assertEquals("2026-05-03", paged.transactions.single().txnDate)
        assertEquals(1, array.transactions.size)
        assertEquals("2026-05-04", array.transactions.single().txnDate)
    }
}
