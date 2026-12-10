/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.model.utils

/** The outcome of Test connection (api.yaml#testConnection); each failure names a cause the officer can act on. */
enum class ConnectionTestResult {
    /** A Mifos X server answered and the tenant exists. */
    Ok,

    /** No answer: DNS failure, refused connection or timeout. */
    Unreachable,

    /** The TLS handshake or certificate check failed. Never retried without validation. */
    Certificate,

    /** Something answered, but it is not a Mifos X server. */
    NotMifos,

    /** Mifos X answered, but the tenant does not exist on it. */
    TenantNotFound,

    /** The same server (host, port, API path, tenant) is already saved — a local check, made before any call. */
    Duplicate,
}

/** The same server (host, port, API path and tenant), whatever its name or protocol spelling. */
fun ServerConfig.sameServerAs(other: ServerConfig): Boolean =
    endPoint.trim().equals(other.endPoint.trim(), ignoreCase = true) &&
        port.trim() == other.port.trim() &&
        apiPath.trim().trim('/') == other.apiPath.trim().trim('/') &&
        tenant.trim() == other.tenant.trim()
