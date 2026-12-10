/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.collectionsheet.ui.run

import kpt.core.base.store.screen.ScreenState
import kpt.core.model.collectionsheet.RunKind
import kpt.feature.collectionsheet.ui.today.Amount
import kpt.feature.collectionsheet.ui.today.LoanDue
import kpt.feature.collectionsheet.ui.today.PersonDue
import kotlin.test.Test
import kotlin.test.assertEquals

/** The collection receipt: what was taken, from whom, in which currency — and nothing for Not paid. */
class ReceiptTest {

    private val people = listOf(
        PersonDue(5, "Lakshmi Devi", listOf(LoanDue(3, "Business loan", "000004518", 3000.0, "MXN"))),
        PersonDue(6, "Meena Kumari", listOf(LoanDue(6, "Business loan", "000004520", 250.0, "USD"))),
        PersonDue(7, "Asha Singh", listOf(LoanDue(7, "Business loan", "000004521", 4000.0, "MXN"))),
    )

    private val state = CollectionRunState(
        request = RunRequest(RunKind.CENTRE, 1, 11, 1, null, "2026-12-10", "Rampur Centre"),
        sheet = ScreenState.Content(
            RunSheet(people, listOf(PaymentType(1, "Cash"), PaymentType(2, "Transfer")), cashTypeId = 1),
        ),
        marks = mapOf(
            5 to Mark.Paid,
            6 to Mark.Part(mapOf(6 to 100.0), 2, "R-17"),
            7 to Mark.NotPaid,
        ),
    )

    private val issuer = ReceiptIssuer("Mifos Initiative", "+91 90150 90523 · team@mifos.org")

    @Test
    fun oneLinePerLoanRepaidTotalsPerCurrencyAndWhoWasNotPaid() {
        val receipt = state.receipt(issuer, "Rampur Centre", "Thu 10 Dec 2026", "K7Q2")

        assertEquals(issuer, receipt.issuer)
        assertEquals("K7Q2", receipt.reference)
        // Through the app's formatter: a runner's locale writes USD as "$100" or "US$100".
        val pesos = Amount(3000.0, "MXN").formatted()
        val dollars = Amount(100.0, "USD").formatted()
        assertEquals(
            listOf(
                ReceiptLine("Lakshmi Devi", "Business loan #000004518", "Cash", pesos),
                ReceiptLine("Meena Kumari", "Business loan #000004520", "Transfer #R-17", dollars),
            ),
            receipt.lines,
        )
        assertEquals(listOf(pesos, dollars), receipt.totals, "currencies are never added")
        assertEquals(listOf("Asha Singh"), receipt.notPaid)
    }
}
