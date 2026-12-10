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

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kpt.core.model.search.GlobalSearchKey
import kpt.core.model.search.SearchHit
import kpt.core.model.search.SearchStatus
import kpt.core.model.search.SearchType
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse
import kotlin.test.Test
import kotlin.test.assertEquals

class GlobalSearchStoreTest {

    private val key = GlobalSearchKey("Laks", setOf(SearchType.CLIENT, SearchType.LOAN))
    private val lakshmiOnDevice = SearchHit(
        SearchType.CLIENT,
        12,
        "Lakshmi Devi",
        "000000012",
        "Rampur Centre",
        "CENTRAL",
        SearchStatus.ACTIVE,
        true,
    )
    private val lakshmiFromServer = SearchHit(
        SearchType.CLIENT,
        12,
        "Lakshmi Devi",
        "000000012",
        "Head Office",
        null,
        SearchStatus.ACTIVE,
    )
    private val bai = SearchHit(
        SearchType.CLIENT,
        47,
        "Lakshmi Bai",
        "000000047",
        "Head Office",
        status = SearchStatus.PENDING,
    )
    private val loan = SearchHit(SearchType.LOAN, 4521, "Business loan", "000004521", "Lakshmi Devi")
    private val device = MutableStateFlow(listOf(lakshmiOnDevice))
    private var asked = 0

    private val store = globalSearchStore(
        fetch = {
            asked++
            listOf(loan, lakshmiFromServer, bai)
        },
        onDevice = { device },
    )

    @Test
    fun theDeviceAnswersFirstThenTheServerJoinsWithoutMovingIt() = runTest {
        val answers = store.stream(StoreReadRequest.cached(key, refresh = true))
            .filterIsInstance<StoreReadResponse.Data<List<SearchHit>>>()
            .take(2)
            .toList()
            .map { it.value }

        assertEquals(listOf(lakshmiOnDevice), answers[0])
        // The device row keeps its place and its office; the server's own rows follow, clients before loans.
        assertEquals(
            listOf(lakshmiFromServer.copy(officeName = "CENTRAL", onDevice = true), bai, loan),
            answers[1],
        )
        assertEquals(1, asked)
    }

    @Test
    fun aDownloadLandingWhileSearchingShowsAtOnce() = runTest {
        val answers = store.stream(StoreReadRequest.localOnly(key))
            .filterIsInstance<StoreReadResponse.Data<List<SearchHit>>>()
        assertEquals(listOf(lakshmiOnDevice), answers.first().value)
        device.value = listOf(lakshmiOnDevice, bai.copy(onDevice = true))
        assertEquals(2, answers.first { it.value.size == 2 }.value.size)
        assertEquals(0, asked)
    }
}
