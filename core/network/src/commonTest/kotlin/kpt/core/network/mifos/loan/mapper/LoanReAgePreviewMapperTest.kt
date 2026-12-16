/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.loan.mapper

import kotlinx.serialization.json.Json
import kpt.core.network.mifos.loan.dto.LoanReAgePreviewDto
import kotlin.test.Test
import kotlin.test.assertEquals

class LoanReAgePreviewMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun decodesIsoStringAndArrayPeriodDatesIntoDomainSchedule() {
        val raw = """
            {
              "currency": {
                "code": "USD",
                "decimalPlaces": 2,
                "inMultiplesOf": 0,
                "displayLabel": "[USD]"
              },
              "loanTermInDays": 531,
              "totalPrincipalExpected": 1000.0,
              "totalInterestCharged": 150.86,
              "totalRepaymentExpected": 1150.86,
              "totalOutstanding": 1150.86,
              "periods": [
                {
                  "dueDate": "2026-01-01",
                  "principalLoanBalanceOutstanding": 1000.0
                },
                {
                  "period": 1,
                  "fromDate": [2026, 1, 1],
                  "dueDate": "2026-02-01",
                  "obligationsMetOnDate": "2026-12-16",
                  "complete": true,
                  "daysInPeriod": 31,
                  "principalDue": 166.67,
                  "interestDue": 10.0,
                  "totalDueForPeriod": 176.67,
                  "totalOutstandingForPeriod": 176.67
                }
              ]
            }
        """.trimIndent()

        val domain = json.decodeFromString<LoanReAgePreviewDto>(raw).toDomain()

        assertEquals("USD", domain.currency?.code)
        assertEquals(531, domain.loanTermInDays)
        assertEquals(listOf(2026, 1, 1), domain.periods?.get(0)?.dueDate)
        assertEquals(listOf(2026, 1, 1), domain.periods?.get(1)?.fromDate)
        assertEquals(listOf(2026, 2, 1), domain.periods?.get(1)?.dueDate)
        assertEquals(listOf(2026, 12, 16), domain.periods?.get(1)?.obligationsMetOnDate)
        assertEquals(176.67, domain.periods?.get(1)?.totalDueForPeriod)
    }
}
