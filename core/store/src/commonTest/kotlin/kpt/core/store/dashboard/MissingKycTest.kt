/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.dashboard

import kotlinx.serialization.builtins.ListSerializer
import kpt.core.database.cache.entity.ApiResponseCacheEntity
import kpt.core.model.client.Client
import kpt.core.model.objects.noncoreobjects.Identifier
import kpt.core.store.cache.cacheJson
import kotlin.test.Test
import kotlin.test.assertEquals

class MissingKycTest {

    private fun client(id: Int, staffId: Int = 1, officeId: Int = 1, active: Boolean = true) = ApiResponseCacheEntity(
        cacheKey = "clientGetClient:$id",
        payload = cacheJson.encodeToString(
            Client.serializer(),
            Client(id = id, staffId = staffId, officeId = officeId, active = active),
        ),
        fetchedAtMs = 0,
    )

    private fun identifiers(clientId: Int, count: Int) = ApiResponseCacheEntity(
        cacheKey = "clientGetClientListIdentifiers:$clientId",
        payload = cacheJson.encodeToString(
            ListSerializer(Identifier.serializer()),
            List(count) { Identifier(id = it + 1, documentKey = "K$it") },
        ),
        fetchedAtMs = 0,
    )

    @Test
    fun countsTheOfficersActiveClientsWhoseDownloadedIdentifiersAreEmpty() {
        // 1 has no identifier; 2 has one; 3 is not active; 4 is someone else's; 5's were never downloaded.
        val clients = listOf(client(1), client(2), client(3, active = false), client(4, staffId = 9), client(5))
        val ids = listOf(identifiers(1, 0), identifiers(2, 1), identifiers(3, 0), identifiers(4, 0))
        assertEquals(listOf(1L), missingKyc(MissingKycKey(officeId = 1, staffId = 1), clients, ids).map { it.id })
    }

    @Test
    fun withoutAStaffIdTheWholeOfficeCounts() {
        val clients = listOf(client(1, staffId = 1), client(2, staffId = 2), client(3, officeId = 7))
        val ids = listOf(identifiers(1, 0), identifiers(2, 0), identifiers(3, 0))
        val found = missingKyc(MissingKycKey(officeId = 1, staffId = null), clients, ids)
        assertEquals(setOf(1L, 2L), found.map { it.id }.toSet())
    }
}
