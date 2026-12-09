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
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kpt.core.model.utils.ConnectionTestResult
import kpt.core.model.utils.ServerConfig
import kpt.core.model.utils.baseUrl

/**
 * Test connection (D2a, api.yaml#testConnection): does a Mifos X server answer at this address, and does it know this
 * tenant? Two or three unauthenticated GETs — no credentials are ever sent, and a certificate failure ends the test
 * (it is never retried without validation).
 *
 * The classification follows responses measured on 2026-12-09:
 *  - Fineract exposes `/fineract-provider/actuator/health` → 200 `{"status":"UP"}`.
 *  - The field gateway (apis.mifos.community/1.0/field/v1/) has no actuator, but its API root answers a Spring JSON
 *    error whose `path` lies under `/fineract-provider/` — the same envelope Fineract itself returns.
 *  - `{api}authentication` without credentials → 401 when the tenant exists, 400 when it does not.
 *
 * [client] is a plain client (no auth, no default headers) with a 10 s timeout and the platform's TLS validation; it
 * must not follow the app's runtime network config, since the address under test is not the server in use.
 */
class ServerProbe(private val client: HttpClient) {

    /** Runs the test against [config]. Never throws except to propagate cancellation. */
    suspend fun test(config: ServerConfig): ConnectionTestResult = try {
        when {
            !isMifos(config) -> ConnectionTestResult.NotMifos
            tenantExists(config) -> ConnectionTestResult.Ok
            else -> ConnectionTestResult.TenantNotFound
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        if (e.isCertificateFailure()) ConnectionTestResult.Certificate else ConnectionTestResult.Unreachable
    }

    private suspend fun isMifos(config: ServerConfig): Boolean {
        val health = client.get("${config.origin()}/fineract-provider/actuator/health")
        if (health.status.value == 200 && health.bodyAsText().contains("\"status\":\"UP\"")) return true
        // No actuator (the field gateway): the API root answers with Fineract's own error envelope.
        return client.get(config.baseUrl()).looksLikeFineract()
    }

    private suspend fun tenantExists(config: ServerConfig): Boolean {
        val response = client.get("${config.baseUrl()}authentication") {
            header(AppServerConfig.TENANT_HEADER, config.tenant.trim())
        }
        // Known tenant: Fineract asks for credentials. Unknown tenant: a 400 before authentication is even tried.
        return response.status.value == 401 || response.status.value == 403
    }

    private suspend fun HttpResponse.looksLikeFineract(): Boolean {
        val body = bodyAsText()
        return body.contains("\"path\":\"/fineract-provider/") ||
            body.contains("\"developerMessage\"") ||
            body.contains("\"httpStatusCode\"")
    }
}

/** `protocol://host[:port]` — where the actuator lives, whatever the API path. */
private fun ServerConfig.origin(): String = baseUrl().let { url ->
    val afterScheme = url.indexOf("://") + 3
    val pathStart = url.indexOf('/', afterScheme)
    if (pathStart < 0) url else url.substring(0, pathStart)
}

/** TLS failures surface under different classes per platform; the cause chain's names and messages are what agree. */
private fun Throwable.isCertificateFailure(): Boolean = generateSequence(this) { it.cause }.any { cause ->
    val text = "${cause::class.simpleName} ${cause.message}".lowercase()
    CERTIFICATE_SIGNS.any { it in text }
}

private val CERTIFICATE_SIGNS = listOf("ssl", "certificate", "certpath", "pkix", "handshake", "tls")
