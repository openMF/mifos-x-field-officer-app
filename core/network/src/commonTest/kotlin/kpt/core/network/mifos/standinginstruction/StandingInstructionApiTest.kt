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

    private suspend fun StandingInstructionApi.list(accountId: Long? = null, accountType: Int? = null) =
        getStandingInstructions(
            clientId = 3L,
            clientName = "Test Client",
            fromAccountId = accountId,
            fromAccountType = accountType,
            limit = 14,
            offset = 0,
        )

    @Test
    fun loanRequestIncludesAccountAndListParameters() = runTest {
        withApi(checkRequest = { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/standinginstructions", request.url.encodedPath)
            val query = request.url.parameters
            assertEquals("3", query["clientId"])
            assertEquals("Test Client", query["clientName"])
            assertEquals("1462", query["fromAccountId"])
            assertEquals("1", query["fromAccountType"])
            assertEquals("en", query["locale"])
            assertEquals("dd MMMM yyyy", query["dateFormat"])
            assertEquals("14", query["limit"])
            assertEquals("0", query["offset"])
        }) {
            list(1462L, 1)
        }
    }

    @Test
    fun savingsRequestIncludesSavingsAccountType() = runTest {
        withApi(checkRequest = { request ->
            assertEquals("42", request.url.parameters["fromAccountId"])
            assertEquals("2", request.url.parameters["fromAccountType"])
        }) {
            list(42L, 2)
        }
    }

    @Test
    fun clientRequestOmitsBothAccountFilters() = runTest {
        withApi(checkRequest = { request ->
            assertEquals("3", request.url.parameters["clientId"])
            assertNull(request.url.parameters["fromAccountId"])
            assertNull(request.url.parameters["fromAccountType"])
        }) {
            list()
        }
    }

    @Test
    fun decodesInstructionAndPreservesLeadingZeroes() = runTest {
        // Synthetic example using the original DTO's string date format.
        val page = """
            {
              "totalFilteredRecords": 1,
              "pageItems": [{
                "id": 7, "amount": 125.5, "validFrom": "01 June 2026",
                "fromAccount": {"id": 42, "accountNo": "000042"},
                "toAccount": {"id": 1462}, "toAccountType": {"id": 1}
              }]
            }
        """.trimIndent()
        withApi(body = page) {
            val result = list()
            assertEquals(1, result.totalFilteredRecords)
            val instruction = result.pageItems.single()
            assertEquals(7, instruction.id)
            assertEquals(125.5, instruction.amount)
            assertEquals("01 June 2026", instruction.validFrom)
            assertEquals("000042", instruction.fromAccount?.accountNo)
            assertEquals(1462, instruction.toAccount?.id)
            assertEquals(1, instruction.toAccountType?.id)
        }
    }

    @Test
    fun decodesEmptyPage() = runTest {
        withApi {
            val page = list()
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
            val error = assertFailsWith<ClientRequestException> { list() }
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
