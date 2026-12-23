/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.datastore.collect

import com.russhwolf.settings.MapSettings
import kpt.core.model.collectionsheet.RunRepayment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CollectionLogStoreTest {

    private val plain = MapSettings()

    private fun store() = SettingsCollectionLogStore(plainSettings = plain)

    private fun visit(clientId: Int, amount: Double) = RunRepayment(
        loanId = clientId * 10,
        clientId = clientId,
        amount = amount,
        due = 4000.0,
        clientName = "C$clientId",
    )

    @Test
    fun aDaysVisitsAddUpAndSurviveARestart() {
        store().add("2026-12-10", listOf(visit(1, 4000.0)))
        store().add("2026-12-10", listOf(visit(2, 0.0)))
        store().add("2026-12-09", listOf(visit(3, 100.0)))

        assertEquals(listOf(1, 2), store().visits("2026-12-10").map { it.clientId })
        assertEquals("C1", store().visits("2026-12-10").first().clientName)
        assertEquals(listOf(3), store().visits("2026-12-09").map { it.clientId })
    }

    @Test
    fun onlyTheLastFourteenDaysAreKept() {
        (1..16).forEach { d -> store().add("2026-11-${d.toString().padStart(2, '0')}", listOf(visit(d, 1.0))) }

        assertTrue(store().visits("2026-11-01").isEmpty())
        assertTrue(store().visits("2026-11-02").isEmpty())
        assertEquals(1, store().visits("2026-11-03").size)
        assertEquals(1, store().visits("2026-11-16").size)
    }

    @Test
    fun clearForgetsEveryDay() {
        store().add("2026-12-10", listOf(visit(1, 4000.0)))
        store().clear()

        assertTrue(store().visits("2026-12-10").isEmpty())
        assertTrue(plain.keys.isEmpty())
    }
}
