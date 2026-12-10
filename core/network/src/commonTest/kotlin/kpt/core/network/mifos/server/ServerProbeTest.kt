/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.network.mifos.server

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kpt.core.model.utils.ConnectionTestResult
import kpt.core.model.utils.ServerConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Test connection (api.yaml#testConnection), against responses MEASURED 2026-12-09:
 *  - Fineract (demo.mifos.community): /fineract-provider/actuator/health → 200 {"status":"UP"}.
 *  - The field gateway (apis.mifos.community/1.0/field/v1/) has no actuator (404 text), but its API root answers a
 *    Spring JSON error whose  is /fineract-provider/api/v1/.
 *  - {api}authentication with no credentials → 401 for a known tenant, 400 for an unknown one.
 */
class ServerProbeTest {

    private val fineract = ServerConfig(
        protocol = "https://",
        endPoint = "demo.mifos.community",
        apiPath = "/fineract-provider/api/v1/",
        port = "443",
        tenant = "default",
    )
    private val gateway =
        fineract.copy(endPoint = "apis.mifos.community", apiPath = "/1.0/field/v1/", tenant = "mifos-bank-1")

    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val text = headersOf(HttpHeaders.ContentType, "text/plain")

    private fun probe(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> io.ktor.client.request.HttpResponseData,
    ) =
        ServerProbe(HttpClient(MockEngine(handler)))

    private fun springError(status: Int, path: String) =
        """{"timestamp":"2026-12-08T22:01:46Z","status":$status,"error":"x","path":"$path"}"""

    @Test
    fun fineractWithAKnownTenantPasses() = runTest {
        val result = probe { request ->
            when {
                request.url.encodedPath.endsWith("/actuator/health") ->
                    respond("""{"status":"UP"}""", HttpStatusCode.OK, json)
                request.url.encodedPath.endsWith("/authentication") ->
                    respond(springError(401, AUTH_PATH), HttpStatusCode.Unauthorized, json)
                else -> respond("", HttpStatusCode.NotFound, text)
            }
        }.test(fineract)
        assertEquals(ConnectionTestResult.Ok, result)
    }

    @Test
    fun theFieldGatewayIsRecognisedWithoutAnActuator() = runTest {
        val result = probe { request ->
            when {
                request.url.encodedPath.endsWith("/actuator/health") ->
                    respond("No context-path matches the request URI.", HttpStatusCode.NotFound, text)
                request.url.encodedPath.endsWith("/authentication") ->
                    respond(springError(401, AUTH_PATH), HttpStatusCode.Unauthorized, json)
                request.url.encodedPath == "/1.0/field/v1/" ->
                    respond(springError(400, "/fineract-provider/api/v1/"), HttpStatusCode.BadRequest, json)
                else -> respond("", HttpStatusCode.NotFound, text)
            }
        }.test(gateway)
        assertEquals(ConnectionTestResult.Ok, result)
    }

    @Test
    fun anUnknownTenantIsNamed() = runTest {
        val result = probe { request ->
            when {
                request.url.encodedPath.endsWith("/actuator/health") ->
                    respond("""{"status":"UP"}""", HttpStatusCode.OK, json)
                request.url.encodedPath.endsWith("/authentication") ->
                    respond(springError(400, AUTH_PATH), HttpStatusCode.BadRequest, json)
                else -> respond("", HttpStatusCode.NotFound, text)
            }
        }.test(fineract.copy(tenant = "arin"))
        assertEquals(ConnectionTestResult.TenantNotFound, result)
    }

    @Test
    fun aServerThatIsNotMifosIsNamed() = runTest {
        val result = probe { _ ->
            respond("<html>Welcome</html>", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "text/html"))
        }
            .test(fineract)
        assertEquals(ConnectionTestResult.NotMifos, result)
    }

    @Test
    fun aRefusedConnectionIsUnreachable() = runTest {
        val result = probe { _ -> throw ConnectException("Connection refused") }
            .test(fineract)
        assertEquals(ConnectionTestResult.Unreachable, result)
    }

    @Test
    fun aCertificateFailureIsNamedAndNeverRetriedInsecurely() = runTest {
        var calls = 0
        val result = probe { _ ->
            calls++
            throw RuntimeException("javax.net.ssl.SSLHandshakeException: PKIX path building failed")
        }.test(fineract)
        assertEquals(ConnectionTestResult.Certificate, result)
        assertEquals(1, calls, "a certificate failure ends the test; nothing is retried")
    }

    @Test
    fun theTenantCheckSendsTheTenantAndNoCredentials() = runTest {
        val seen = mutableListOf<HttpRequestData>()
        probe { request ->
            seen += request
            when {
                request.url.encodedPath.endsWith("/actuator/health") ->
                    respond("""{"status":"UP"}""", HttpStatusCode.OK, json)
                else -> respond(springError(401, AUTH_PATH), HttpStatusCode.Unauthorized, json)
            }
        }.test(fineract)
        val auth = seen.single { it.url.encodedPath.endsWith("/authentication") }
        assertEquals("default", auth.headers["Fineract-Platform-TenantId"])
        assertNull(auth.headers[HttpHeaders.Authorization])
        assertTrue(seen.none { it.headers[HttpHeaders.Authorization] != null })
    }
}

private const val AUTH_PATH = "/fineract-provider/api/v1/authentication"

/** What a refused TCP connection throws on the JVM, named the same so the probe sees a real network failure. */
private class ConnectException(message: String) : Exception(message)
