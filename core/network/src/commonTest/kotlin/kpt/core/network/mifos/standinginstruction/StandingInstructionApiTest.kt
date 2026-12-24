/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.standinginstruction

import de.jensklingenberg.ktorfit.Ktorfit
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kpt.core.base.network.setupDefaultHttpClient
import kpt.core.network.mifos.standinginstruction.api.StandingInstructionApi
import kpt.core.network.mifos.standinginstruction.api.createStandingInstructionApi
import kpt.core.network.mifos.standinginstruction.dto.UpdateStandingInstructionDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StandingInstructionApiTest {
    private suspend fun withApi(
        body: String = """{"totalFilteredRecords":0,"pageItems":[]}""",
        status: HttpStatusCode = HttpStatusCode.OK,
        checkRequest: suspend (HttpRequestData) -> Unit = {},
        call: suspend StandingInstructionApi.() -> Unit,
    ) {
        val engine = MockEngine { request ->
            checkRequest(request)
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val client = HttpClient(engine) {
            setupDefaultHttpClient(baseUrl = "https://example.test/api/v1/")()
        }
        try {
            val api = Ktorfit.Builder().httpClient(client = client).build().createStandingInstructionApi()
            api.call()
            assertEquals(1, engine.requestHistory.size)
        } finally {
            client.close()
            engine.close()
        }
    }

    private suspend fun StandingInstructionApi.listSavingsInstructions() =
        getStandingInstructions(
            clientId = 3L,
            fromAccountId = 42L,
            fromAccountType = 2,
            limit = 14,
            offset = 0,
        )

    @Test
    fun savingsRequestIncludesAccountAndListParameters() = runTest {
        withApi(checkRequest = { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/standinginstructions", request.url.encodedPath)
            val query = request.url.parameters
            assertEquals("3", query["clientId"])
            assertNull(query["clientName"])
            assertEquals("42", query["fromAccountId"])
            assertEquals("2", query["fromAccountType"])
            assertEquals("en", query["locale"])
            assertEquals("dd MMMM yyyy", query["dateFormat"])
            assertEquals("14", query["limit"])
            assertEquals("0", query["offset"])
        }) {
            listSavingsInstructions()
        }
    }

    @Test
    fun missingAccountFiltersAreOmitted() = runTest {
        withApi(checkRequest = { request ->
            assertNull(request.url.parameters["fromAccountId"])
            assertNull(request.url.parameters["fromAccountType"])
        }) {
            getStandingInstructions(3L, fromAccountId = null, fromAccountType = null, limit = 14, offset = 0)
        }
    }

    @Test
    fun decodesInstructionAndPreservesLeadingZeroes() = runTest {
        // Fineract returns date parts on reads and accepts formatted dates on updates.
        val page = """
            {
              "totalFilteredRecords": 1,
              "pageItems": [{
                "id": 3000000000, "amount": 125.5, "validFrom": [2026, 6, 1],
                "fromAccount": {"id": 42, "accountNo": "000042"},
                "toAccount": {"id": 43, "accountNo": "000043"},
                "recurrenceOnMonthDay": [6, 1]
              }]
            }
        """.trimIndent()
        withApi(body = page) {
            val result = listSavingsInstructions()
            assertEquals(1, result.totalFilteredRecords)
            val instruction = result.pageItems.single()
            assertEquals(3_000_000_000L, instruction.id)
            assertEquals(125.5, instruction.amount)
            assertEquals(listOf(2026, 6, 1), instruction.validFrom)
            assertEquals("000042", instruction.fromAccount?.accountNo)
            assertEquals(43L, instruction.toAccount?.id)
            assertEquals("000043", instruction.toAccount?.accountNo)
        }
    }

    @Test
    fun decodesEmptyPage() = runTest {
        withApi {
            val page = listSavingsInstructions()
            assertEquals(0, page.totalFilteredRecords)
            assertTrue(page.pageItems.isEmpty())
        }
    }

    @Test
    fun updateSendsOnlyPopulatedFieldsAsJson() = runTest {
        withApi(body = """{"resourceId":7}""", checkRequest = { request ->
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/api/v1/standinginstructions/7", request.url.encodedPath)
            assertEquals("update", request.url.parameters["command"])
            val expected = """{"amount":"125.50","validFrom":"2026-06-01","dateFormat":"yyyy-MM-dd","locale":"en"}"""
            assertEquals(
                Json.parseToJsonElement(expected),
                Json.parseToJsonElement(request.body.toByteArray().decodeToString()),
            )
        }) {
            updateStandingInstruction(
                7L,
                UpdateStandingInstructionDto(
                    amount = "125.50",
                    validFrom = "2026-06-01",
                    dateFormat = "yyyy-MM-dd",
                    locale = "en",
                ),
            )
        }
    }

    @Test
    fun amountOnlyUpdateOmitsNullFields() = runTest {
        withApi(body = """{"resourceId":7}""", checkRequest = { request ->
            assertEquals("""{"amount":"125"}""", request.body.toByteArray().decodeToString())
        }) {
            updateStandingInstruction(7L, UpdateStandingInstructionDto(amount = "125"))
        }
    }

    @Test
    fun deleteUsesPutWithDeleteCommand() = runTest {
        withApi(body = """{"resourceId":7}""", checkRequest = { request ->
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/api/v1/standinginstructions/7", request.url.encodedPath)
            assertEquals("delete", request.url.parameters["command"])
            assertTrue(request.body.toByteArray().isEmpty())
        }) {
            deleteStandingInstruction(7L)
        }
    }

    @Test
    fun unauthorizedListFailsInsteadOfReturningAnEmptyPage() = runTest {
        withApi(body = """{"status":401}""", status = HttpStatusCode.Unauthorized) {
            val error = assertFailsWith<ClientRequestException> { listSavingsInstructions() }
            assertEquals(HttpStatusCode.Unauthorized, error.response.status)
        }
    }

    @Test
    fun serverErrorFailsEvenWhenDeleteReturnsUnit() = runTest {
        withApi(body = """{"status":500}""", status = HttpStatusCode.InternalServerError) {
            assertFailsWith<ServerResponseException> { deleteStandingInstruction(7L) }
        }
    }
}
